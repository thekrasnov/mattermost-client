package ru.example.teamchat

import android.Manifest
import android.app.KeyguardManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import org.json.JSONObject
import org.webrtc.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private suspend fun Line.video(action: String, id: String, sdp: String = "") = withContext(Dispatchers.IO) {
    val http = URL(server.trimEnd('/') + "/bolivar/video/v1").openConnection() as HttpsURLConnection
    try {
        http.instanceFollowRedirects = false
        http.connectTimeout = 4000
        http.readTimeout = 6500
        http.requestMethod = "POST"
        http.doOutput = true
        http.setRequestProperty("Content-Type", "application/json")
        http.setRequestProperty("Authorization", "Bearer $token")
        val data = JSONObject().put("action", action).put("channel", chat.id)
            .put("device", key).put("id", id).put("sdp", sdp)
        http.outputStream.use { it.write(data.toString().toByteArray()) }
        check(http.responseCode == 200)
        JSONObject(http.inputStream.bufferedReader().use { it.readText() })
    } finally { http.disconnect() }
}

private fun Line.leaveVideo(id: String) {
    if (id.isNotBlank()) CoroutineScope(Dispatchers.IO).launch { runCatching { video("end", id) } }
}

@Composable
internal fun VideoPanel(call: Line, compact: Boolean, avatar: @Composable () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var visible by remember { mutableStateOf(false) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            visible = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
                !context.getSystemService(KeyguardManager::class.java).isKeyguardLocked
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    if (visible && VoiceCalls.since > 0 && !call.chat.peerId.isNullOrBlank()) {
        key(call.key) { CameraPanel(call, compact, avatar) }
    } else avatar()
}

@Composable
private fun CameraPanel(call: Line, compact: Boolean, avatar: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var id by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var link by remember { mutableStateOf<VideoLink?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    fun finish(message: String) {
        call.leaveVideo(id)
        id = ""
        consent = ""
        pending = ""
        link = null
        note = message
        generation++
    }
    DisposableEffect(call.key) { onDispose { if (consent.isNotEmpty()) call.leaveVideo(id) } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok && pending.isNotEmpty() && pending == id.ifEmpty { "new" }) {
            consent = pending
            note = ""
            generation++
        } else if (!ok) finish("Нет доступа к камере")
        pending = ""
    }
    fun request() {
        pending = id.ifEmpty { "new" }
        if (ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            consent = pending
            pending = ""
            note = ""
            generation++
        } else permission.launch(Manifest.permission.CAMERA)
    }
    LaunchedEffect(generation) {
        val epoch = generation
        var action = when (consent) {
            "" -> "poll"
            "new" -> "invite"
            else -> "accept"
        }
        var body = ""
        var described = false
        var negotiated = false
        var deadline = 0L
        while (isActive && epoch == generation) {
            try {
                val response = call.video(action, id, body)
                if (epoch != generation || VoiceCalls.line !== call) break
                val state = response.getString("state")
                val next = response.optString("id")
                val owner = response.optBoolean("owner")
                val sdp = response.optString("sdp")
                action = "poll"
                body = ""
                if (state == "idle" || state == "busy" || (id.isNotEmpty() && id != next)) {
                    if (consent.isNotEmpty() || id.isNotEmpty()) {
                        finish(if (state == "busy") "Видео уже запрошено" else "Видео завершено")
                        break
                    }
                    delay(3000)
                    continue
                }
                if (consent.isEmpty()) {
                    if (!owner && state == "invited") {
                        id = next
                        note = "Включить видео с собеседником?"
                    }
                    delay(2000)
                    continue
                }
                check(owner == (consent == "new") && next.isNotBlank())
                id = next
                if (state == "invited") {
                    note = "Ждём согласия собеседника…"
                    delay(1200)
                    continue
                }
                if (!described && (owner || sdp.isNotEmpty())) {
                    note = "Подключаем видео…"
                    val rtc = VideoLink(ctx.applicationContext) {
                        if (generation == epoch) finish("Камера или видеосвязь недоступна")
                    }
                    link = rtc
                    try {
                        rtc.open()
                        if (!owner) rtc.receive(SessionDescription.Type.OFFER, sdp)
                        body = rtc.describe(owner)
                    } catch (e: Exception) {
                        rtc.close()
                        throw e
                    }
                    described = true
                    action = if (owner) "offer" else "answer"
                    continue
                }
                if (state == "live" && !negotiated) {
                    if (owner) checkNotNull(link).receive(SessionDescription.Type.ANSWER, sdp)
                    negotiated = true
                }
                if (negotiated) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (link?.connected == true) {
                        note = ""
                        deadline = 0
                    } else {
                        if (deadline == 0L) deadline = now + 18000
                        if (now >= deadline) {
                            finish("Нет видеосвязи. Проверьте сеть")
                            break
                        }
                        note = "Подключаем видео…"
                    }
                }
                delay(if (negotiated) 3000 else 950)
            } catch (e: Exception) {
                if (!isActive || generation != epoch) break
                if (consent.isNotEmpty() || id.isNotEmpty()) {
                    finish("Видео недоступно. Разговор продолжается")
                    break
                }
                delay(15000)
            }
        }
    }
    val rtc = link
    if (rtc == null) avatar() else key(rtc) {
        DisposableEffect(rtc) { onDispose { rtc.close() } }
        Box(Modifier.fillMaxWidth().height(if (compact) 170.dp else 270.dp)) {
            rtc.remote?.let { CameraView(rtc, it, false, Modifier.fillMaxSize()) }
            rtc.local?.let { CameraView(rtc, it, true, Modifier.align(Alignment.TopEnd).size(90.dp,120.dp)) }
        }
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal=12.dp, vertical=4.dp)) {
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (consent.isEmpty()) {
                    FilledTonalButton(onClick = { request() }, enabled = pending.isEmpty()) {
                        Icon(Icons.TwoTone.Videocam, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (id.isEmpty()) "Видео" else "Принять")
                    }
                    if (id.isNotEmpty()) TextButton(onClick = { finish("") }) { Text("Отклонить") }
                } else {
                    if (rtc != null) IconButton(onClick = { rtc.switch() }) {
                        Icon(Icons.TwoTone.Cameraswitch, "Сменить камеру")
                    }
                    TextButton(onClick = { finish("") }) {
                        Icon(Icons.TwoTone.VideocamOff, null)
                        Text(if (rtc == null) "Отменить" else "Выключить видео")
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraView(link: VideoLink, track: VideoTrack, preview: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val view = remember(track) {
        SurfaceViewRenderer(context).apply {
            init(link.egl.eglBaseContext, null)
            setZOrderMediaOverlay(preview)
            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
            setEnableHardwareScaler(true)
            keepScreenOn = true
        }
    }
    DisposableEffect(view) {
        track.addSink(view)
        onDispose {
            runCatching { track.removeSink(view) }
            view.release()
        }
    }
    AndroidView(factory = { view }, modifier = modifier, update = { it.setMirror(preview && link.mirrored) })
}
