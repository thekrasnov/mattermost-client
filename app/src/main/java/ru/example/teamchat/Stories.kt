package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal const val STORY_DAY=86400000L
internal const val STORY_LIMIT=16L*1024*1024
internal const val STORY_TAG="📸 История • ГК Боливар"
internal data class Story(val id:String,val author:String,val name:String,val time:Long,
    val caption:String,val file:MessageAttachment,val reactions:Map<String,Set<String>>) {
    fun has(user:String,emoji:String)=reactions[emoji]?.contains(user)==true
}
private data class Draft(val bytes:ByteArray,val mime:String,val preview:ImageBitmap)
private val ring=Brush.linearGradient(listOf(Color(0xFF0099FF),Color(0xFF8753ED),Color(0xFFF04B82)))

private fun photo(bytes:ByteArray):Bitmap {
    val opts=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
    require(opts.outWidth>0 && opts.outHeight>0) { "Не удалось открыть фото" }
    opts.inJustDecodeBounds=false
    opts.inSampleSize=1
    while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize>2048) opts.inSampleSize*=2
    val bmp=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts))
    val rotation=runCatching { when(android.media.ExifInterface(bytes.inputStream()).getAttributeInt("Orientation",1)) {
        6 -> 90
        3 -> 180
        8 -> 270
        else -> 0
    } }.getOrDefault(0)
    return if(rotation==0) bmp else Bitmap.createBitmap(bmp,0,0,bmp.width,bmp.height,
        android.graphics.Matrix().apply { postRotate(rotation.toFloat()) },true)
}

private fun readDraft(ctx:Context,uri:Uri):Draft {
    val resolver=ctx.contentResolver
    val mime=resolver.getType(uri).orEmpty().substringBefore(';')
    val video=mime.startsWith("video/")
    require(video || mime.startsWith("image/")) { "Выберите фото или видео" }
    val bytes=requireNotNull(resolver.openInputStream(uri)).use { input ->
        val out=java.io.ByteArrayOutputStream()
        val buf=ByteArray(32768)
        while(true) {
            val count=input.read(buf)
            if(count<0) break
            require(out.size()+count<=STORY_LIMIT) { "Выберите файл до 16 МБ" }
            out.write(buf,0,count)
        }
        out.toByteArray()
    }
    if(!video) {
        val bitmap=photo(bytes)
        val out=java.io.ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG,90,out))
        return Draft(out.toByteArray(),"image/jpeg",bitmap.asImageBitmap())
    }
    val r=MediaMetadataRetriever()
    try {
        r.setDataSource(ctx,uri)
        val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        require(duration in 1L..60000L) { "Видео должно длиться не более минуты" }
        val cover=requireNotNull(r.getScaledFrameAtTime(0L,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,540,720)) { "Не удалось прочитать видео" }
        return Draft(bytes,mime,cover.asImageBitmap())
    } finally { r.release() }
}

@Composable
internal fun Stories(server:String,token:String,me:MattermostUser,avatar:ImageBitmap?,foreground:Boolean) {
    val context=LocalContext.current
    val api=remember(server) { MattermostApi(server) }
    val scope=rememberCoroutineScope()
    val prefs=remember { context.getSharedPreferences("story-mutes",0) }
    val prefKey="$server|${me.id}"
    var muted by remember { mutableStateOf(prefs.getStringSet(prefKey,emptySet()).orEmpty().toSet()) }
    fun mute(id:String) {
        muted=if(id in muted) muted-id else muted+id
        prefs.edit().putStringSet(prefKey,muted).apply()
    }
    var channel by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var feed by remember { mutableStateOf(emptyList<Story>()) }
    var showJoin by remember { mutableStateOf(false) }
    var showMuted by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<String?>(null) }
    var origin by remember { mutableStateOf(TransformOrigin.Center) }
    var order by remember { mutableStateOf(emptyList<String>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<Draft?>(null) }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun toast(message:String) = Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
    fun perform(work:suspend ()->Unit) {
        if(busy) return
        busy=true
        scope.launch {
            try { work() }
            catch(e:CancellationException) { throw e }
            catch(e:Exception) { toast(e.message ?: "Не удалось выполнить действие") }
            finally { busy=false }
        }
    }
    LaunchedEffect(foreground,refresh) {
        if(!foreground) return@LaunchedEffect
        while(isActive) {
            if(busy || current!=null) {delay(1000);continue}
            try {
                val id=withContext(Dispatchers.IO) { api.storyChannel(token,me.id) }
                channel=id
                feed=if(id==null) emptyList() else withContext(Dispatchers.IO) { api.loadStories(id,token) }
                error=null
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { error="Истории · повторить"; feed=emptyList() }
            loaded=true
            delay(60000)
        }
    }
    LaunchedEffect(feed) {
        now=System.currentTimeMillis()
        for(deadline in feed.map { it.time+STORY_DAY }.sorted()) {
            delay((deadline-System.currentTimeMillis()).coerceAtLeast(0))
            now=System.currentTimeMillis()
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) perform {
            draft=withContext(Dispatchers.IO) { readDraft(context,uri) }
            caption=""
        }
    }
    fun add() {
        if(channel==null) showJoin=true else picker.launch(arrayOf("image/*","video/*"))
    }
    val visible=feed.filter { it.time+STORY_DAY>now && it.author !in muted }
    val groups=visible.groupBy { it.author }.values.sortedWith(
        compareByDescending<List<Story>> { it.first().author==me.id }
            .thenByDescending { it.any { story -> !story.has(me.id,"eyes") } }
            .thenByDescending { it.last().time })
    if(!loaded && !busy) return
    if(channel==null || error!=null) {
        Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=4.dp).clip(CircleShape)
            .clickable(enabled=!busy) { if(error!=null) refresh++ else showJoin=true },
            shape=CircleShape,color=MaterialTheme.colorScheme.surface.copy(alpha=.72f)) {
            Row(Modifier.padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                GlassIcon(Icons.TwoTone.AddCircle,"Истории",tint=MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(error ?: if(busy) "Подключаем…" else "Истории команды",Modifier.weight(1f))
                Text(if(error==null) "Вступить" else "↻",color=MaterialTheme.colorScheme.primary)
            }
        }
    } else {
        LazyRow(Modifier.fillMaxWidth(),contentPadding=PaddingValues(horizontal=12.dp,vertical=2.dp),
            horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            item(key="add") { StoryBadge("Добавить",avatar,me.displayName,false,true) { if(!busy) add() } }
            items(groups,key={ it.first().author }) { stories ->
                val first=stories.first()
                val own=first.author==me.id
                var image by remember(first.author) { mutableStateOf(if(own) avatar else null) }
                LaunchedEffect(first.author) {
                    if(!own) image=withContext(Dispatchers.IO) { runCatching { decodeAvatar(api.profileImage(first.author,token)) }.getOrNull() }
                }
                val next=stories.firstOrNull { !it.has(me.id,"eyes") }
                StoryBadge(if(own) "Мои" else first.name.substringBefore(" "),if(own) avatar else image,first.name,
                    !own && next!=null,false) {
                    origin=it
                    order=stories.map { it.id }
                    current=(next ?: first).id
                }
            }
            if(muted.isNotEmpty()) item {
                TextButton(onClick={showMuted=true}) { Text("Скрытые") }
            }
        }
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    if(showJoin) GlassPrompt(onDismissRequest={showJoin=false},title={Text("Истории команды")},
        text={Text("Вступить в открытый канал «Истории» команды «Боливар»? Если канала ещё нет, он будет создан от вашего имени.\n\nФото и видео видны в ленте 24 часа. В канале сохраняются публикации и реакции. Просмотр отмечается реакцией 👀, которую видят участники.")},
        confirmButton={TextButton(onClick={
            showJoin=false
            perform {
                channel=withContext(Dispatchers.IO) { api.storyChannel(token,me.id,true) }
                refresh++
            }
        }) { Text("Вступить") }},dismissButton={TextButton(onClick={showJoin=false}) { Text("Позже") }})
    if(showMuted) GlassPrompt(onDismissRequest={showMuted=false},title={Text("Скрытые авторы")},
        text={Column(Modifier.verticalScroll(rememberScrollState())) {
            muted.forEach { id ->
                TextButton(onClick={mute(id);if(muted.isEmpty()) showMuted=false}) {
                    Text("Вернуть · "+(feed.find { it.author==id }?.name ?: "Сотрудник …"+id.takeLast(4)))
                }
            }
        }},confirmButton={TextButton(onClick={showMuted=false}) {Text("Готово")}})
    draft?.let { media ->
        GlassPrompt(onDismissRequest={if(!busy) draft=null},title={Text("Новая история")},
            text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Image(media.preview,"Предпросмотр",Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black),contentScale=ContentScale.Fit)
                OutlinedTextField(caption,{caption=it.take(200)},enabled=!busy,label={Text("Подпись")},maxLines=3)
                Text("24 часа в ленте · оригинал останется в открытом канале «Истории»",fontSize=13.sp)
                if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }},
            dismissButton={TextButton(enabled=!busy,onClick={draft=null}) {Text("Отмена")}},
            confirmButton={TextButton(enabled=!busy && channel!=null,onClick={
                val id=channel ?: return@TextButton
                val title=caption.trim()
                perform {
                    withContext(Dispatchers.IO) {
                        val ext=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(media.mime) ?: "mp4"
                        val file=api.uploadFile(id,media.bytes,"story-${System.currentTimeMillis()}.$ext",media.mime,token)
                        api.createPost(id,STORY_TAG+"\n"+title,token,listOf(file))
                    }
                    draft=null
                    refresh++
                    toast("История опубликована")
                }
            }) {Text("Опубликовать")}})
    }
    val active=visible.find { it.id==current }
    LaunchedEffect(active?.id,current) { if(active==null) current=null }
    if(active!=null) {
        val byId=visible.associateBy { it.id }
        val playlist=order.mapNotNull { byId[it] }
        val index=playlist.indexOf(active)
        // Keep the opening animation across slides, replay it only on a new tap.
        val zoom=remember { Animatable(0f) }
        LaunchedEffect(zoom) { zoom.animateTo(1f,tween(230)) }
        key(active.id) {
            StoryViewer(active,playlist,server,token,me.id,api,origin,zoom.value,
                move={ step -> current=if(step==0) null else playlist.getOrNull(index+step)?.id },
                hide={mute(active.author); current=null},
                removed={feed=feed.filter { it.id!=active.id };current=null},
                reacted={ emoji,remove ->
                    feed=feed.map {
                        if(it.id!=active.id) it else {
                            val ids=it.reactions[emoji].orEmpty()
                            it.copy(reactions=it.reactions+(emoji to if(remove) ids-me.id else ids+me.id))
                        }
                    }
                })
        }
    }
}

@Composable
private fun StoryBadge(label:String,avatar:ImageBitmap?,name:String,fresh:Boolean,add:Boolean,onTap:(TransformOrigin)->Unit) {
    var pivot by remember { mutableStateOf(TransformOrigin.Center) }
    Column(Modifier.width(62.dp).clip(RoundedCornerShape(14.dp)).clickable { onTap(pivot) }.padding(vertical=2.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        val tint=MaterialTheme.colorScheme.outline.copy(alpha=.38f)
        Box(Modifier.size(42.dp).onGloballyPositioned { coords ->
            val root=coords.findRootCoordinates().boundsInWindow()
            val center=coords.boundsInWindow().center
            if(root.width>0f && root.height>0f) pivot=TransformOrigin(
                ((center.x-root.left)/root.width).coerceIn(0f,1f),
                ((center.y-root.top)/root.height).coerceIn(0f,1f))
        }.border(1.5.dp,if(fresh) ring else SolidColor(tint),CircleShape),contentAlignment=Alignment.Center) {
            ProfileAvatar(name.take(2).uppercase(),avatar,36)
            if(add) GlassIcon(Icons.TwoTone.Add,"Добавить историю",Modifier.align(Alignment.BottomEnd).size(17.dp)
                .background(MaterialTheme.colorScheme.primary,CircleShape).border(1.5.dp,MaterialTheme.colorScheme.surface,CircleShape).padding(2.dp),tint=MaterialTheme.colorScheme.onPrimary)
        }
        Text(label,Modifier.padding(top=2.dp),fontSize=11.sp,lineHeight=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

private fun fetchStory(server:String,token:String,story:Story,file:File) {
    require(story.file.id.matches(Regex("[a-zA-Z0-9]+")))
    val conn=URL(server.trimEnd('/')+"/api/v4/files/"+story.file.id).openConnection() as HttpURLConnection
    try {
        conn.instanceFollowRedirects=false
        conn.connectTimeout=10000
        conn.readTimeout=30000
        conn.setRequestProperty("Authorization","Bearer $token")
        check(conn.responseCode==200)
        conn.inputStream.use { input -> file.outputStream().use { out ->
            val buf=ByteArray(32768)
            var length=0L
            while(true) {
                val n=input.read(buf)
                if(n<0) break
                length+=n
                check(length<=STORY_LIMIT)
                out.write(buf,0,n)
            }
            check(length==story.file.size)
        } }
    } finally {conn.disconnect()}
}

@Composable
private fun StoryViewer(story:Story,group:List<Story>,server:String,token:String,me:String,api:MattermostApi,
    origin:TransformOrigin,zoom:Float,move:(Int)->Unit,hide:()->Unit,removed:()->Unit,reacted:(String,Boolean)->Unit) {
    val context=LocalContext.current
    val owner=androidx.lifecycle.compose.LocalLifecycleOwner.current
    val own=story.author==me
    val video=story.file.mimeType.startsWith("video/")
    val scope=rememberCoroutineScope()
    var menu by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) }
    var progress by remember { mutableFloatStateOf(0f) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var path by remember { mutableStateOf<File?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var names by remember { mutableStateOf<List<String>?>(null) }
    val player=remember(retry) { VideoView(context) }
    val advance by rememberUpdatedState(move)
    val update by rememberUpdatedState(reacted)
    fun toast(message:String)=Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
    fun action(block:suspend ()->Unit) {
        if(busy) return
        busy=true
        scope.launch {
            try {block()}
            catch(e:CancellationException) {throw e}
            catch(e:Exception) {toast(e.message ?: "Не удалось выполнить действие")}
            finally {busy=false}
        }
    }
    DisposableEffect(owner,player) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _,event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed=true
            if(event==androidx.lifecycle.Lifecycle.Event.ON_PAUSE) { resumed=false; player.pause() }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            player.setOnCompletionListener(null)
            player.stopPlayback()
            path?.delete()
        }
    }
    LaunchedEffect(retry) {
        val tmp=File(context.cacheDir,"shared-attachments/story-"+java.util.UUID.randomUUID())
        var retained=false
        try {
            val bitmap=withContext(Dispatchers.IO) {
                tmp.parentFile?.mkdirs()
                fetchStory(server,token,story,tmp)
                if(video) null else photo(tmp.readBytes()).asImageBitmap()
            }
            if(video) { path=tmp; retained=true }
            else {image=bitmap;ready=true}
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {failed=true}
        finally {if(!retained) tmp.delete()}
    }
    val expanded=zoom>=1f
    LaunchedEffect(ready,resumed,expanded) {
        if(expanded && ready && resumed && !own && !story.has(me,"eyes")) {
            try {
                withContext(Dispatchers.IO) {api.react(story.id,me,"eyes",false,token)}
                update("eyes",false)
            } catch(e:CancellationException) {throw e}
            catch(e:Exception) {toast("Не удалось отметить просмотр")}
        }
    }
    val running=expanded && ready && resumed && !paused && menu.isEmpty() && !busy && !failed
    LaunchedEffect(running,player) {
        if(!running) {if(video && player.isPlaying) player.pause();return@LaunchedEffect}
        if(video) player.start()
        var last=android.os.SystemClock.elapsedRealtime()
        while(isActive) {
            delay(65)
            val now=android.os.SystemClock.elapsedRealtime()
            progress=if(video) player.currentPosition.toFloat()/player.duration.coerceAtLeast(1)
                else progress+(now-last)/6500f
            last=now
            if(!video && progress>=1f) {advance(1);break}
        }
    }
    Dialog(onDismissRequest={if(!busy) move(0)},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin=origin
            scaleX=.12f+.88f*zoom
            scaleY=scaleX
            alpha=zoom
        }.background(Color(0xFF080B12)).systemBarsPadding().imePadding().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                val position=group.indexOfFirst { it.id==story.id }
                group.forEachIndexed { index,_ ->
                    val fill=when { index<position -> 1f; index==position -> progress.coerceIn(0f,1f); else -> 0f }
                    Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha=.28f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Color.White))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(story.name,Modifier.weight(1f),fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis,color=Color.White)
                Text(java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(java.util.Date(story.time)),color=Color.LightGray,fontSize=13.sp)
                IconButton(onClick={paused=!paused}) { GlassIcon(if(paused) Icons.TwoTone.PlayArrow else Icons.TwoTone.Pause,"Пауза или продолжение",tint=Color.White) }
                IconButton(onClick={menu=if(own) "delete" else "hide"}) { GlassIcon(if(own) Icons.TwoTone.Delete else Icons.TwoTone.VisibilityOff,if(own) "Удалить" else "Скрыть автора",tint=Color.White) }
                IconButton(enabled=!busy,onClick={move(0)}) { GlassIcon(Icons.TwoTone.Close,"Закрыть",tint=Color.White) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.Black),contentAlignment=Alignment.Center) {
                image?.let {Image(it,story.caption,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}
                if(expanded) path?.let { source ->
                    AndroidView(factory={
                        player.apply {
                            setOnPreparedListener {
                                if(it.duration !in 1..61000) failed=true else ready=true
                            }
                            setOnCompletionListener {advance(1)}
                            setOnErrorListener { _,_,_ -> failed=true; true }
                            setVideoPath(source.path)
                        }
                    },modifier=Modifier.fillMaxWidth().wrapContentHeight())
                }
                if(!ready && !failed) CircularProgressIndicator(color=Color.White)
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled=!busy,onClickLabel="Предыдущая") { move(-1) })
                    Box(Modifier.weight(2f).fillMaxHeight().clickable(enabled=!busy,onClickLabel="Следующая") { move(1) })
                }
                if(failed) Button(onClick={path?.delete();path=null;ready=false;failed=false;progress=0f;retry++}) {Text("Загрузить снова")}
            }
            if(story.caption.isNotBlank()) Text(story.caption,Modifier.padding(vertical=10.dp),maxLines=5,overflow=TextOverflow.Ellipsis,color=Color.White)
            if(own) {
                val viewers=story.reactions["eyes"].orEmpty()-me
                TextButton(onClick={
                    menu="views"
                    action {names=withContext(Dispatchers.IO) {api.storyNames(viewers.toList(),token).values.sorted()} }
                }) {Text("Просмотры · ${viewers.size}    ❤️ ${story.reactions["heart"].orEmpty().size}    🔥 ${story.reactions["fire"].orEmpty().size}",color=Color.White)}
            } else Row(verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={menu="reply"},modifier=Modifier.weight(1f)) {Text("Ответить лично",color=Color.White)}
                listOf("heart" to "❤️","fire" to "🔥","clap" to "👏").forEach { (name,emoji) ->
                    val selected=story.has(me,name)
                    IconButton(onClick={ action {
                        withContext(Dispatchers.IO) {api.react(story.id,me,name,selected,token)}
                        update(name,selected)
                    } },modifier=Modifier.background(if(selected) Color.White.copy(alpha=.22f) else Color.Transparent,CircleShape)) {
                        Text(emoji,fontSize=22.sp)
                    }
                }
            }
        }
    }
    if(menu.isNotEmpty()) GlassPrompt(onDismissRequest={if(!busy) menu=""},title={Text(when(menu) {
        "reply" -> "Личный ответ"
        "views" -> "Посмотрели"
        "delete" -> "Удалить историю?"
        else -> "Скрыть истории автора?"
    })},text={
        when(menu) {
            "reply" -> OutlinedTextField(reply,{reply=it.take(1000)},label={Text(story.name)},enabled=!busy)
            "views" -> Text(if(busy) "Загрузка…" else names?.joinToString("\n")?.ifEmpty { "Пока нет просмотров" } ?: "Нет данных",Modifier.verticalScroll(rememberScrollState()))
            "delete" -> Text("Публикация будет удалена и из канала «Истории».")
            else -> Text("Вернуть автора можно через «Скрытые» в ленте.")
        }
    },confirmButton={
        TextButton(enabled=!busy && (menu!="reply" || reply.isNotBlank()),onClick={
            when(menu) {
                "reply" -> action {
                    withContext(Dispatchers.IO) {api.storyReply(me,story,reply.trim(),token)}
                    menu="";reply="";toast("Ответ отправлен лично")
                }
                "delete" -> action {withContext(Dispatchers.IO) {api.deleteMessage(story.id,token)};removed()}
                "hide" -> hide()
                else -> menu=""
            }
        }) {Text(when(menu) {"reply"->"Отправить";"delete"->"Удалить";"hide"->"Скрыть";else->"Закрыть"})}
    },dismissButton={if(menu!="views") TextButton(enabled=!busy,onClick={menu=""}) {Text("Отмена")}})
}
