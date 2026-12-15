package ru.example.teamchat

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.widget.VideoView
import android.widget.MediaController
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.*
import kotlinx.coroutines.*

@Composable
internal fun WorkList(mod:Modifier,key:String,chats:List<ChatItem>,open:(ChatItem)->Unit) {
    val prefs=LocalContext.current.getSharedPreferences("work",0)
    var ids by remember(key) { mutableStateOf(prefs.getStringSet(key,null)?.toSet()) }
    var edit by remember(key) { mutableStateOf(false) }
    var query by remember(key) { mutableStateOf("") }
    val selected=ids ?: chats.filter { c ->
        listOf("отчеты 1с","отчёты 1с","заявки it","мониторинг сети","helpdesk").any { c.name.contains(it,true) } }.map { it.id }.toSet()
    val rows=chats.filter { if(edit) it.name.contains(query,true) else it.id in selected }
    Column(mod.fillMaxSize().padding(horizontal=16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Рабочие чаты",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            TextButton(onClick={edit=!edit; query=""}) { Text(if(edit) "Готово" else "Настроить") }
        }
        if(edit) OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("Поиск чата")},singleLine=true)
        if(rows.isEmpty()) Text(if(edit) "Нет совпадений" else "Нажмите «Настроить», чтобы добавить сюда каналы и переписки.")
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(rows,key={it.id}) { c ->
                Card(onClick={
                    if(edit) {
                        val next=if(c.id in selected) selected-c.id else selected+c.id
                        ids=next
                        prefs.edit().putStringSet(key,next).apply()
                    } else open(c)
                }) {
                    Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name,style=MaterialTheme.typography.titleMedium)
                            Text(c.preview,maxLines=2,style=MaterialTheme.typography.bodySmall)
                        }
                        if(edit) Checkbox(c.id in selected,null) else if(c.unread>0) Badge { Text(c.unread.toString()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun People(server:String,token:String,channel:String?,term:String,selected:List<MattermostUser>,me:String?,pick:(MattermostUser)->Unit) {
    var users by remember(term) { mutableStateOf<List<MattermostUser>?>(null) }
    var failed by remember(term) { mutableStateOf(false) }
    LaunchedEffect(server,token,channel,term) {
        delay(250)
        val result=withContext(Dispatchers.IO) { runCatching { MattermostApi(server).people(token,term,channel) } }
        failed=result.isFailure
        users=result.getOrNull()?.filter { it.id!=me }
    }
    if(failed) Text("Не удалось загрузить сотрудников")
    else if(users==null) LinearProgressIndicator()
    else if(users.isNullOrEmpty()) Text("Нет совпадений")
    else LazyColumn(Modifier.fillMaxWidth().heightIn(max=if(channel==null) 240.dp else 144.dp)) {
        items(users.orEmpty(),key={it.id}) { u ->
            Row(Modifier.fillMaxWidth().clickable { pick(u) }.padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
                if(channel==null) Checkbox(selected.any { it.id==u.id },null)
                Text(u.displayName+"  @"+u.username,maxLines=2)
            }
        }
    }
}

@Composable
internal fun RoomButton(server:String,token:String,me:String,open:(ChatItem)->Unit) {
    var visible by remember { mutableStateOf(false) }
    IconButton(onClick={visible=true}) { Icon(Icons.Default.Add,"Создать группу или канал") }
    if(!visible) return
    val scope=rememberCoroutineScope()
    val ctx=LocalContext.current
    var kind by remember { mutableStateOf("G") }
    var name by remember { mutableStateOf("") }
    var term by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    val selected=remember { mutableStateListOf<MattermostUser>() }
    AlertDialog(onDismissRequest={if(!busy) visible=false},title={Text("Новая беседа")},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            listOf("G" to "Группа","P" to "Закрытый канал","O" to "Открытый канал").forEach { (id,label) ->
                Row(Modifier.fillMaxWidth().clickable(!busy) { kind=id },verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(id==kind,null,Modifier.padding(8.dp))
                    Text(label)
                }
            }
            if(kind!="G") OutlinedTextField(name,{name=it.take(64)},enabled=!busy,label={Text("Название")},singleLine=true)
            Text(if(kind=="G") "Выберите от 2 до 7 коллег" else "Пригласить коллег",Modifier.padding(vertical=6.dp))
            if(selected.isNotEmpty()) Text(selected.joinToString { it.displayName },style=MaterialTheme.typography.bodySmall)
            OutlinedTextField(term,{term=it},enabled=!busy,label={Text("Имя или логин")},singleLine=true)
            if(!busy) People(server,token,null,term,selected,me) { u ->
                if(!selected.removeAll { it.id==u.id }) selected.add(u)
            } else LinearProgressIndicator()
            if(problem.isNotBlank()) Text(problem,color=MaterialTheme.colorScheme.error)
        }
    },dismissButton={TextButton(enabled=!busy,onClick={visible=false}) { Text("Отмена") }},
    confirmButton={Button(enabled=!busy && (if(kind=="G") selected.size in 2..7 else name.trim().length>=2),onClick={
        busy=true
        val members=selected.toList()
        scope.launch {
            val result=withContext(Dispatchers.IO) { runCatching { MattermostApi(server).room(token,me,kind,name.trim(),members) } }
            busy=false
            result.onSuccess { (room,errors) ->
                if(errors.isNotEmpty()) Toast.makeText(ctx,"Не добавлены: "+errors.joinToString(),Toast.LENGTH_LONG).show()
                visible=false
                open(room)
            }.onFailure { problem=it.message ?: "Не удалось создать беседу" }
        }
    }) { Text("Создать") }})
}

@Composable
internal fun Mentions(server:String,token:String,id:String,draft:String,change:(String)->Unit) {
    val match=Regex("""(?:^|\s)@([\p{L}0-9._-]*)$""").find(draft) ?: return
    People(server,token,id,match.groupValues[1],emptyList(),null) {
        change(draft.substringBeforeLast('@')+"@"+it.username+" ")
    }
}

@Composable
internal fun CallButton(server:String,channel:String) {
    val ctx=LocalContext.current
    IconButton(onClick={
        val url=server.trimEnd('/')+"/bolivar/channels/"+Uri.encode(channel)+"?join_call=true"
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }.onFailure {
            Toast.makeText(ctx,"Не удалось открыть звонок",Toast.LENGTH_LONG).show()
        }
    }) { Icon(Icons.Default.Call,"Позвонить через браузер") }
}

@Composable
internal fun ArtBar(file:(Uri)->Unit,send:(()->Pair<String,ByteArray>)->Unit) {
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { it?.let(file) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        FilledTonalButton(onClick={picker.launch("image/gif")}) { Text("GIF из файлов") }
        listOf("👍 Принято","👏 Спасибо","🚀 В работу","✅ Готово","🔥 Супер").forEach { label ->
            OutlinedButton(onClick={send { "png" to sticker(label) }}) { Text(label) }
        }
    }
}

private fun sticker(label:String):ByteArray {
    val b=android.graphics.Bitmap.createBitmap(512,384,android.graphics.Bitmap.Config.ARGB_8888)
    val c=android.graphics.Canvas(b)
    val p=android.graphics.Paint(3)
    p.textAlign=android.graphics.Paint.Align.CENTER
    p.color=0xff153358.toInt()
    c.drawRoundRect(10f,10f,502f,374f,86f,86f,p)
    p.color=0xffff524e.toInt()
    c.drawCircle(444f,60f,16f,p)
    p.color=-1
    p.textSize=178f
    c.drawText(label.substringBefore(' '),256f,210f,p)
    p.textSize=68f
    p.isFakeBoldText=true
    c.drawText(label.substringAfter(' '),256f,320f,p)
    return java.io.ByteArrayOutputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it); b.recycle(); it.toByteArray() }
}

@Composable
internal fun MediaDialog(server:String,token:String,a:MessageAttachment,close:()->Unit) {
    val ctx=LocalContext.current
    var file by remember { mutableStateOf<java.io.File?>(null) }
    var failed by remember { mutableStateOf(false) }
    val video=a.mimeType.startsWith("video/") || a.name.endsWith(".mp4",true)
    var player by remember { mutableStateOf<VideoView?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    LaunchedEffect(a.id) {
        var tmp:java.io.File?=null
        try {
            file=withContext(Dispatchers.IO) {
                val path=java.io.File.createTempFile("viewer-",if(video) ".mp4" else ".img",ctx.cacheDir)
                tmp=path
                val conn=java.net.URL(server.trimEnd('/')+"/api/v4/files/"+a.id).openConnection() as java.net.HttpURLConnection
                try {
                    conn.instanceFollowRedirects=false
                    conn.connectTimeout=15000
                    conn.readTimeout=60000
                    conn.setRequestProperty("Authorization","Bearer "+token)
                    check(conn.responseCode==200)
                    conn.inputStream.use { input -> path.outputStream().use { out ->
                        val buf=ByteArray(65536)
                        while(true) {
                            ensureActive()
                            val n=input.read(buf)
                            if(n<0) break
                            out.write(buf,0,n)
                        }
                    } }
                } finally { conn.disconnect() }
                path
            }
            awaitCancellation()
        } catch(e:CancellationException) { throw e }
        catch(e:Exception) { failed=true }
        finally { tmp?.delete() }
    }
    DisposableEffect(Unit) { onDispose { player?.stopPlayback() } }
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black),contentAlignment=Alignment.Center) {
            val path=file
            if(failed) Text("Не удалось открыть файл",color=androidx.compose.ui.graphics.Color.White)
            else if(path==null) CircularProgressIndicator()
            else if(video) AndroidView(factory={ context ->
                VideoView(context).apply {
                    player=this
                    setMediaController(MediaController(context).also { it.setAnchorView(this) })
                    setOnErrorListener { _,_,_ -> failed=true; true }
                    setVideoPath(path.absolutePath)
                    start()
                }
            },modifier=Modifier.fillMaxWidth().wrapContentHeight())
            else {
                val transform=rememberTransformableState { factor,pan,_ ->
                    zoom=(zoom*factor).coerceIn(1f,5f)
                    offset=if(zoom==1f) androidx.compose.ui.geometry.Offset.Zero else offset+pan
                }
                val drawable by produceState<android.graphics.drawable.Drawable?>(null,path) {
                    value=withContext(Dispatchers.IO) {
                        runCatching {
                            if(android.os.Build.VERSION.SDK_INT>=28) android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(path)) { decoder,info,_ ->
                                decoder.setTargetSampleSize((maxOf(info.size.width,info.size.height)+3071)/3072)
                            } else {
                                val options=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                                android.graphics.BitmapFactory.decodeFile(path.path,options)
                                options.inJustDecodeBounds=false
                                while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>3072) options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
                                android.graphics.drawable.BitmapDrawable(ctx.resources,requireNotNull(android.graphics.BitmapFactory.decodeFile(path.path,options)))
                            }
                        }.getOrNull()
                    }
                    if(value==null) failed=true
                }
                if(drawable==null) CircularProgressIndicator()
                else AndroidView(factory={ context -> ImageView(context).apply {
                    setImageDrawable(drawable)
                    (drawable as? android.graphics.drawable.Animatable)?.start()
                } },modifier=Modifier.fillMaxSize().graphicsLayer(scaleX=zoom,scaleY=zoom,translationX=offset.x,translationY=offset.y).transformable(transform))
                DisposableEffect(drawable) {
                    val anim=drawable as? android.graphics.drawable.Animatable
                    onDispose { anim?.stop() }
                }
            }
            FilledTonalIconButton(onClick=close,modifier=Modifier.align(Alignment.TopEnd).padding(12.dp)) { Icon(Icons.Default.Close,"Закрыть") }
        }
    }
}
