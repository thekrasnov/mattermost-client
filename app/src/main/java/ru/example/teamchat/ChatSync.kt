package ru.example.teamchat

import android.content.Context
import android.util.AtomicFile
import com.google.gson.Gson
import java.io.File
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.channels.Channel
import okhttp3.*
import org.json.JSONObject

internal data class SavedHome(val user: MattermostUser, val chats: List<ChatItem>)

internal class ChatCache(context: Context, token: String, server: String) {
    private val store = MattermostSessionStore(context)
    private val root = File(context.noBackupFilesDir,"chat-v1")
    private val scope = hash(server+"|"+token)
    private val dir = File(root,scope)
    private val gson = Gson()
    private fun hash(value:String) = java.security.MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun file(name:String) = AtomicFile(File(dir,hash(name)))
    private fun save(name:String, data:Any) = synchronized(lock) {
        runCatching {
            if(hash(store.serverUrl+"|"+(store.readToken() ?: return@runCatching)) != scope) return@runCatching
            dir.mkdirs()
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,store.secretKey())
            cipher.updateAAD((scope+name).toByteArray())
            val bytes=cipher.iv+cipher.doFinal(gson.toJson(data).toByteArray())
            val destination=file(name)
            val out=destination.startWrite()
            try { out.write(bytes); destination.finishWrite(out) }
            catch(e:Exception) { destination.failWrite(out); throw e }
        }
        Unit
    }
    private fun <T> read(name:String,type:Class<T>):T? = synchronized(lock) {
        runCatching {
            val bytes=file(name).readFully()
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,store.secretKey(),GCMParameterSpec(128,bytes,0,12))
            cipher.updateAAD((scope+name).toByteArray())
            gson.fromJson(String(cipher.doFinal(bytes,12,bytes.size-12),Charsets.UTF_8),type)
        }.getOrNull()
    }
    fun queue():List<PendingPost> = synchronized(lock) {
        val entries=read("pending",Array<PendingPost>::class.java)
        check(entries!=null || !file("pending").baseFile.exists()) { "Не удалось прочитать очередь" }
        entries?.toList().orEmpty()
    }
    fun updateQueue(transform:(List<PendingPost>)->List<PendingPost>) = synchronized(lock) {
        val next=transform(queue())
        save("pending",next)
        check(read("pending",Array<PendingPost>::class.java)?.toList()==next) { "Не удалось сохранить очередь" }
        queueRevision.value=queueRevision.value+1
    }
    fun writeChunk(key:String,data:ByteArray,count:Int) {
        dir.mkdirs()
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,store.secretKey())
        cipher.updateAAD((scope+key).toByteArray())
        file(key).baseFile.outputStream().use { out ->
            out.write(cipher.iv)
            out.write(cipher.doFinal(data,0,count))
        }
    }
    fun readChunk(key:String):ByteArray {
        val bytes=file(key).baseFile.readBytes()
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,store.secretKey(),GCMParameterSpec(128,bytes,0,12))
        cipher.updateAAD((scope+key).toByteArray())
        return cipher.doFinal(bytes,12,bytes.size-12)
    }
    fun removeChunk(key:String) { file(key).delete() }
    fun drafts() = read("drafts",Drafts::class.java)?.entries.orEmpty()
    fun saveDrafts(values:Map<String,String>) = save("drafts",Drafts(values))
    fun calls()=read("calls",Array<CallRecord>::class.java)?.toList().orEmpty()
    fun recordCall(record:CallRecord)=synchronized(lock) { save("calls",(listOf(record)+calls()).take(100)) }
    fun home() = read("home",SavedHome::class.java)
    fun saveHome(value:SavedHome) = save("home",value)
    fun loadMessages(id:String) = read("chat:"+id,Array<MessageItem>::class.java)?.toList().orEmpty()
    fun saveMessages(id:String,items:List<MessageItem>) = save("chat:"+id,items.takeLast(60))
    fun clear() = synchronized(lock) { dir.deleteRecursively() }
    companion object { private val lock=Any() }
}

private val socketClient by lazy {
    OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .pingInterval(25,TimeUnit.SECONDS).build()
}

internal data class Drafts(val entries:Map<String,String>)
internal data class ChatEvent(val channelId:String="", val type:String="", val user:String="",val status:String="",val socket: WebSocket?=null)

internal fun liveChanges(server:String,token:String) = callbackFlow<ChatEvent> {
    require(server.startsWith("https://"))
    val request=Request.Builder().url(server.trimEnd('/')+"/api/v4/websocket").build()
    val socket=socketClient.newWebSocket(request,object:WebSocketListener(){
        override fun onOpen(webSocket: WebSocket,response: Response) {
            webSocket.send(JSONObject().put("seq",1).put("action","authentication_challenge")
                .put("data",JSONObject().put("token",token)).toString())
        }
        override fun onMessage(webSocket: WebSocket,text:String) {
            val packet=runCatching { JSONObject(text) }.getOrNull() ?: return
            if(packet.optString("status")=="FAIL" && packet.optInt("seq_reply")==1) { channel.close(); return }
            when(packet.optString("event")) {
                "custom_com.mattermost.calls_call_start","custom_com.mattermost.calls_call_end","custom_com.mattermost.calls_user_joined","custom_com.mattermost.calls_user_left" -> {
                    val data=packet.optJSONObject("data") ?: return
                    val channelId=data.optString("channelID").ifBlank { packet.optJSONObject("broadcast")?.optString("channel_id").orEmpty() }
                    trySend(ChatEvent(channelId,packet.optString("event").removePrefix("custom_com.mattermost.calls_"),
                        data.optString("owner_id").ifBlank { data.optString("user_id") },data.optString("id")))
                }
                "hello" -> trySend(ChatEvent("*",socket=webSocket))
                "typing","status_change" -> {
                    val data=packet.optJSONObject("data") ?: return
                    val id=packet.optJSONObject("broadcast")?.optString("channel_id").orEmpty().ifBlank { data.optString("channel_id") }
                    trySend(ChatEvent(id,packet.optString("event"),data.optString("user_id"),data.optString("status")))
                }
                "channel_created", "direct_added", "group_added", "user_added" ->
                    trySend(ChatEvent("*", packet.optString("event")))
                "posted","post_edited","post_deleted","reaction_added","reaction_removed","channel_viewed","user_removed" -> {
                    val id=packet.optJSONObject("broadcast")?.optString("channel_id").orEmpty()
                    trySend(ChatEvent(id.ifBlank { "*" },packet.optString("event")))
                }
            }
        }
        override fun onClosing(webSocket: WebSocket,code:Int,reason:String) { webSocket.close(1000,null); channel.close() }
        override fun onFailure(webSocket: WebSocket,t:Throwable,response: Response?) { channel.close() }
    })
    awaitClose { socket.cancel() }
}.buffer(Channel.BUFFERED)

internal class SessionExpired: IllegalStateException("Сеанс истёк. Войдите заново")

@Volatile internal var visibleChannel:String?=null

@Synchronized
internal fun notifyOnce(context:Context,user:String,id:String,title:String,count:Int,post:MattermostLatestPost) {
    if(post.quiet || id==visibleChannel || post.preview.startsWith("Вы: ")) return
    val prefs=context.getSharedPreferences("inbox_events",0)
    val key="$user:$id"
    if(prefs.getLong(key,0)>=post.createAt) return
    postNewMessageNotification(context,id,title,count,post.preview)
    prefs.edit().putLong(key,post.createAt).apply()
}

private const val INBOX_JOB="bolivar_inbox"

internal fun scheduleInbox(context:Context) {
    scheduleDelivery(context)
    val request=androidx.work.PeriodicWorkRequest.Builder(InboxWorker::class.java,15,TimeUnit.MINUTES)
        .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
        .build()
    androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(INBOX_JOB,androidx.work.ExistingPeriodicWorkPolicy.KEEP,request)
}

internal fun cancelInbox(context:Context) {
    androidx.work.WorkManager.getInstance(context).cancelUniqueWork("bolivar-send")
    androidx.work.WorkManager.getInstance(context).cancelUniqueWork(INBOX_JOB)
    androidx.work.WorkManager.getInstance(context).cancelUniqueWork("bolivar-fcm")
    context.getSystemService(android.app.NotificationManager::class.java).cancelAll()
    context.getSharedPreferences("inbox_events",0).edit().clear().apply()
    context.getSharedPreferences("badge_counts",0).edit().clear().apply()
}

class InboxWorker(context:Context,params:androidx.work.WorkerParameters):androidx.work.Worker(context,params) {
    override fun doWork():Result {
        val store=MattermostSessionStore(applicationContext)
        val token=store.readToken() ?: return Result.success()
        val server=store.serverUrl
        val home=ChatCache(applicationContext,token,server).home() ?: return Result.success()
        val api=MattermostApi(server)
        return try {
            val user=home.user.id
            val requested=inputData.getString("pushChannel")
            if(requested!=null) {
                val chat=home.chats.firstOrNull { it.id==requested && it.peerId!=null }
                if(chat!=null) runCatching { api.activeIncoming(chat,user,token) }.getOrNull()?.let { id ->
                    VoiceCalls.incoming(applicationContext,Line(chat,server,token,user,id))
                }
            }
            val ids=if(requested==null) home.chats.map { it.id } else listOf(requested)
            val counts=api.unreadCounts(user,ids,token)
            val changed=ids.filter { (counts[it] ?: 0)>0 }
            val latest=api.latestPosts(changed,user,token)
            if(isStopped || store.readToken()!=token || store.serverUrl!=server) return Result.success()
            if(requested!=null && runAttemptCount<3 &&
                (requested !in counts || (requested in changed && requested !in latest))) return Result.retry()
            for(id in changed) {
                val post=latest[id] ?: continue
                val chat=home.chats.firstOrNull { it.id==id }
                if(requested!=null || post.createAt>(chat?.lastActivityAt ?: 0L))
                    notifyOnce(applicationContext,user,id,chat?.name ?: "ГК Боливар",counts.getValue(id),post)
            }
            if(!isStopped && store.readToken()==token)
                syncBadges(applicationContext,counts,home.chats.associate { it.id to it.unread })
            Result.success()
        } catch(e:Exception) { Result.retry() }
    }
}
