package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Entry(val month:String, val date:String, val file:MessageAttachment?=null, val url:String="") {
    val key get() = file?.let { "file:"+it.id } ?: "link:"+url
}
private val MessageAttachment.movie get()=mimeType.startsWith("video/") || name.endsWith(".mp4",true)
private fun sections(posts:List<MessageItem>):List<List<Entry>> {
    val month=SimpleDateFormat("LLLL yyyy",Locale.forLanguageTag("ru"))
    val day=SimpleDateFormat("d MMM",Locale.forLanguageTag("ru"))
    val tabs=List(3){mutableListOf<Entry>()}
    val seen=hashSetOf<String>()
    posts.forEach { post ->
        val date=Date(post.createdAt)
        val label=month.format(date).replaceFirstChar { it.uppercase() }
        val stamp=day.format(date)
        post.attachments.forEach { file ->
            if(seen.add("f:"+file.id)){
                val tab=if(file.movie || file.mimeType.startsWith("image/")) 0 else 1
                tabs[tab].add(Entry(label,stamp,file))
            }
        }
        chatUrls(post.text).forEach {
            if(seen.add("u:"+it.url)) tabs[2].add(Entry(label,stamp,url=it.url))
        }
    }
    return tabs
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArchiveMedia(server:String,token:String,channel:String,me:String,original:String,title:String,close:()->Unit) {
    val colors=MaterialTheme.colorScheme
    val ctx=LocalContext.current
    val single=original.isNotBlank()
    var page by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf(emptyList<MessageItem>()) }
    var busy by remember { mutableStateOf(true) }
    var more by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<MessageAttachment?>(null) }
    val previews=remember(server,token,channel){ android.util.LruCache<String,ImageBitmap>(42) }
    val slots=remember { Semaphore(3) }
    val states=listOf(rememberLazyGridState(),rememberLazyGridState(),rememberLazyGridState())
    LaunchedEffect(server,token,channel,original,page,attempt){
        busy=true
        error=false
        try {
            val result=withContext(Dispatchers.IO){
                val api=MattermostApi(server)
                if(!single) api.posts(channel,me,token,page=page).reversed()
                else api.original(original,channel,token).let{listOf(MessageItem(it.first,"",false,attachments=it.second))}
            }
            more=!single && result.size==60
            rows=(rows+result).distinctBy{it.postId}
        }catch(e:CancellationException){throw e}catch(_:Exception){error=true}
        finally {busy=false}
    }
    val tabs=remember(rows){sections(rows)}
    val groups=remember(tabs,tab){tabs[tab].groupBy{it.month}}
    val labels=listOf("Медиа","Файлы","Ссылки")
    ModalBottomSheet(scrimColor=panelScrim,onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        shape=sheetCorners,containerColor=panelTint(),
        contentColor=colors.onSurface,dragHandle=null) {
        Column(Modifier.fillMaxWidth().then(if(single) Modifier.heightIn(max=480.dp) else Modifier.fillMaxHeight(.88f))
            .waveBackdrop().background(colors.surface.copy(alpha=.62f)).padding(horizontal=14.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top=10.dp).size(38.dp,4.dp)
                .background(colors.onSurfaceVariant.copy(alpha=.32f),CircleShape))
            Row(Modifier.fillMaxWidth().padding(start=4.dp,top=10.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)) {
                    Text(if(single)"Исходное сообщение" else "Материалы чата",fontSize=21.sp,fontWeight=FontWeight.Bold)
                    Text(title,color=colors.onSurfaceVariant,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                IconButton(onClick=close,colors=IconButtonDefaults.iconButtonColors(containerColor=colors.surface.copy(alpha=.72f))){
                    GlassIcon(Icons.TwoTone.Close,"Закрыть",Modifier.size(20.dp))
                }
            }
            if(!single) Surface(shape=RoundedCornerShape(22.dp),color=colors.surfaceVariant.copy(alpha=.62f),border=glassEdge()){
                Row(Modifier.fillMaxWidth().padding(4.dp)) {
                    labels.forEachIndexed { index,name ->
                        val active=index==tab
                        val fill by animateColorAsState(if(active) colors.primary else Color.Transparent,label="Вкладка")
                        Surface(onClick={tab=index},modifier=Modifier.weight(1f),shape=RoundedCornerShape(19.dp),
                            color=fill,contentColor=if(active)colors.onPrimary else colors.onSurface){
                            Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.Center) {
                                Text(name,fontSize=14.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            LazyVerticalGrid(columns=if(tab==0 && !single) GridCells.Fixed(3) else GridCells.Fixed(1),
                state=states[tab], modifier=Modifier.fillMaxWidth().weight(1f,fill=!single),
                contentPadding=PaddingValues(top=10.dp,bottom=24.dp),
                horizontalArrangement=Arrangement.spacedBy(4.dp),
                verticalArrangement=Arrangement.spacedBy(if(tab==0)4.dp else 8.dp)) {
                if(single) {
                    rows.firstOrNull()?.let { post ->
                        if(post.text.isNotBlank()) item {Text(chatLinks(post.text,ctx),Modifier.padding(8.dp))}
                        items(post.attachments,key={it.id}) {AttachmentMessageBubble(it,server,token)}
                    }
                } else {
                    groups.forEach { (month,entries) ->
                        item(key="header:"+month,span={GridItemSpan(maxLineSpan)}) {
                            Text(month,Modifier.padding(start=4.dp,top=8.dp,bottom=6.dp),fontWeight=FontWeight.SemiBold,
                                fontSize=14.sp,color=colors.onSurfaceVariant)
                        }
                        items(entries,key={it.key}) { entry ->
                            if(tab==0) {
                                val file=requireNotNull(entry.file)
                                MediaCell(file,server,token,previews,slots){viewer=file}
                            } else ResourceRow(entry,server,token)
                        }
                    }
                }
                item(key="status",span={GridItemSpan(maxLineSpan)}) {
                    Column(Modifier.fillMaxWidth().padding(vertical=16.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        when {
                            busy -> CircularProgressIndicator(Modifier.size(26.dp),strokeWidth=2.dp)
                            error -> {
                                Text("Не удалось загрузить материалы",color=colors.onSurfaceVariant)
                                TextButton(onClick={busy=true;attempt++}) {Text("Повторить")}
                            }
                            !single && groups.isEmpty() -> {
                                GlassIcon(listOf(Icons.TwoTone.Photo,Icons.TwoTone.Folder,Icons.TwoTone.Link)[tab],null,
                                    Modifier.padding(12.dp).size(34.dp),tint=colors.primary)
                                Text(if(more)"В этой части переписки ничего нет" else listOf("Нет фото и видео","Нет файлов","Нет ссылок")[tab],
                                    color=colors.onSurfaceVariant)
                            }
                        }
                        if(more && !busy && !error) TextButton(onClick={busy=true;page++}){Text("Загрузить ещё")}
                    }
                }
            }
        }
        viewer?.let { file -> MediaDialog(server,token,file){viewer=null} }
    }
}

private fun preview(server:String, token:String, id:String):ImageBitmap? {
    if(!id.matches(Regex("[a-z0-9]{26}"))) return null
    val url=URL(server.trimEnd('/')+"/api/v4/files/"+id+"/thumbnail")
    if(url.protocol!="https") return null
    val connection=url.openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects=false
        connection.connectTimeout=5000
        connection.readTimeout=10000
        connection.setRequestProperty("Authorization","Bearer "+token)
        if(connection.responseCode!=200) return null
        val bytes=connection.inputStream.use { input ->
            val output=java.io.ByteArrayOutputStream()
            val block=ByteArray(8192)
            while(true){
                val count=input.read(block)
                if(count<0) break
                if(output.size()+count>1048576) return null
                output.write(block,0,count)
            }
            output.toByteArray()
        }
        val options=BitmapFactory.Options().apply {inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
        val side=maxOf(options.outWidth,options.outHeight)
        if(side !in 1..16384) return null
        options.inJustDecodeBounds=false
        options.inSampleSize=1
        while(side/options.inSampleSize>320) options.inSampleSize*=2
        return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)?.asImageBitmap()
    } finally {connection.disconnect()}
}

@Composable
private fun MediaCell(file:MessageAttachment,server:String,token:String,
    previews:android.util.LruCache<String,ImageBitmap>,slots:Semaphore,open:()->Unit) {
    val colors=MaterialTheme.colorScheme
    var image by remember(previews,file.id){mutableStateOf(previews.get(file.id))}
    var loading by remember(previews,file.id){mutableStateOf(image==null)}
    LaunchedEffect(previews,file.id){
        if(image==null) {
            try {
                image=slots.withPermit {
                    withContext(Dispatchers.IO){ preview(server,token,file.id)?.also{previews.put(file.id,it)} }
                }
            }catch(e:CancellationException){throw e}
            catch(_:Exception){image=null}
            finally {loading=false}
        }
    }
    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant)
        .clickable(onClickLabel="Открыть "+file.name,onClick=open),contentAlignment=Alignment.Center){
        val bitmap=image
        if(bitmap!=null) Image(bitmap,file.name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else if(loading) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
        else Column(Modifier.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){
            GlassIcon(if(file.movie) Icons.TwoTone.Videocam else Icons.TwoTone.Photo,null,tint=colors.primary)
            Text(file.name,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurfaceVariant)
        }
        if(file.movie) Row(Modifier.align(Alignment.BottomStart).padding(5.dp)
            .background(Color.Black.copy(alpha=.65f),CircleShape).padding(horizontal=6.dp,vertical=2.dp),
            verticalAlignment=Alignment.CenterVertically){
            GlassIcon(Icons.TwoTone.PlayArrow,"Видео",Modifier.size(14.dp),tint=Color.White)
            Text(formatAttachmentSize(file.size),fontSize=10.sp,color=Color.White,maxLines=1)
        }
    }
}

@Composable
private fun ResourceRow(entry:Entry,server:String,token:String){
    val ctx=LocalContext.current
    val colors=MaterialTheme.colorScheme
    val file=entry.file
    val uri=remember(entry.url){Uri.parse(entry.url)}
    var opening by remember(entry.key){mutableStateOf(false)}
    fun showError(message:String){android.widget.Toast.makeText(ctx,message,android.widget.Toast.LENGTH_SHORT).show()}
    Surface(shape=RoundedCornerShape(19.dp),border=glassEdge(),color=colors.surface.copy(alpha=.86f),
        enabled=!opening,onClick={
            if(file!=null){
                opening=true
                openMattermostAttachment(ctx,server,token,file){error->
                    opening=false
                    if(error!=null) showError(error)
                }
            } else try {
                require(uri.scheme?.lowercase() in listOf("https","http") && !uri.host.isNullOrBlank())
                ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,uri)
                    .addCategory(android.content.Intent.CATEGORY_BROWSABLE))
            }catch(_:Exception){showError("Не удалось открыть ссылку")}
        }){
        Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Box(Modifier.size(44.dp).background(colors.primary.copy(alpha=.12f),RoundedCornerShape(14.dp)),
                contentAlignment=Alignment.Center){
                val extension=file?.name?.substringAfterLast('.',"").orEmpty()
                if(extension.length in 1..4) Text(extension.uppercase(),fontSize=11.sp,fontWeight=FontWeight.Bold,color=colors.primary)
                else GlassIcon(if(file==null) Icons.TwoTone.Link else Icons.TwoTone.Description,null,tint=colors.primary)
            }
            Column(Modifier.weight(1f)){
                Text(file?.name ?: uri.host.orEmpty(),fontWeight=FontWeight.SemiBold,maxLines=2,
                    overflow=TextOverflow.Ellipsis,color=colors.onSurface)
                Text(entry.date+"  ·  "+(file?.let{formatAttachmentSize(it.size)} ?: entry.url),
                    fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurfaceVariant)
            }
            if(opening) CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp)
            else GlassIcon(Icons.TwoTone.OpenInNew,"Открыть",Modifier.size(18.dp),tint=colors.onSurfaceVariant)
        }
    }
}
