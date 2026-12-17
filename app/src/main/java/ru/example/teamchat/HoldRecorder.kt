package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File

// Keep the same pointer handler through the transition from holding to locked.
@Composable
internal fun Modifier.holdRecorder(
    tap: () -> Unit, begin: () -> Boolean, lock: () -> Unit,
    release: () -> Unit, cancel: () -> Unit
): Modifier {
    val onTap by rememberUpdatedState(tap)
    val onBegin by rememberUpdatedState(begin)
    val onLock by rememberUpdatedState(lock)
    val onRelease by rememberUpdatedState(release)
    val onCancel by rememberUpdatedState(cancel)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            var holding = false
            var locked = false
            try {
                val quick = withTimeoutOrNull(220L) {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id==down.id }
                            ?: return@withTimeoutOrNull false
                        if (change.isConsumed) return@withTimeoutOrNull false
                        change.consume()
                        if (!change.pressed) break
                    }
                    true
                }
                if (quick != null) {
                    if (quick) onTap()
                    return@awaitEachGesture
                }
                holding = onBegin()
                if (!holding) return@awaitEachGesture
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id==down.id } ?: break
                    if (change.isConsumed) break
                    change.consume()
                    if (down.position.y-change.position.y >= 64.dp.toPx()) {
                        locked=true
                        onLock()
                        break
                    }
                    if (!change.pressed) {
                        holding=false
                        onRelease()
                        break
                    }
                }
            } finally {
                if (holding && !locked) onCancel()
            }
        }
    }
}

internal class RoundCapture(context: Context, private val owner: LifecycleOwner) {
    private val app=context.applicationContext
    val view=PreviewView(context).apply {
        implementationMode=PreviewView.ImplementationMode.COMPATIBLE
        scaleType=PreviewView.ScaleType.FILL_CENTER
    }
    private val main=ContextCompat.getMainExecutor(context)
    private var provider:ProcessCameraProvider?=null
    private var recording: Recording?=null
    private var active=false
    private var discard=false
    private var stopped=false

    private var switchLens:(()->Unit)?=null
    fun flip() { if(active && !stopped && recording!=null) switchLens?.invoke() }

    @androidx.annotation.OptIn(ExperimentalPersistentRecording::class)
    @android.annotation.SuppressLint("MissingPermission")
    fun start(done:(File?)->Unit) {
        active=true
        val future=ProcessCameraProvider.getInstance(app)
        future.addListener({
            if(active) {
                var target:File?=null
                runCatching {
                    val cameras=future.get()
                    provider=cameras
                    val preview=Preview.Builder().build()
                    preview.setSurfaceProvider(view.surfaceProvider)
                    val quality=QualitySelector.from(Quality.SD,FallbackStrategy.higherQualityOrLowerThan(Quality.SD))
                    val video=VideoCapture.withOutput(Recorder.Builder().setQualitySelector(quality).build())
                    val front=CameraSelector.DEFAULT_FRONT_CAMERA
                    val back=CameraSelector.DEFAULT_BACK_CAMERA
                    var lens=if(cameras.hasCamera(front)) front else back
                    cameras.bindToLifecycle(owner,lens,preview,video)
                    switchLens={
                        val next=if(lens==front) back else front
                        runCatching {
                            require(cameras.hasCamera(next))
                            cameras.unbind(preview,video)
                            try {
                                cameras.bindToLifecycle(owner,next,preview,video)
                                lens=next
                            } catch(error:Exception) {
                                cameras.bindToLifecycle(owner,lens,preview,video)
                                throw error
                            }
                        }.onFailure {android.widget.Toast.makeText(app,"Переключение камеры недоступно",android.widget.Toast.LENGTH_SHORT).show()}
                        Unit
                    }
                    val dir=File(app.cacheDir,"shared-attachments").apply { mkdirs() }
                    val file=File.createTempFile("bolivar-round-",".mp4",dir)
                    target=file
                    val options=FileOutputOptions.Builder(file)
                        .setDurationLimitMillis(60000L).setFileSizeLimit(16000000L).build()
                    recording=video.output.prepareRecording(app,options).asPersistentRecording().withAudioEnabled().start(main) { event ->
                        if(event is VideoRecordEvent.Finalize) {
                            recording=null
                            active=false
                            cameras.unbind(preview,video)
                            val valid=event.error in listOf(VideoRecordEvent.Finalize.ERROR_NONE,
                                VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED,
                                VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED) &&
                                event.recordingStats.recordedDurationNanos>=350000000L && file.length() in 1L..16777216L
                            if(discard || !valid) file.delete()
                            if(!discard) done(file.takeIf { valid })
                        }
                    }
                }.onFailure {
                    target?.delete()
                    provider?.unbindAll()
                    active=false
                    if(!discard) done(null)
                }
            }
        },main)
    }

    fun stop(send:Boolean):Boolean {
        if(!send) discard=true
        if(stopped) return false
        stopped=true
        val current=recording
        if(current==null) {
            active=false
            return false
        }
        current.stop()
        return true
    }
}

@Composable
internal fun CaptureOverlay(camera:RoundCapture?,locked:Boolean) {
    Box(Modifier.fillMaxSize()) {
        if(camera!=null) {
            Box(Modifier.align(Alignment.Center).size(252.dp).clip(CircleShape)
                .background(Color.Black).border(3.dp,MaterialTheme.colorScheme.primary,CircleShape)) {
                AndroidView(factory={camera.view},modifier=Modifier.fillMaxSize())
                IconButton(onClick={ camera.flip() },modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=12.dp)
                    .background(Color.Black.copy(alpha=.46f),CircleShape)) {
                    GlassIcon(Icons.TwoTone.Cameraswitch,"Сменить камеру",tint=Color.White)
                }
            }
        }
        Surface(modifier=Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end=13.dp,bottom=82.dp),
            color=MaterialTheme.colorScheme.surface,shape=CircleShape,shadowElevation=3.dp) {
            Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                GlassIcon(Icons.TwoTone.Lock,if(locked) "Запись закреплена" else "Сдвиньте вверх",tint=MaterialTheme.colorScheme.primary)
                if(!locked) Text("↑")
            }
        }
    }
}
