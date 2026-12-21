package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.Manifest
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*

@Composable
internal fun CallButton(chat:ChatItem,server:String,token:String,me:String) {
    val ctx=LocalContext.current
    var show by remember { mutableStateOf(false) }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if(it) VoiceCalls.start(ctx,Line(chat,server,token,me))
        else VoiceCalls.problem="Для разговора нужен доступ к микрофону"
    }
    IconButton(onClick={show=true}) { GlassIcon(Icons.TwoTone.Call,"Аудиозвонок") }
    if(show) {
        val records by produceState<List<CallRecord>>(emptyList(),chat.id) {
            value=withContext(Dispatchers.IO) { ChatCache(ctx,token,server).calls().filter { it.channel==chat.id } }
        }
        GlassPrompt(onDismissRequest={show=false},title={Text(chat.name)},text={
            Column {
                Text("Аудиозвонок в Mattermost",style=MaterialTheme.typography.titleMedium)
                if(records.isNotEmpty()) {
                    Text("Недавние звонки на устройстве",Modifier.padding(vertical=12.dp))
                    LazyColumn(Modifier.heightIn(max=240.dp)) {
                        items(records) { r ->
                            val date=java.text.SimpleDateFormat("dd.MM  HH:mm",java.util.Locale.getDefault()).format(java.util.Date(r.date))
                            Text(date+"  "+r.result+if(r.seconds>0) " · "+clock(r.seconds) else "",
                                Modifier.padding(vertical=6.dp),style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },dismissButton={TextButton(onClick={show=false}) { Text("Отмена") }},
        confirmButton={Button(onClick={
            show=false
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }) { Text("Позвонить") }})
    }
}

private fun clock(s:Long)="%02d:%02d".format(s/60,s%60)

@Composable
internal fun CallScreen(token:String?,server:String,standalone:Boolean=false,autoAnswer:Boolean=false,consumed:()->Unit={}) {
    val ctx=LocalContext.current
    val voice=VoiceCalls
    val call=voice.line
    if(call==null) {
        if(voice.problem.isNotBlank()) GlassPrompt(onDismissRequest={voice.problem=""},title={Text("Аудиозвонок")},
            text={Text(voice.problem)},confirmButton={TextButton(onClick={voice.problem=""}) { Text("Закрыть") }})
        return
    }
    if(token!=call.token || server!=call.server) {
        LaunchedEffect(call,token) { if(voice.line===call) voice.end() }
        return
    }
    key(call.key) {
        val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if(voice.line===call && voice.ringing) {
                if(ok) voice.start(ctx,call) else android.widget.Toast.makeText(ctx,"Разрешите доступ к микрофону",0).show()
            }
        }
        LaunchedEffect(autoAnswer) {
            if(autoAnswer && voice.ringing && voice.line===call) {
                consumed()
                permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        var elapsed by remember { mutableLongStateOf(0) }
        val start=voice.since
        LaunchedEffect(start) {
            if(start!=0L) while(isActive) { elapsed=(SystemClock.elapsedRealtime()-start)/1000; delay(500) }
        }
        val controls:@Composable ()->Unit = {
            Surface(shape=panelShape,border=glassEdge(),color=panelTint()) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(18.dp)) {
                    val portrait by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,call.key) {
                        val id=call.chat.peerId ?: return@produceState
                        value=withContext(Dispatchers.IO) {
                            runCatching { decodeAvatar(MattermostApi(call.server).profileImage(id,call.token)) }.getOrNull()
                        }
                    }
                    ProfileAvatar(call.chat.initials,portrait,92)
                    Text(call.chat.name,style=MaterialTheme.typography.headlineSmall,maxLines=2)
                    Text(when {
                        voice.ringing -> "Входящий аудиозвонок"
                        start!=0L -> clock(elapsed)
                        call.incomingId.isEmpty() -> "Вызываем…"
                        else -> "Подключаемся…"
                    })
                    if(!voice.ringing) {
                        Row(horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            FilledTonalIconToggleButton(checked=voice.muted,onCheckedChange={voice.mute()}) {
                                GlassIcon(if(voice.muted) Icons.TwoTone.MicOff else Icons.TwoTone.Mic,"Микрофон")
                            }
                            FilledTonalIconToggleButton(checked=voice.speaker,onCheckedChange={voice.route()}) {
                                GlassIcon(if(voice.speaker) Icons.TwoTone.VolumeUp else Icons.TwoTone.Hearing,"Громкая связь")
                            }
                        }
                        voice.devices().forEach { device ->
                            TextButton(onClick={voice.route(device)}) { Text("Bluetooth · "+device.productName) }
                        }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        if(voice.ringing) Button(colors=ButtonDefaults.buttonColors(containerColor=Color(0xff087849)),onClick={
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        }) { Text("Принять",color=Color.White) }
                        Button(colors=ButtonDefaults.buttonColors(containerColor=Color(0xffbd2639)),onClick={voice.end(decline=true)}) {
                            Text(if(voice.ringing) "Отклонить" else "Завершить",color=Color.White)
                        }
                    }
                }
            }
        }
        if(standalone) controls()
        else Dialog(onDismissRequest={},properties=DialogProperties(dismissOnBackPress=false,dismissOnClickOutside=false)) { controls() }
    }
}
