package ru.example.teamchat

import android.content.Context
import android.os.Handler
import android.os.Looper
import okhttp3.*
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import org.webrtc.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.DeflaterOutputStream

private const val PREFIX="custom_com.mattermost.calls_"

// Calls expects a MessagePack binary field containing zlib-compressed SDP.
internal fun sdpPacket(sequence:Int,json:String):ByteArray {
    val compressed=ByteArrayOutputStream()
    DeflaterOutputStream(compressed).use { it.write(json.toByteArray()) }
    val bytes=compressed.toByteArray()
    require(bytes.size<=65535)
    val result=ByteArrayOutputStream()
    DataOutputStream(result).use { out ->
        fun string(s:String) {
            val data=s.toByteArray()
            if(data.size<32) out.writeByte(160+data.size)
            else { out.writeByte(217); out.writeByte(data.size) }
            out.write(data)
        }
        out.writeByte(131)
        string("action"); string(PREFIX+"sdp")
        string("seq"); out.writeByte(206); out.writeInt(sequence)
        string("data"); out.writeByte(129); string("data")
        out.writeByte(197); out.writeShort(bytes.size); out.write(bytes)
    }
    return result.toByteArray()
}

private val callsClient by lazy { OkHttpClient.Builder().pingInterval(12,TimeUnit.SECONDS).followRedirects(false).build() }
private var factory:PeerConnectionFactory?=null
internal fun rtc(ctx:Context):PeerConnectionFactory {
    factory?.let { return it }
    PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(ctx.applicationContext).createInitializationOptions())
    return PeerConnectionFactory.builder()
        .setVideoEncoderFactory(SoftwareVideoEncoderFactory())
        .setVideoDecoderFactory(SoftwareVideoDecoderFactory())
        .createPeerConnectionFactory().also { factory=it }
}

internal class CallTransport(
    private val ctx:Context,private val channel:String,private val me:String,
    private val connected:()->Unit,private val answered:()->Unit,private val stop:(String)->Unit
) {
    private val handler=Handler(Looper.getMainLooper())
    private var closed=false
    private var socket:WebSocket?=null
    private var seq=2
    private var connection=""
    private var peer:PeerConnection?=null
    private var audio:AudioTrack?=null
    private var source:AudioSource?=null
    private var dataChannel:DataChannel?=null
    private val pending=mutableListOf<IceCandidate>()
    private var remote=false
    private var muted=false
    private var joined=false
    private var iceEpoch=0
    private fun dispatch(block:()->Unit) {
        handler.post { if(!closed) runCatching(block).onFailure { stop(when(it) {
            is UnsatisfiedLinkError -> "Телефон не смог загрузить модуль аудиосвязи (RTC01)"
            is SecurityException -> "Проверьте разрешение на использование микрофона (RTC02)"
            is org.json.JSONException -> "Не удалось прочитать ответ сервера звонков (RTC03)"
            else -> if(peer==null) "Не удалось создать аудиосоединение (RTC04)" else "Ошибка настройки аудиосоединения (RTC05)"
        }) } }
    }
    fun start(server:String,token:String,servers:List<PeerConnection.IceServer>) {
        require(server.startsWith("https://"))
        val request=Request.Builder().url(server.trimEnd('/')+"/api/v4/websocket").build()
        socket=callsClient.newWebSocket(request,object:WebSocketListener() {
            override fun onOpen(ws:WebSocket,response:Response) {
                ws.send(JSONObject().put("seq",1).put("action","authentication_challenge").put("data",JSONObject().put("token",token)).toString())
            }
            override fun onFailure(ws:WebSocket,t:Throwable,response:Response?)=dispatch { stop(when(t){is java.net.UnknownHostException -> "Сервер недоступен (WS01)"; is javax.net.ssl.SSLException -> "Ошибка защищённого соединения (WS02)";else -> "Соединение со звонком прервано (WS03)"}) }
            override fun onClosing(ws:WebSocket,code:Int,reason:String)=dispatch { stop("Сервер закрыл соединение") }
            override fun onMessage(ws:WebSocket,text:String)=dispatch {
                val p=JSONObject(text)
                if(p.optString("status")=="FAIL") { stop("Сервер отклонил запрос звонка"); return@dispatch }
                val event=p.optString("event")
                val d=p.optJSONObject("data") ?: return@dispatch
                if(event=="hello" && connection.isEmpty()) {
                    connection=d.getString("connection_id")
                    send("join",JSONObject().put("channelID",channel).put("dcSignaling",false).put("av1Support",false))
                }
                if(!event.startsWith(PREFIX)) return@dispatch
                if(d.optString("channelID")==channel || p.optJSONObject("broadcast")?.optString("channel_id")==channel) {
                    when(event.removePrefix(PREFIX)) {
                        "user_joined" -> if(d.optString("user_id")!=me) answered()
                        "user_left" -> if(d.optString("user_id")!=me || d.optString("session_id")==connection) stop("")
                        "call_end","call_declined" -> stop("")
                    }
                }
                if(connection.isBlank() || d.optString("connID")!=connection) return@dispatch
                when(event.removePrefix(PREFIX)) {
                    "join" -> if(!joined) { joined=true; negotiate(servers) }
                    "error" -> stop(callRejection(d.optString("data")))
                    "signal" -> receive(JSONObject(d.getString("data")))
                }
            }
        })
    }
    private fun send(type:String,data:JSONObject=JSONObject()) {
        socket?.send(JSONObject().put("seq",seq++).put("action",PREFIX+type).put("data",data).toString())
    }
    private fun negotiate(servers:List<PeerConnection.IceServer>) {
        val f=rtc(ctx)
        val config=PeerConnection.RTCConfiguration(servers).apply { sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN }
        val pc=requireNotNull(f.createPeerConnection(config,object:PeerConnection.Observer {
            override fun onIceCandidate(c:IceCandidate)=dispatch {
                val value=JSONObject().put("candidate",c.sdp).put("sdpMid",c.sdpMid).put("sdpMLineIndex",c.sdpMLineIndex)
                send("ice",JSONObject().put("data",value.toString()))
            }
            override fun onIceConnectionChange(state:PeerConnection.IceConnectionState)=dispatch {
                when(state) {
                    PeerConnection.IceConnectionState.CONNECTED,PeerConnection.IceConnectionState.COMPLETED -> {
                        iceEpoch++; connected(); mute(muted)
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        val epoch=++iceEpoch
                        handler.postDelayed({ if(!closed && epoch==iceEpoch) stop("Связь потеряна") },10000)
                    }
                    PeerConnection.IceConnectionState.FAILED -> stop("Не удалось установить аудиосвязь")
                    else -> Unit
                }
            }
            override fun onAddTrack(r:RtpReceiver,streams:Array<out MediaStream>)=dispatch {
                if(r.track() is AudioTrack) { r.track()?.setEnabled(true); answered() }
            }
            override fun onSignalingChange(s:PeerConnection.SignalingState) {}
            override fun onIceConnectionReceivingChange(v:Boolean) {}
            override fun onIceGatheringChange(s:PeerConnection.IceGatheringState) {}
            override fun onIceCandidatesRemoved(c:Array<out IceCandidate>) {}
            override fun onAddStream(s:MediaStream) {}
            override fun onRemoveStream(s:MediaStream) {}
            override fun onDataChannel(d:DataChannel) {}
            override fun onRenegotiationNeeded() {}
        }))
        peer=pc
        dataChannel=pc.createDataChannel("calls-dc",DataChannel.Init())
        val input=f.createAudioSource(MediaConstraints())
        source=input
        val track=f.createAudioTrack("voice",input)
        audio=track
        track.setEnabled(!muted)
        pc.addTrack(track,listOf("microphone"))
        pc.createOffer(observer(),MediaConstraints())
    }
    private fun observer(done:()->Unit={}):SdpObserver=object:SdpObserver {
        override fun onCreateSuccess(s:SessionDescription)=dispatch {
            peer?.setLocalDescription(observer {
                val msg=JSONObject().put("type",s.type.canonicalForm()).put("sdp",s.description)
                check(socket?.send(sdpPacket(seq++,msg.toString()).toByteString())==true)
            },s)
        }
        override fun onSetSuccess()=dispatch(done)
        override fun onCreateFailure(reason:String)=dispatch { stop("Не удалось согласовать аудиосвязь") }
        override fun onSetFailure(reason:String)=dispatch { stop("Несовместимые параметры аудиосвязи") }
    }
    private fun receive(msg:JSONObject) {
        val pc=peer ?: return
        when(val type=msg.optString("type")) {
            "candidate" -> {
                val c=msg.optJSONObject("candidate") ?: return
                val item=IceCandidate(c.optString("sdpMid","0"),c.optInt("sdpMLineIndex",0),c.getString("candidate"))
                if(remote) pc.addIceCandidate(item) else pending.add(item)
            }
            "offer","answer" -> {
                val s=SessionDescription(SessionDescription.Type.fromCanonicalForm(type),msg.getString("sdp"))
                pc.setRemoteDescription(observer {
                    remote=true
                    pending.forEach { pc.addIceCandidate(it) }
                    pending.clear()
                    if(type=="offer") pc.createAnswer(observer(),MediaConstraints())
                },s)
            }
        }
    }
    fun mute(value:Boolean) {
        muted=value
        audio?.setEnabled(!value)
        if(joined) send(if(value) "mute" else "unmute")
    }
    fun close() {
        closed=true
        handler.removeCallbacksAndMessages(null)
        if(connection.isNotBlank()) send("leave")
        socket?.close(1000,null)
        dataChannel?.dispose()
        peer?.dispose()
        audio?.dispose()
        source?.dispose()
    }
}

internal fun callRejection(detail:String):String {
    val reason=detail.lowercase()
    return when {
        "insufficient permissions" in reason || "forbidden" in reason || "not authorized" in reason ->
            "У этой учётной записи нет прав на звонок. Проверьте настройки доступа Mattermost Calls (C02)."
        "calls are disabled" in reason -> "Звонки отключены в этой беседе (C03)."
        "already connected" in reason -> "Сеанс уже подключён. Завершите предыдущий звонок и повторите (C04)."
        "because of limits" in reason || "limit reached" in reason -> "Достигнут лимит звонков или участников (C05)."
        "call has ended" in reason || "no call ongoing" in reason -> "Вызов уже завершён (C06)."
        "only allow calls in dms" in reason -> "Сервер разрешает звонки только в личных чатах (C07)."
        "archived channel" in reason -> "В архивном канале звонки недоступны (C08)."
        "rtcd host" in reason -> "Сервер аудиосвязи недоступен (C09)."
        "failed to create call" in reason -> "Сервер не смог создать сеанс звонка (C10)."
        else -> "Mattermost Calls отклонил подключение. Проверьте журнал сервера (C11)."
    }
}
