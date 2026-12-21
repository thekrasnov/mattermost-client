package ru.example.teamchat

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.webrtc.*

internal class VideoLink(private val context: Context, private val failed: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var closed = false
    private var pc: PeerConnection? = null
    private var camera: CameraVideoCapturer? = null
    private var source: VideoSource? = null
    private var helper: SurfaceTextureHelper? = null
    private val gathered = CompletableDeferred<Unit>()
    var local by mutableStateOf<VideoTrack?>(null)
        private set
    var remote by mutableStateOf<VideoTrack?>(null)
        private set
    var connected by mutableStateOf(false)
        private set
    var mirrored by mutableStateOf(true)
        private set
    val egl = EglBase.create()

    private fun ui(block: () -> Unit) {
        main.post { if (!closed) block() }
    }

    private val events = object : PeerConnection.Observer {
        override fun onIceGatheringChange(s: PeerConnection.IceGatheringState) {
            if (s == PeerConnection.IceGatheringState.COMPLETE) gathered.complete(Unit)
        }
        override fun onIceConnectionChange(s: PeerConnection.IceConnectionState) = ui {
            connected = s == PeerConnection.IceConnectionState.CONNECTED ||
                s == PeerConnection.IceConnectionState.COMPLETED
            if (s == PeerConnection.IceConnectionState.FAILED) failed()
        }
        override fun onAddTrack(r: RtpReceiver, streams: Array<out MediaStream>) {
            val track = r.track() as? VideoTrack ?: return
            ui { remote = track }
        }
        override fun onSignalingChange(s: PeerConnection.SignalingState) {}
        override fun onIceConnectionReceivingChange(v: Boolean) {}
        override fun onIceCandidate(c: IceCandidate) {}
        override fun onIceCandidatesRemoved(c: Array<out IceCandidate>) {}
        override fun onAddStream(s: MediaStream) {}
        override fun onRemoveStream(s: MediaStream) {}
        override fun onDataChannel(d: DataChannel) {}
        override fun onRenegotiationNeeded() {}
    }

    fun open() {
        val factory = rtc(context)
        val cfg = PeerConnection.RTCConfiguration(VoiceCalls.videoServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }
        val peer = checkNotNull(factory.createPeerConnection(cfg, events))
        pc = peer
        val cameras: CameraEnumerator = if (Camera2Enumerator.isSupported(context))
            Camera2Enumerator(context) else Camera1Enumerator(true)
        val name = cameras.deviceNames.firstOrNull { cameras.isFrontFacing(it) }
            ?: cameras.deviceNames.first()
        mirrored = cameras.isFrontFacing(name)
        val capture = checkNotNull(cameras.createCapturer(name, object : CameraVideoCapturer.CameraEventsHandler {
            override fun onCameraError(errorDescription: String) = ui(failed)
            override fun onCameraDisconnected() = ui(failed)
            override fun onCameraFreezed(errorDescription: String) = ui(failed)
            override fun onCameraOpening(cameraName: String) {}
            override fun onFirstFrameAvailable() {}
            override fun onCameraClosed() {}
        }))
        camera = capture
        val texture = checkNotNull(SurfaceTextureHelper.create("BolivarCamera", egl.eglBaseContext))
        helper = texture
        val input = factory.createVideoSource(false)
        source = input
        capture.initialize(texture, context.applicationContext, input.capturerObserver)
        val track = factory.createVideoTrack("camera", input)
        local = track
        checkNotNull(peer.addTrack(track, listOf("video")))
        capture.startCapture(640, 480, 24)
    }

    fun switch() {
        camera?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(front: Boolean) = ui { mirrored = front }
            override fun onCameraSwitchError(reason: String) = ui(failed)
        })
    }

    private suspend fun signal(op: (SdpObserver) -> Unit): SessionDescription? {
        check(!closed)
        val done = CompletableDeferred<SessionDescription?>()
        op(object : SdpObserver {
            override fun onCreateSuccess(s: SessionDescription) { done.complete(s) }
            override fun onSetSuccess() { done.complete(null) }
            override fun onCreateFailure(reason: String) { done.completeExceptionally(IllegalStateException()) }
            override fun onSetFailure(reason: String) = onCreateFailure(reason)
        })
        return withTimeout(4500) { done.await() }
    }

    suspend fun receive(type: SessionDescription.Type, sdp: String) {
        signal { pc!!.setRemoteDescription(it, SessionDescription(type, sdp)) }
    }

    suspend fun describe(owner: Boolean): String {
        val peer = checkNotNull(pc)
        val created = checkNotNull(signal {
            if (owner) peer.createOffer(it, MediaConstraints())
            else peer.createAnswer(it, MediaConstraints())
        })
        signal { peer.setLocalDescription(it, created) }
        withTimeoutOrNull(5500) { gathered.await() }
        check(!closed)
        return peer.localDescription.description.also { check("a=candidate:" in it) }
    }

    fun close() {
        if (closed) return
        closed = true
        runCatching { camera?.stopCapture() }
        runCatching { camera?.dispose() }
        runCatching { pc?.dispose() }
        runCatching { local?.dispose() }
        runCatching { source?.dispose() }
        runCatching { helper?.dispose() }
        egl.release()
    }
}
