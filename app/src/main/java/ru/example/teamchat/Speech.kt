package ru.example.teamchat

import android.content.Context
import android.content.Intent
import android.os.*
import android.speech.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.io.File

@android.annotation.TargetApi(33)
private suspend fun transcribe(ctx:Context,file:File):String = coroutineScope {
    val pcm=withContext(Dispatchers.IO){
        val bytes=java.io.ByteArrayOutputStream()
        var consumed=0L
        var position=0L
        peaks(file){ samples,rate,channels ->
            require(rate>0 && channels>0)
            while(samples.remaining()>=channels) {
                val value=samples.get().toInt()
                repeat(channels-1){ samples.get() }
                while(consumed*16000 >= position*rate){
                    check(position<16000L*92)
                    bytes.write(value and 255);bytes.write(value shr 8 and 255)
                    position++
                }
                consumed++
            }
        }
        check(bytes.size()>0)
        bytes.toByteArray()
    }
    val recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
    val result=CompletableDeferred<String>()
    val pipe=ParcelFileDescriptor.createPipe()
    val segments=mutableListOf<String>()
    fun words(data:Bundle?)=data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
    try {
        recognizer.setRecognitionListener(object:RecognitionListener {
            override fun onReadyForSpeech(params:Bundle?){}
            override fun onBeginningOfSpeech(){}
            override fun onRmsChanged(rmsdB:Float){}
            override fun onBufferReceived(buffer:ByteArray?){}
            override fun onEndOfSpeech(){}
            override fun onEvent(eventType:Int,params:Bundle?){}
            override fun onPartialResults(partialResults:Bundle?){}
            override fun onError(error:Int){result.complete("")}
            override fun onResults(results:Bundle?){result.complete(words(results).ifBlank {segments.joinToString(" ")})}
            override fun onSegmentResults(segmentResults:Bundle){segments.add(words(segmentResults))}
            override fun onEndOfSegmentedSession(){result.complete(segments.joinToString(" "))}
        })
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ru-RU")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE,pipe[0])
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT,1)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE,16000)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,android.media.AudioFormat.ENCODING_PCM_16BIT)
            putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION,RecognizerIntent.EXTRA_AUDIO_SOURCE)
        }
        recognizer.startListening(intent)
        launch(Dispatchers.IO) {
            runCatching { ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use {it.write(pcm)} }
        }
        withTimeoutOrNull(90000L){result.await()}.orEmpty()
    } finally {
        recognizer.destroy()
        pipe.forEach {runCatching {it.close()}}
    }
}

@Composable
internal fun VoiceTranscript(file:File,ready:Boolean,failed:Boolean,expanded:Boolean,
                             duration:Int,sizeSp:Int,reload:()->Unit) {
    val ctx=androidx.compose.ui.platform.LocalContext.current
    var text by remember(file){mutableStateOf("")}
    var error by remember(file){mutableStateOf("")}
    var retry by remember(file){mutableIntStateOf(0)}
    LaunchedEffect(file,expanded,ready,retry) {
        if(!expanded || !ready || text.isNotEmpty()) return@LaunchedEffect
        error=""
        try {
            when {
                Build.VERSION.SDK_INT<33 -> error="Нужен Android 13 или новее."
                !SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) -> error="На устройстве нет локального распознавания речи."
                duration !in 1..90000 -> error="Поддерживаются записи до 90 секунд."
                else -> {
                    text=transcribe(ctx,file).trim()
                    if(text.isEmpty()) error="Не удалось распознать речь. Проверьте русскую офлайн-модель."
                }
            }
        } catch(e:CancellationException){ throw e }
        catch(_:Exception){error="Не удалось распознать запись."}
    }
    androidx.compose.animation.AnimatedVisibility(visible=expanded) {
        Column(Modifier.fillMaxWidth().padding(bottom=6.dp)) {
            HorizontalDivider(Modifier.padding(bottom=8.dp),color=LocalContentColor.current.copy(alpha=.18f))
            when {
                text.isNotEmpty() -> SelectionContainer { Text(text,fontSize=sizeSp.sp,lineHeight=(sizeSp+5).sp) }
                failed -> TextButton(onClick=reload) { Text("Загрузить ещё раз") }
                error.isNotEmpty() -> {
                    Text(error,fontSize=14.sp)
                    if(error.startsWith("Не удалось")) TextButton(onClick={retry++}){Text("Повторить")}
                }
                else -> Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)
                    Text(if(ready) "Распознаю…" else "Загружаю…",Modifier.padding(start=8.dp))
                }
            }
        }
    }
}
