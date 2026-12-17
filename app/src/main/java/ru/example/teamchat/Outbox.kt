package ru.example.teamchat

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.work.*
import java.io.*
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow

internal data class PendingFile(val name:String,val mime:String,val chunks:Int,val uploaded:String="")
internal data class PendingPost(val id:String,val channel:String,val text:String,val reply:String,
    val root:String,val files:List<PendingFile>,val attempted:Boolean=false,val failed:Boolean=false,val due:Long=0,val quiet:Boolean=false) {
    fun summary()=text.ifBlank {files.joinToString { it.name }}
}

internal val queueRevision=MutableStateFlow(0L)
internal fun scheduleDelivery(ctx:Context) {
    val task=OneTimeWorkRequestBuilder<SendWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,10,TimeUnit.SECONDS).build()
    WorkManager.getInstance(ctx).enqueueUniqueWork("bolivar-send",ExistingWorkPolicy.APPEND_OR_REPLACE,task)
}

internal fun queuePost(ctx:Context,cache:ChatCache,channel:String,text:String,reply:MessageItem?,
    attachments:List<Uri> = emptyList(),voice:File?=null,art:Pair<String,ByteArray>?=null,due:Long=0,quiet:Boolean=false) {
    val id=UUID.randomUUID().toString()
    val resolver=ctx.contentResolver
    val paths=mutableListOf<String>()
    fun stage(index:Int,name:String,mime:String,input:InputStream):PendingFile {
        var count=0
        input.use {
            val buf=ByteArray(256*1024)
            while(true) {
                val n=it.read(buf)
                if(n<0) break
                val key="$id-$index-"+count++
                paths.add(key)
                cache.writeChunk(key,buf,n)
            }
        }
        check(count>0) { "Пустой файл" }
        return PendingFile(name,mime.filterNot { it.isISOControl() },count)
    }
    try {
        val files=if(art!=null) listOf(stage(0,"bolivar."+art.first,"image/"+art.first,art.second.inputStream()))
        else if(voice!=null) listOf(stage(0,voice.name,"audio/mp4",voice.inputStream()))
        else attachments.mapIndexed { i,uri ->
            val name=resolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use {
                if(it.moveToFirst()) it.getString(0) else null
            } ?: "attachment"
            stage(i,name,resolver.getType(uri) ?: "application/octet-stream",
                resolver.openInputStream(uri) ?: error("Не удалось открыть файл"))
        }
        val post=PendingPost(id,channel,text,reply?.postId.orEmpty(),reply?.rootId.orEmpty(),files,due=due,quiet=quiet)
        cache.updateQueue { it+post }
    } catch(e:Exception) {
        paths.forEach { cache.removeChunk(it) }
        throw e
    }
    if(due>0) wakeDelivery(ctx,id,due) else scheduleDelivery(ctx)
}

private fun wakeDelivery(ctx:Context,id:String,due:Long) {
    val task=OneTimeWorkRequestBuilder<SendWakeWorker>()
        .setInitialDelay((due-System.currentTimeMillis()).coerceAtLeast(0L),TimeUnit.MILLISECONDS).build()
    WorkManager.getInstance(ctx).enqueueUniqueWork("bolivar-wake-"+id,ExistingWorkPolicy.KEEP,task)
}
class SendWakeWorker(ctx:Context,params:WorkerParameters):Worker(ctx,params) {
    override fun doWork():Result {scheduleDelivery(applicationContext);return Result.success()}
}

internal fun ChatCache.removePending(post:PendingPost) {
    updateQueue { entries -> entries.filterNot { it.id==post.id } }
    post.files.forEachIndexed { index,f -> repeat(f.chunks) {removeChunk("${post.id}-$index-$it")} }
}

class SendWorker(ctx:Context,params:WorkerParameters):Worker(ctx,params) {
    override fun doWork():Result {
        val store=MattermostSessionStore(applicationContext)
        val token=store.readToken() ?: return Result.success()
        val server=store.serverUrl
        val cache=ChatCache(applicationContext,token,server)
        val api=MattermostApi(server)
        fun active()=!isStopped && store.readToken()==token && store.serverUrl==server
        val blocked=mutableSetOf<String>()
        for(initial in cache.queue()) {
            if(!active()) return Result.success()
            if(initial.due>System.currentTimeMillis()){wakeDelivery(applicationContext,initial.id,initial.due);continue}
            if(initial.failed) {blocked.add(initial.channel);continue}
            if(initial.channel in blocked) continue
            var p=initial
            fun save(next:PendingPost) {
                cache.updateQueue { list -> list.map { if(it.id==next.id) next else it } }
                p=next
            }
            try {
                if(p.attempted && api.wasDelivered(p.channel,p.id,token)) {
                    cache.removePending(p)
                    continue
                }
                for(i in p.files.indices) {
                    val f=p.files[i]
                    if(f.uploaded.isNotEmpty()) continue
                    val remote=api.uploadStream(p.channel,f.name,f.mime,token) { out ->
                        repeat(f.chunks) { part ->
                            check(active())
                            out.write(cache.readChunk("${p.id}-$i-$part"))
                        }
                    }
                    save(p.copy(files=p.files.toMutableList().apply { set(i,f.copy(uploaded=remote)) }))
                }
                if(!active()) return Result.success()
                if(!p.attempted) save(p.copy(attempted=true))
                val quote=if(p.reply.isBlank()) null else MessageItem("","",false,postId=p.reply,rootId=p.root)
                api.createPost(p.channel,p.text,token,p.files.map { it.uploaded },quote,p.id,p.quiet)
                cache.removePending(p)
            } catch(e:Exception) {
                if(!active()) return Result.success()
                if(e is IOException && e !is FileNotFoundException) return Result.retry()
                save(p.copy(failed=true))
                blocked.add(p.channel)
            }
        }
        return Result.success()
    }
}
