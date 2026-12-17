package ru.example.teamchat

import android.content.Context
import android.hardware.*
import android.media.*
import android.os.PowerManager
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.delay

internal val recentPreviews=object:android.util.LruCache<String,ImageBitmap>(8*1024*1024) {
    override fun sizeOf(key:String,value:ImageBitmap)=value.width*value.height*4
}

internal fun Modifier.bounceOnce(key:Any,sticker:Boolean=false)=composed {
    val progress=remember(key){Animatable(0f)}
    LaunchedEffect(key){
        progress.animateTo(1f,tween(if(sticker)650 else 340,easing=LinearEasing))
    }
    graphicsLayer {
        val x=progress.value
        val wave=kotlin.math.sin(x*3.1415927f)
        scaleX=1f+.14f*wave
        scaleY=scaleX
        if(sticker) {
            translationY=-size.height*.08f*wave
            rotationZ=6f*kotlin.math.sin(x*6.2831855f)*wave
        }
    }
}

internal fun Modifier.dissolve(removing:Boolean):Modifier {
    if(!removing) return this
    return composed {
        val amount=remember{Animatable(0f)}
        LaunchedEffect(Unit){amount.animateTo(1f,tween(340))}
        graphicsLayer {alpha=1f-amount.value;scaleX=1f-.09f*amount.value;scaleY=scaleX}
            .drawWithContent {
                val p=amount.value
                val h=size.height/12f
                for(i in 0..11) {
                    translate(left=p*p*(if(i%2==0)1 else -1)*(i%5+1)*6f,top=-p*i*2f) {
                        clipRect(top=i*h,bottom=(i+1)*h){this@drawWithContent.drawContent()}
                    }
                }
            }
    }
}

@Composable
internal fun EarPlayback(player:MediaPlayer,playing:Boolean) {
    val ctx=LocalContext.current
    DisposableEffect(player,playing) {
        val sensors=ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor=sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        val audio=ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val power=ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        var lock:PowerManager.WakeLock?=null
        var routed=false
        var alive=playing
        fun restore(){
            if(routed) runCatching {player.setPreferredDevice(null)}
            routed=false
            lock?.let{ if(it.isHeld) runCatching{it.release()} }
            lock=null
        }
        val listener=object:SensorEventListener{
            override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
            override fun onSensorChanged(e:SensorEvent){
                if(!alive) return
                val near=e.values[0]<minOf(e.sensor.maximumRange,5f)
                if(!near){restore();return}
                if(routed || audio.mode!=AudioManager.MODE_NORMAL) return
                val devices=audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                if(devices.any{it.type in listOf(3,4,7,8,11,22,23,26,27)})return
                val ear=devices.firstOrNull{it.type==AudioDeviceInfo.TYPE_BUILTIN_EARPIECE} ?:return
                routed=runCatching{player.setPreferredDevice(ear)}.getOrDefault(false)
                if(routed && power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)){
                    runCatching {
                        lock=power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,"Bolivar:Voice")
                        lock?.acquire(120000L)
                    }
                }
            }
        }
        if(playing && sensor!=null) sensors.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {alive=false;sensors.unregisterListener(listener);restore()}
    }
}
