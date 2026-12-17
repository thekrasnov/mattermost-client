package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.nio.ByteOrder
import kotlin.math.*

private val waveCache=android.util.LruCache<String,FloatArray>(96)
private val decodeSlots=Semaphore(2)

internal suspend fun peaks(file:File,pcm:((java.nio.ShortBuffer,Int,Int)->Unit)?=null):FloatArray {
    val result=FloatArray(36)
    val source=MediaExtractor()
    var codec:MediaCodec?=null
    try {
        source.setDataSource(file.path)
        val track=(0 until source.trackCount).first { source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true }
        source.selectTrack(track)
        val format=source.getTrackFormat(track)
        val duration=format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1)
        val decoder=MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        codec=decoder
        decoder.configure(format,null,null,0)
        decoder.start()
        val info=MediaCodec.BufferInfo()
        var end=false
        var idle=0
        while(currentCoroutineContext().isActive && idle++<250) {
            if(!end) {
                val slot=decoder.dequeueInputBuffer(5000)
                if(slot>=0) {
                    val count=source.readSampleData(requireNotNull(decoder.getInputBuffer(slot)),0)
                    end=count<0
                    decoder.queueInputBuffer(slot,0,max(0,count),if(end) 0L else source.sampleTime,if(end) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                    if(!end) source.advance()
                }
            }
            val index=decoder.dequeueOutputBuffer(info,5000)
            if(index<0) continue
            idle=0
            val samples=decoder.getOutputBuffer(index)?.order(ByteOrder.nativeOrder())?.asShortBuffer()
            if(samples!=null && samples.remaining()>0) {
                if(pcm!=null) {
                    val out=decoder.outputFormat
                    pcm(samples.duplicate(),out.getInteger(MediaFormat.KEY_SAMPLE_RATE),out.getInteger(MediaFormat.KEY_CHANNEL_COUNT))
                }
                val bin=(info.presentationTimeUs*result.size/duration).toInt().coerceIn(result.indices)
                var power=0.0
                val count=samples.remaining()
                while(samples.hasRemaining()) {
                    val amplitude=samples.get().toDouble()
                    power+=amplitude*amplitude
                }
                result[bin]=max(result[bin],sqrt(power/count).toFloat())
            }
            decoder.releaseOutputBuffer(index,false)
            if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0) break
        }
        val highest=result.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        return FloatArray(result.size) { sqrt(result[it]/highest) }
    } finally {codec?.release();source.release()}
}

@Composable
internal fun AudioMessageBubble(fileId:String,serverUrl:String,token:String,time:String,mine:Boolean,read:Boolean,bytes:Long,sizeSp:Int=16,activeId:String="",selectVoice:(String)->Unit={},finished:()->Unit={}) {
    val context=LocalContext.current
    val owner=androidx.lifecycle.compose.LocalLifecycleOwner.current
    val file=remember(fileId,token) {File.createTempFile("voice-", ".m4a",context.cacheDir)}
    val player=remember(file) {MediaPlayer()}
    val key=serverUrl+"|"+fileId
    var wave by remember(file) {mutableStateOf(waveCache.get(key))}
    var ready by remember(file) {mutableStateOf(false)}
    var playing by remember(file) {mutableStateOf(false)}
    var failed by remember(file) {mutableStateOf(false)}
    var wanted by remember(file) {mutableStateOf(false)}
    var attempt by remember(file) {mutableIntStateOf(0)}
    var progress by remember(file) {mutableFloatStateOf(0f)}
    var duration by remember(file) {mutableIntStateOf(0)}
    var started by remember(file) {mutableStateOf(false)}
    var speed by remember(file){mutableFloatStateOf(1f)}
    val currentSpeed by rememberUpdatedState(speed)
    val endAction by rememberUpdatedState(finished)
    val chooseVoice by rememberUpdatedState(selectVoice)
    val currentId by rememberUpdatedState(activeId)
    EarPlayback(player,playing)
    LaunchedEffect(activeId,file) {
        if(activeId==fileId) {
            if(!playing && owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){
                wanted=true
                if(ready) { player.start();runCatching {player.playbackParams=player.playbackParams.setSpeed(currentSpeed)};playing=true }
                else if(!started || failed){failed=false;attempt++}
            }
        } else {
            if(playing) player.pause()
            playing=false
            wanted=false
        }
    }
    fun playVoice() {
        player.start()
        if(runCatching { player.playbackParams=player.playbackParams.setSpeed(currentSpeed) }.isFailure) speed=1f
        playing=true
    }
    DisposableEffect(file) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _,event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                if(playing) player.pause()
                wanted=false;playing=false
                if(currentId==fileId) chooseVoice("")
            }
        }
        owner.lifecycle.addObserver(observer)
        player.setOnCompletionListener {playing=false;wanted=false;progress=0f;it.seekTo(0);if(currentId==fileId)endAction()}
        player.setOnErrorListener { _,_,_ -> failed=true;playing=false;ready=false;wanted=false;true }
        player.setOnPreparedListener {
            duration=it.duration.coerceAtLeast(1)
            ready=true
            if(wanted && owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                playVoice()
            }
        }
        onDispose {
            if(currentId==fileId) chooseVoice("")
            owner.lifecycle.removeObserver(observer)
            player.release()
            file.delete()
        }
    }
    LaunchedEffect(file,attempt) {
        if(attempt==0 && (bytes !in 1L..2097152L || wave!=null)) return@LaunchedEffect
        if(attempt==0) delay(300)
        started=true
        try {
            decodeSlots.withPermit {
                withContext(Dispatchers.IO) {
                    val audio=MattermostApi(serverUrl).downloadFile(fileId,token)
                    ensureActive()
                    file.writeBytes(audio)
                }
                player.reset()
                player.setDataSource(file.path)
                player.prepareAsync()
                if(wave==null) wave=withContext(Dispatchers.IO) {
                    runCatching {peaks(file)}.getOrNull()?.also {waveCache.put(key,it)}
                }
            }
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {failed=true;wanted=false}
    }
    LaunchedEffect(playing) {
        while(playing) {
            progress=(player.currentPosition.toFloat()/duration.coerceAtLeast(1)).coerceIn(0f,1f)
            delay(65)
        }
    }
    var expanded by remember(file) { mutableStateOf(false) }
    Column(Modifier.width(256.dp)) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        IconButton(onClick={
            if(failed && activeId==fileId){failed=false;wanted=true;attempt++}
            else selectVoice(if(activeId==fileId) "" else fileId)
        },modifier=Modifier.size(48.dp)) {
            if(wanted && !ready) CircularProgressIndicator(Modifier.size(20.dp))
            else GlassIcon(if(failed) Icons.TwoTone.Refresh else if(playing) Icons.TwoTone.Pause else Icons.TwoTone.PlayArrow,
                if(failed) "Повторить" else if(playing) "Пауза" else "Воспроизвести",tint=MaterialTheme.colorScheme.primary)
        }
        val color=MaterialTheme.colorScheme.primary
        Canvas(Modifier.weight(1f).height(36.dp).pointerInput(ready,file) {
            detectTapGestures { point ->
                if(ready) {
                    progress=(point.x/size.width).coerceIn(0f,1f)
                    player.seekTo((duration*progress).toInt())
                }
            }
        }) {
            repeat(36) { i ->
                val x=(i+.5f)*size.width/36
                val h=1.dp.toPx()+(wave?.get(i) ?: 0f)*size.height*.36f
                drawLine(if(i<progress*36) color else color.copy(alpha=.38f),Offset(x,center.y-h),Offset(x,center.y+h),2.dp.toPx(),StrokeCap.Round)
            }
        }
        IconButton(onClick={
            expanded = !expanded
            if (expanded && !ready && (!started || failed)) {
                wanted=false
                failed=false
                attempt++
            }
        }, modifier=Modifier.size(48.dp)) {
            Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(13.dp),
                color=color.copy(alpha=.14f),contentColor=color) {
                Box(Modifier.size(44.dp,38.dp),contentAlignment=Alignment.Center) {
                    if(expanded) GlassIcon(Icons.TwoTone.KeyboardArrowUp,"Свернуть текст",Modifier.size(28.dp))
                    else Text("→А",fontSize=17.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        val seconds=(duration*(if(progress>0f) progress else 1f)/1000).toInt()
        Text(if(failed) "Ошибка" else if(duration==0) "Аудио" else "%d:%02d".format(seconds/60,seconds%60),fontSize=12.sp)
        TextButton(onClick={
            val next=when(speed){1f->1.5f;1.5f->2f;else->1f}
            if(!playing || runCatching {player.playbackParams=player.playbackParams.setSpeed(next)}.isSuccess) speed=next
        },contentPadding=PaddingValues(horizontal=6.dp,vertical=0.dp)){
            Text(when(speed){1f->"1×";1.5f->"1,5×";else->"2×"},fontSize=12.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(time,fontSize=10.sp)
        if(mine) ReceiptIcon(read,LocalContentColor.current)
    }
    VoiceTranscript(file,ready,failed,expanded,duration,sizeSp) {
        failed=false
        wanted=false
        attempt++
    }
    }
}

@Composable
internal fun ReceiptIcon(read:Boolean, tint:androidx.compose.ui.graphics.Color) {
    GlassIcon(if(read) Icons.TwoTone.DoneAll else Icons.TwoTone.Done,
        if(read) "Прочитано" else "Отправлено",Modifier.size(18.dp),tint=tint)
}
