package ru.example.teamchat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class HistoryHit(val id:String,val text:String,val time:Long)
private fun sounds(ctx:Context)=ctx.getSharedPreferences("chat-tones",0)
internal fun soundChannel(ctx:Context,id:String,default:String):String {
    val channel=sounds(ctx).getString(id,null) ?: return default
    return if(ctx.getSystemService(NotificationManager::class.java).getNotificationChannel(channel)!=null) channel else default
}

private fun chooseSound(ctx:Context,id:String,uri:Uri?,name:String) {
    val prefs=sounds(ctx)
    if(uri==null) {
        prefs.edit().remove(id).remove("$id-title").apply()
        return
    }
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val key="chat-"+java.util.UUID.nameUUIDFromBytes("$id|$uri".toByteArray())
    val channel=NotificationChannel(key,"Чат · $name",NotificationManager.IMPORTANCE_DEFAULT)
    channel.setShowBadge(true)
    channel.setSound(uri,AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
    manager.createNotificationChannel(channel)
    prefs.edit().putString(id,key).putString("$id-title",name).apply()
    runCatching { RingtoneManager.getRingtone(ctx,uri)?.play() }
}

// Launchers derive the badge from active notifications. Update them silently
// when a different client reads a conversation.
internal fun syncBadge(ctx:Context,id:String,count:Int) {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val key=id.hashCode()
    runCatching {
        val old=manager.activeNotifications.firstOrNull { it.id==key }?.notification ?: return
        if(count==0) manager.cancel(key)
        else if(count>0 && old.number!=count) {
            val revised=Notification.Builder.recoverBuilder(ctx,old).setOnlyAlertOnce(true).setNumber(count).build()
            manager.notify(key,revised)
        }
    }
}

@Composable
internal fun ChatTools(page:String,server:String,token:String,channel:String,messages:List<MessageItem>,
    change:(String)->Unit,wall:()->Unit,jump:(String)->Unit,pinsChanged:()->Unit) {
    val ctx=LocalContext.current
    val api=remember(server) {MattermostApi(server)}
    val scope=rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<HistoryHit>()) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<HistoryHit?>(null) }
    val pins=page=="pins"
    val audio=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            chooseSound(ctx,channel,uri,"Свой файл")
            change("")
        }.onFailure { error="Не удалось открыть файл. Выберите локальную мелодию." }
    }
    LaunchedEffect(query,page) {
        error=""
        val term=query.trim()
        if(!pins && (page!="search" || term.isEmpty())) { results=emptyList();searching=false;return@LaunchedEffect }
        results=messages.asReversed().filter { if(pins) it.pinned else it.text.contains(term,true) }
            .map {HistoryHit(it.postId,it.summary(),it.createdAt)}
        searching=true
        if(!pins) delay(400)
        try {
            val found=linkedMapOf<String,HistoryHit>()
            var before=""
            while(isActive) {
                val batch=withContext(Dispatchers.IO) {api.history(channel,token,pins,before)}
                for(hit in batch) if(pins || hit.text.contains(term,true)) found[hit.id]=hit
                results=found.values.toList()
                if(pins || batch.isEmpty() || batch.last().id==before) break
                before=batch.last().id
                delay(120)
            }
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {error="История загружена не полностью. Проверьте подключение."}
        finally {searching=false}
    }
    val detail=selected
    AlertDialog(onDismissRequest={if(detail!=null) selected=null else change("")},
        title={Text(when {detail!=null->"Сообщение";pins->"Закреплённые";page=="search"->"Поиск в чате";page=="tone"->"Звук чата";else->"Настройки чата"})},
        text={Column(Modifier.fillMaxWidth()) {
            when {
                detail!=null -> {
                    LazyColumn(Modifier.heightIn(max=320.dp)) {item { Text(detail.text) }}
                    if(messages.any {it.postId==detail.id}) TextButton(onClick={change("");jump(detail.id)}) {Text("Перейти к сообщению")}
                    if(pins) TextButton(onClick={scope.launch {
                        try {
                            withContext(Dispatchers.IO) {api.setPinned(detail.id,false,token)}
                            pinsChanged();change("")
                        } catch(e:Exception) { error="Не удалось открепить сообщение" }
                    }}) {Text("Открепить")}
                }
                page=="menu" -> {
                    TextButton(onClick={change("pins")}) {Text("Закреплённые сообщения")}
                    TextButton(onClick={change("tone")}) {Text("Звук уведомлений")}
                    TextButton(onClick={change("");wall()}) {Text("Фон чата")}
                }
                page=="tone" -> {
                    Text("Сейчас · "+sounds(ctx).getString("$channel-title","Системный"),fontSize=13.sp)
                    TextButton(onClick={chooseSound(ctx,channel,null,"");change("")}) {Text("Системный")}
                    listOf("retro_echo" to "Ретро · Ой-ой","retro_bell" to "Ретро · Звонок","retro_pop" to "Ретро · Капля").forEach { (file,name) ->
                        TextButton(onClick={
                            chooseSound(ctx,channel,Uri.parse("android.resource://"+ctx.packageName+"/raw/"+file),name)
                            change("")
                        }) {Text(name)}
                    }
                    TextButton(onClick={audio.launch(arrayOf("audio/*"))}) {Text("Выбрать аудиофайл")}
                }
                else -> {
                    if(!pins) OutlinedTextField(query,{query=it},singleLine=true,placeholder={Text("Найти сообщение")})
                    if(searching) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=8.dp))
                    if(!searching && results.isEmpty() && (pins || query.isNotBlank())) Text(if(pins) "Нет закреплённых сообщений" else "Ничего не найдено")
                    LazyColumn(Modifier.heightIn(max=350.dp)) {
                        items(results,key={it.id}) { hit ->
                            Column(Modifier.fillMaxWidth().clickable { selected=hit }.padding(vertical=10.dp)) {
                                Text(SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(Date(hit.time)),fontSize=12.sp,color=MaterialTheme.colorScheme.primary)
                                Text(hit.text,maxLines=3)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
            if(error.isNotEmpty()) Text(error,color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={TextButton(onClick={if(detail!=null) selected=null else change("")}) {Text(if(detail!=null) "Назад" else "Закрыть")}})
}
