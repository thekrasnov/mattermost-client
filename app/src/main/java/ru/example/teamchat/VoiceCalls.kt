package ru.example.teamchat

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.*
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.webrtc.PeerConnection

private const val ONGOING=90222
private const val RING=90223
private const val ROUTE="calls-audio"
internal data class CallRecord(val channel:String,val date:Long,val result:String,val seconds:Long,val incoming:Boolean?=null)
internal data class Line(val chat:ChatItem,val server:String,val token:String,val me:String,
    val incomingId:String="",val created:Long=System.currentTimeMillis(),val key:String=java.util.UUID.randomUUID().toString())

internal const val RING_CHANNEL="calls-incoming-v2"

internal fun ringChannel(ctx:Context):NotificationChannel {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    // Keep existing choices (including a muted ringtone) when upgrading.
    manager.getNotificationChannel("calls-ring")?.let { return it }
    manager.getNotificationChannel(RING_CHANNEL)?.let { return it }
    val channel=NotificationChannel(RING_CHANNEL,"Входящие звонки",NotificationManager.IMPORTANCE_HIGH)
    channel.enableVibration(true)
    channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
    manager.createNotificationChannel(channel)
    return channel
}

private fun callNotice(ctx:Context,line:Line,incoming:Boolean):Notification {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val id=if(incoming) ringChannel(ctx).id else ROUTE
    if(!incoming) manager.createNotificationChannel(NotificationChannel(id,"Разговор",
        NotificationManager.IMPORTANCE_LOW).apply {setSound(null,null)})
    val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    fun screen(answer:Boolean)=PendingIntent.getActivity(ctx,if(answer) 90227 else 90226,
        Intent(ctx,IncomingCallActivity::class.java).setAction(line.key)
            .putExtra("answer",answer)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),flags)
    val open=if(incoming) screen(false) else PendingIntent.getActivity(ctx,90224,
        Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("open_channel_id",line.chat.id).putExtra("show_voice",true),flags)
    val end=PendingIntent.getBroadcast(ctx,90225,Intent(ctx,EndCallReceiver::class.java).setAction(line.key),flags)
    val builder=Notification.Builder(ctx,id).setSmallIcon(android.R.drawable.sym_action_call)
        .setCategory(Notification.CATEGORY_CALL).setVisibility(Notification.VISIBILITY_PRIVATE)
        .setContentTitle(line.chat.name).setContentText(if(incoming) "Входящий аудиозвонок" else "Аудиозвонок")
        .setContentIntent(open).setOngoing(true)
    fun action(title:String,intent:PendingIntent) {
        builder.addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,title,intent).build())
    }
    if(incoming) {
        val accept=screen(true)
        builder.setTimeoutAfter(30000L)
        if(Build.VERSION.SDK_INT<34 || manager.canUseFullScreenIntent()) builder.setFullScreenIntent(open,true)
        if(Build.VERSION.SDK_INT>=31) {
            val person=Person.Builder().setName(line.chat.name.ifBlank{"Сотрудник"}).setImportant(true).build()
            builder.setStyle(Notification.CallStyle.forIncomingCall(person,end,accept))
        } else {
            action("Отклонить",end)
            action("Ответить",accept)
        }
    } else action("Завершить",end)
    return builder.build().apply { if(incoming) this.flags=this.flags or Notification.FLAG_INSISTENT }
}

private fun missedNotice(ctx:Context,call:Line) {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val id="calls-missed"
    manager.createNotificationChannel(NotificationChannel(id,"Пропущенные звонки",NotificationManager.IMPORTANCE_DEFAULT))
    val open=PendingIntent.getActivity(ctx,90228,Intent(ctx,MainActivity::class.java)
        .setAction("missed."+call.chat.id)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra("open_channel_id",call.chat.id),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    manager.notify(call.chat.id,90228,Notification.Builder(ctx,id)
        .setSmallIcon(android.R.drawable.sym_action_call)
        .setCategory(if(Build.VERSION.SDK_INT>=31) Notification.CATEGORY_MISSED_CALL else Notification.CATEGORY_EVENT)
        .setVisibility(Notification.VISIBILITY_PRIVATE).setWhen(call.created)
        .setContentTitle("Пропущенный звонок").setContentText(call.chat.name)
        .setAutoCancel(true).setContentIntent(open).build())
}

class EndCallReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(VoiceCalls.line?.key==intent.action && intent.action!=null) VoiceCalls.end(decline=true)
    }
}

class VoiceService:Service() {
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        val line=VoiceCalls.line
        if(line==null || VoiceCalls.ringing) { stopSelf(); return START_NOT_STICKY }
        runCatching {
            val notice=callNotice(this,line,false)
            if(Build.VERSION.SDK_INT>=30) startForeground(ONGOING,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(ONGOING,notice)
            VoiceCalls.begin(line)
        } .onFailure { failure ->
            VoiceCalls.end(when {
                failure is SecurityException -> "Нет доступа к микрофону. Проверьте разрешение и повторите звонок из открытого приложения."
                failure.message=="focus" -> "Телефон не предоставил доступ к звуку. Завершите другой вызов и повторите."
                else -> "Не удалось запустить аудиослужбу (A01)"
            })
            stopSelf()
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        if(VoiceCalls.running) VoiceCalls.end()
        super.onDestroy()
    }
}

internal object VoiceCalls {
    val historyRevision=kotlinx.coroutines.flow.MutableStateFlow(0L)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var engine:CallTransport?=null
    private lateinit var ctx:Context
    private var previousMode=AudioManager.MODE_NORMAL
    private var previousSpeaker=false
    private var focus:AudioFocusRequest?=null
    private var job:Job?=null
    private var timeout:Job?=null
    private var watch:Job?=null
    private var answered=false
    private var connected=false
    private val seen=linkedSetOf<String>()
    var line by mutableStateOf<Line?>(null); private set
    var minimized by mutableStateOf(false)
    var ringing by mutableStateOf(false); private set
    var videoServers = emptyList<PeerConnection.IceServer>(); private set
    var since by mutableLongStateOf(0L); private set
    var muted by mutableStateOf(false); private set
    var speaker by mutableStateOf(false); private set
    var problem by mutableStateOf("")
    var running=false; private set
    private val audio get()=ctx.getSystemService(AudioManager::class.java)
    fun incoming(context:Context,call:Line) {
        scope.launch {
            if(line!=null || call.incomingId.isBlank() || !seen.add(call.incomingId)) return@launch
            if(seen.size>64) seen.remove(seen.first())
            ctx=context.applicationContext
            val store=MattermostSessionStore(ctx)
            if(store.readToken()!=call.token || store.serverUrl!=call.server) return@launch
            problem=""
            minimized=false
            ringing=true
            line=call
            runCatching { ctx.getSystemService(NotificationManager::class.java).notify(RING,callNotice(ctx,call,true)) }
            watch=scope.launch {
                val api=MattermostApi(call.server)
                while(line===call && ringing) {
                    delay(4000)
                    val state=try {
                        withContext(Dispatchers.IO) { api.ringState(call.chat,call.me,call.token,call.incomingId) }
                    } catch(e:CancellationException){throw e} catch(_:Exception){continue}
                    if(line===call && ringing && state!="ring") {
                        end(elsewhere=state=="handled")
                        break
                    }
                }
            }
            timeout=scope.launch { delay(30000); if(line===call && ringing) end() }
        }
    }
    fun start(context:Context,call:Line) {
        if(line!=null && (line!==call || !ringing)) return
        if(call.incomingId.isNotEmpty() && line!==call) return
        val session=MattermostSessionStore(context)
        if(session.readToken()!=call.token || session.serverUrl!=call.server) return
        ctx=context.applicationContext
        watch?.cancel()
        watch=null
        timeout?.cancel()
        ringing=false
        ctx.getSystemService(NotificationManager::class.java).cancel(RING)
        minimized=false
        line=call
        answered=call.incomingId.isNotBlank()
        connected=false
        videoServers=emptyList()
        since=0
        muted=false
        speaker=false
        problem=""
        runCatching { ctx.startForegroundService(Intent(ctx,VoiceService::class.java)) }
            .onFailure { end("Не удалось начать звонок. Откройте приложение и проверьте доступ к микрофону.") }
    }
    fun begin(call:Line) {
        if(running || line!==call) return
        running=true
        previousMode=audio.mode
        previousSpeaker=audio.isSpeakerphoneOn
        val req=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener { loss -> if(loss==AudioManager.AUDIOFOCUS_LOSS && line===call) end("Звук занят другим приложением") }.build()
        check(audio.requestAudioFocus(req)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED) { "focus" }
        focus=req
        audio.mode=AudioManager.MODE_IN_COMMUNICATION
        timeout=scope.launch { delay(42000); if(line===call && since==0L) end(if(connected) "Нет ответа" else "Не удалось подключиться") }
        job=scope.launch {
            try {
                val servers=withContext(Dispatchers.IO) {
                    val api=MattermostApi(call.server)
                    if(call.incomingId.isNotEmpty() && api.activeIncoming(call.chat,call.me,call.token)!=call.incomingId) error("ended")
                    api.ice(call.token)
                }
                if(line!==call) return@launch
                val transport=CallTransport(ctx,call.chat.id,call.me,
                    { connected=true; update() },{ answered=true; update() },{ end(it) })
                engine=transport
                transport.mute(muted)
                videoServers=servers
                transport.start(call.server,call.token,servers)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) {
                if(line===call) end(when {
                    e.message=="ended" -> "Вызов уже завершён"
                    e is java.net.UnknownHostException -> "Сервер звонков недоступен. Проверьте сеть (N01)"
                    e is java.net.SocketTimeoutException -> "Сервер звонков не ответил вовремя (N02)"
                    e is javax.net.ssl.SSLException -> "Не удалось проверить защищённое соединение с сервером (N03)"
                    else -> "Не удалось получить параметры Mattermost Calls (C01)"
                })
            }
        }
    }
    private fun update() {
        if(connected && answered && since==0L) since=SystemClock.elapsedRealtime()
    }
    fun mute() { muted=!muted; engine?.mute(muted) }
    fun route(device:AudioDeviceInfo?=null) {
        runCatching {
            if(Build.VERSION.SDK_INT>=31) {
                val target=device ?: audio.availableCommunicationDevices.firstOrNull {
                    it.type==if(speaker) AudioDeviceInfo.TYPE_BUILTIN_EARPIECE else AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if(target==null) audio.clearCommunicationDevice() else check(audio.setCommunicationDevice(target))
                speaker=target?.type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            } else {
                audio.isSpeakerphoneOn=!speaker
                speaker=audio.isSpeakerphoneOn
            }
        }.onFailure { android.widget.Toast.makeText(ctx,"Аудиоустройство недоступно",0).show() }
    }
    fun routeId():Int {
        if(Build.VERSION.SDK_INT<31 || !running) return 0
        val current=runCatching { audio.communicationDevice }.getOrNull()
        speaker=current?.type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        return current?.id ?: 0
    }
    fun earpiece() {
        if(Build.VERSION.SDK_INT>=31) {
            val device=runCatching { audio.availableCommunicationDevices.firstOrNull {
                it.type==AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            } }.getOrNull()
            if(device!=null) route(device) else android.widget.Toast.makeText(ctx,"Разговорный динамик недоступен",0).show()
        }
    }
    fun devices():List<AudioDeviceInfo> = if(Build.VERSION.SDK_INT>=31)
        runCatching { audio.availableCommunicationDevices.filter { it.type==AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type==AudioDeviceInfo.TYPE_BLE_HEADSET } }.getOrDefault(emptyList()) else emptyList()
    fun end(reason:String="",decline:Boolean=false,elsewhere:Boolean=false) {
        val call=line ?: return
        val missed=ringing && !decline && !elsewhere
        val reject=ringing && decline
        val duration=if(since==0L) 0 else (SystemClock.elapsedRealtime()-since)/1000
        val result=when {
            elsewhere -> "На другом устройстве"
            missed -> "Пропущенный"
            reject -> "Отклонённый"
            since==0L -> "Без соединения"
            call.incomingId.isNotEmpty() -> "Входящий"
            else -> "Исходящий"
        }
        line=null
        ringing=false
        videoServers=emptyList()
        since=0
        job?.cancel()
        watch?.cancel()
        watch=null
        timeout?.cancel()
        runCatching { engine?.close() }
        engine=null
        ctx.getSystemService(NotificationManager::class.java).cancel(RING)
        if(missed && MattermostSessionStore(ctx).readToken()==call.token) runCatching { missedNotice(ctx,call) }
        if(running) {
            running=false
            runCatching {
                if(Build.VERSION.SDK_INT>=31) audio.clearCommunicationDevice() else audio.isSpeakerphoneOn=previousSpeaker
                audio.mode=previousMode
                focus?.let { audio.abandonAudioFocusRequest(it) }
            }
            focus=null
        }
        ctx.stopService(Intent(ctx,VoiceService::class.java))
        problem=reason
        scope.launch(Dispatchers.IO) {
            val cache=ChatCache(ctx,call.token,call.server)
            cache.recordCall(CallRecord(call.chat.id,call.created,result,duration,call.incomingId.isNotBlank()))
            historyRevision.value=SystemClock.elapsedRealtimeNanos()
            if(reject) runCatching { MattermostApi(call.server).decline(call.chat.id,call.token) }
        }
    }
}
