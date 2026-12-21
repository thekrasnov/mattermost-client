package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*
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
    IconButton(onClick={if(VoiceCalls.line!=null) VoiceCalls.minimized=false else show=true}) { GlassIcon(Icons.TwoTone.Call,"Аудиозвонок") }
    if(show) {
        val records by produceState<List<CallRecord>>(emptyList(),chat.id) {
            value=withContext(Dispatchers.IO) { ChatCache(ctx,token,server).calls().filter { it.channel==chat.id } }
        }
        GlassPrompt(onDismissRequest={show=false},title={Text(chat.name)},text={
            Column {
                Text("Аудиозвонок в Mattermost",color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.titleMedium)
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
internal fun CallScreen(token:String?,server:String,standalone:Boolean=false,autoAnswer:Boolean=false,consumed:()->Unit={},openConversation:(ChatItem)->Unit={}) {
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
        val status=when {
            voice.ringing -> "Входящий аудиозвонок"
            start!=0L -> clock(elapsed)
            call.incomingId.isEmpty() -> "Вызываем…"
            else -> "Подключаемся…"
        }
        val c=MaterialTheme.colorScheme
        if(voice.minimized && !standalone && !voice.ringing) {
            Surface(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=10.dp,vertical=3.dp),
                shape=CircleShape,color=panelTint(),contentColor=c.onSurface,border=glassEdge()) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable {voice.minimized=false}.padding(start=14.dp).heightIn(min=48.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        GlassIcon(Icons.TwoTone.Call,"Вернуться к звонку",tint=c.primary)
                        Text(call.chat.name,Modifier.weight(1f),color=c.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(status,fontSize=13.sp,color=c.primary,maxLines=1)
                    }
                    IconButton(onClick={voice.mute()}) {
                        GlassIcon(if(voice.muted) Icons.TwoTone.MicOff else Icons.TwoTone.Mic,
                            if(voice.muted)"Включить микрофон" else "Выключить микрофон",
                            tint=if(voice.muted)c.error else c.onSurface)
                    }
                    IconButton(onClick={voice.end()}) { GlassIcon(Icons.TwoTone.CallEnd,"Завершить",tint=c.error) }
                }
            }
        } else {
        val controls:@Composable ()->Unit = {
            val portrait by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,call.key) {
                val id=call.chat.peerId ?: return@produceState
                value=withContext(Dispatchers.IO) {
                    runCatching { decodeAvatar(MattermostApi(call.server).profileImage(id,call.token)) }.getOrNull()
                }
            }
            val dark=c.surface.luminance()<.4f
            val base=if(dark)Color(0xff101c2a) else Color(0xffe6f4ff)
            val wash=androidx.compose.ui.graphics.lerp(base,c.primary,if(dark).24f else .17f)
            val ink=if(dark)Color.White else Color(0xff10263d)
            BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(wash,base,wash)))
                .safeDrawingPadding().padding(horizontal=16.dp,vertical=12.dp)) {
                val height=maxHeight
                val compact=height<560.dp
                val diameter=if(compact)88 else 128
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min=height),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceBetween){
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        if(!voice.ringing && !standalone) {
                            FilledTonalIconButton(onClick={voice.minimized=true}) {
                                GlassIcon(Icons.TwoTone.KeyboardArrowDown,"Свернуть звонок")
                            }
                        } else Spacer(Modifier.size(48.dp))
                        Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                            Text("ГК Боливар",color=ink,fontWeight=FontWeight.Medium)
                        }
                        if(!voice.ringing) {
                            FilledTonalIconButton(onClick={openConversation(call.chat)}) {
                                GlassIcon(Icons.TwoTone.Forum,"Перейти в чат")
                            }
                        } else Spacer(Modifier.size(48.dp))
                    }
                    Column(Modifier.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        VideoPanel(call, compact) {
                        Box(Modifier.size((diameter+48).dp),contentAlignment=Alignment.Center) {
                            if(start==0L) {
                                val pulse=rememberInfiniteTransition(label="Вызов")
                                val fraction by pulse.animateFloat(0f,1f,
                                    infiniteRepeatable(tween(1600,easing=LinearEasing)),label="Волна")
                                Box(Modifier.size(diameter.dp).graphicsLayer {
                                    scaleX=1f+.34f*fraction;scaleY=scaleX;alpha=1f-fraction
                                }.background(c.primary.copy(alpha=.25f),CircleShape))
                            }
                            Box(Modifier.border(glassEdge(),CircleShape).background(c.surface.copy(alpha=.48f),CircleShape)
                                .padding(6.dp)){ ProfileAvatar(call.chat.initials,portrait,diameter) }
                        }
                        }
                        Text(call.chat.name,color=ink,fontWeight=FontWeight.Bold,
                            style=MaterialTheme.typography.headlineMedium,maxLines=2,overflow=TextOverflow.Ellipsis,
                            textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                        Text(status,color=ink,fontSize=19.sp)
                        if(voice.muted)Text("Микрофон выключен",color=ink,fontSize=14.sp)
                    }
                    Surface(Modifier.fillMaxWidth().widthIn(max=500.dp),shape=RoundedCornerShape(34.dp),
                        color=c.surface.copy(alpha=if(dark).96f else .87f),contentColor=ink,border=glassEdge()) {
                        Column(Modifier.padding(horizontal=8.dp,vertical=16.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
                            if(!voice.ringing) RouteControls()
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                                CallKey(if(voice.ringing)"Отклонить" else "Завершить",Icons.TwoTone.CallEnd,
                                    Color(0xffc42c40),large=true){voice.end(decline=true)}
                                if(voice.ringing) CallKey("Ответить",Icons.TwoTone.Call,Color(0xff087849),large=true) {
                                    permission.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    }
                }
            }
        }
        if(standalone) controls()
        else Dialog(onDismissRequest={if(!voice.ringing)voice.minimized=true},
            properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnBackPress=!voice.ringing,
                dismissOnClickOutside=false,decorFitsSystemWindows=false)) {
            val window=(LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { window?.setLayout(-1,-1) }
            controls()
        }
        }
    }
}

@Composable
private fun CallKey(label:String,icon:ImageVector,fill:Color,large:Boolean=false,action:()->Unit) {
    val ink=if(fill.luminance()>.179f) Color.Black else Color.White
    Column(Modifier.widthIn(max=if(large)125.dp else 98.dp).clip(RoundedCornerShape(18.dp))
        .clickable(onClick=action).padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(if(large)68.dp else 54.dp).background(fill,CircleShape).border(glassEdge(),CircleShape),
            contentAlignment=Alignment.Center){GlassIcon(icon,null,Modifier.size(if(large)32.dp else 26.dp),tint=ink)}
        Text(label,color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,maxLines=2,
            textAlign=androidx.compose.ui.text.style.TextAlign.Center,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
private fun RouteControls() {
    val voice=VoiceCalls
    val c=MaterialTheme.colorScheme
    var picker by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(voice.devices()) }
    var current by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while(isActive) {
            devices=voice.devices()
            current=voice.routeId()
            delay(1000)
        }
    }
    val bluetooth=devices.firstOrNull{it.id==current}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
        CallKey(if(voice.muted)"Включить" else "Микрофон",
            if(voice.muted)Icons.TwoTone.MicOff else Icons.TwoTone.Mic,
            if(voice.muted)c.error else c.surfaceVariant){voice.mute()}
        CallKey("Динамик",if(voice.speaker)Icons.TwoTone.VolumeUp else Icons.TwoTone.Hearing,
            if(voice.speaker)c.primary else c.surfaceVariant){voice.route()}
        if(android.os.Build.VERSION.SDK_INT>=31) {
            CallKey("Bluetooth",Icons.TwoTone.Bluetooth,if(bluetooth!=null)c.primary else c.surfaceVariant){picker=!picker}
        }
    }
    if(picker) {
        if(devices.isEmpty()) Text("Подключите гарнитуру в настройках Bluetooth",color=c.onSurface,fontSize=14.sp)
        devices.forEach { device ->
            TextButton(onClick={voice.route(device);picker=false}) {
                Text((if(current==device.id)"✓ " else "")+device.productName)
            }
        }
        TextButton(onClick={voice.earpiece();picker=false}) {Text("Разговорный динамик")}
    } else if(bluetooth!=null) Text(bluetooth.productName.toString(),color=c.onSurface,maxLines=1,fontSize=14.sp)
}
