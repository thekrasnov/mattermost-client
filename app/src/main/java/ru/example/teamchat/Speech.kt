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

@Composable internal fun VoiceTools(player:android.media.MediaPlayer,file:File,ready:Boolean,playing:Boolean,speed:Float,change:(Float)->Unit){
    val ctx=androidx.compose.ui.platform.LocalContext.current
    var read by remember(file){mutableStateOf(false)}
    var text by remember(file){mutableStateOf("")}
    var processing by remember(file){mutableStateOf(false)}
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        TextButton(onClick={
            val next=when(speed){1f->1.5f;1.5f->2f;else->1f}
            if(!playing || runCatching {player.playbackParams=player.playbackParams.setSpeed(next)}.isSuccess) change(next)
        }){Text(when(speed){1f->"1×";1.5f->"1,5×";else->"2×"})}
        TextButton(enabled=ready && !processing,onClick={read=true}){Text(if(processing)"Распознаю…" else "В текст")}
    }
    if(read) {
        LaunchedEffect(file){
            if(text.isNotEmpty())return@LaunchedEffect
            processing=true
            try {
                text=when {
                    Build.VERSION.SDK_INT<33 -> "Нужен Android 13 или новее."
                    !SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) -> "На устройстве нет локального распознавания речи."
                    player.duration !in 1..90000 -> "Поддерживаются записи до 90 секунд."
                    else -> transcribe(ctx,file)
                }
            }catch(e:CancellationException){throw e}
            catch(_:Exception){text=""}
            finally{processing=false}
        }
        AlertDialog(onDismissRequest={read=false},title={Text("Расшифровка на устройстве")},text={
            androidx.compose.foundation.lazy.LazyColumn {
                item { SelectionContainer {Text(if(processing)"Распознаю…" else text.ifBlank{"Не удалось распознать запись. Проверьте поддержку аудиофайлов и русскую офлайн-модель."})} }
            }
        },confirmButton={TextButton(onClick={read=false}){Text("Закрыть")}})
    }
}
