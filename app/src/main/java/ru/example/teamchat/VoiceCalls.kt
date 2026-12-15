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
internal data class CallRecord(val channel:String,val date:Long,val result:String,val seconds:Long)
internal data class Line(val chat:ChatItem,val server:String,val token:String,val me:String,
    val incomingId:String="",val created:Long=System.currentTimeMillis(),val key:String=java.util.UUID.randomUUID().toString())

private fun callNotice(ctx:Context,line:Line,incoming:Boolean):Notification {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val id=if(incoming) "calls-ring" else ROUTE
    val channel=NotificationChannel(id,if(incoming) "Входящие звонки" else "Разговор",
        if(incoming) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW)
    if(incoming) {
        channel.enableVibration(true)
        channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
    } else channel.setSound(null,null)
    manager.createNotificationChannel(channel)
    val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    val open=PendingIntent.getActivity(ctx,90224,Intent(ctx,MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra("open_channel_id",line.chat.id),flags)
    val end=PendingIntent.getBroadcast(ctx,90225,Intent(ctx,EndCallReceiver::class.java).setAction(line.key),flags)
    return Notification.Builder(ctx,id).setSmallIcon(android.R.drawable.sym_action_call)
        .setCategory(Notification.CATEGORY_CALL).setVisibility(Notification.VISIBILITY_PRIVATE)
        .setContentTitle(line.chat.name).setContentText(if(incoming) "Входящий вызов · нажмите, чтобы ответить" else "Аудиозвонок")
        .setContentIntent(open).setOngoing(true)
        .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,if(incoming) "Отклонить" else "Завершить",end).build())
        .apply { if(incoming) setTimeoutAfter(30000) }.build()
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
        }.onFailure { VoiceCalls.end("Не удалось запустить микрофон"); stopSelf() }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        if(VoiceCalls.running) VoiceCalls.end()
        super.onDestroy()
    }
}

internal object VoiceCalls {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var engine:CallTransport?=null
    private lateinit var ctx:Context
    private var previousMode=AudioManager.MODE_NORMAL
    private var previousSpeaker=false
    private var focus:AudioFocusRequest?=null
    private var job:Job?=null
    private var timeout:Job?=null
    private var answered=false
    private var connected=false
    private val seen=linkedSetOf<String>()
    var line by mutableStateOf<Line?>(null); private set
    var ringing by mutableStateOf(false); private set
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
            ringing=true
            line=call
            runCatching { ctx.getSystemService(NotificationManager::class.java).notify(RING,callNotice(ctx,call,true)) }
            timeout=scope.launch { delay(30000); if(line===call && ringing) end() }
        }
    }
    fun start(context:Context,call:Line) {
        if(line!=null && (line!==call || !ringing)) return
        if(call.incomingId.isNotEmpty() && line!==call) return
        val session=MattermostSessionStore(context)
        if(session.readToken()!=call.token || session.serverUrl!=call.server) return
        ctx=context.applicationContext
        timeout?.cancel()
        ringing=false
        ctx.getSystemService(NotificationManager::class.java).cancel(RING)
        line=call
        answered=call.incomingId.isNotBlank()
        connected=false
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
        check(audio.requestAudioFocus(req)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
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
                transport.start(call.server,call.token,servers)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { end(if(e.message=="ended") "Вызов уже завершён" else "Проверьте подключение и доступ к Mattermost Calls") }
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
    fun devices():List<AudioDeviceInfo> = if(Build.VERSION.SDK_INT>=31)
        runCatching { audio.availableCommunicationDevices.filter { it.type==AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type==AudioDeviceInfo.TYPE_BLE_HEADSET } }.getOrDefault(emptyList()) else emptyList()
    fun end(reason:String="",decline:Boolean=false) {
        val call=line ?: return
        val missed=ringing && !decline
        val reject=ringing && decline
        val duration=if(since==0L) 0 else (SystemClock.elapsedRealtime()-since)/1000
        val result=when {
            missed -> "Пропущенный"
            reject -> "Отклонённый"
            since==0L -> "Без соединения"
            call.incomingId.isNotEmpty() -> "Входящий"
            else -> "Исходящий"
        }
        line=null
        ringing=false
        since=0
        job?.cancel()
        timeout?.cancel()
        runCatching { engine?.close() }
        engine=null
        ctx.getSystemService(NotificationManager::class.java).cancel(RING)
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
            cache.recordCall(CallRecord(call.chat.id,call.created,result,duration))
            if(reject) runCatching { MattermostApi(call.server).decline(call.chat.id,call.token) }
        }
    }
}
