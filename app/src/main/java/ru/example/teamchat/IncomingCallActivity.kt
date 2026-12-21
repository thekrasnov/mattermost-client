package ru.example.teamchat

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// Only immutable call-specific pending intents can launch this private activity.
class IncomingCallActivity:ComponentActivity() {
    private var answer by mutableStateOf(false)
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(VoiceCalls.line?.key!=intent.action || intent.action==null){finish();return}
        if(Build.VERSION.SDK_INT>=27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        answer=state==null && intent.getBooleanExtra("answer",false)
        setContent {
            val call=VoiceCalls.line
            if(call==null || call.key!=intent.action) {
                LaunchedEffect(Unit){finish()}
            } else {
                val dark=isSystemInDarkTheme()
                MaterialTheme(colorScheme=if(dark) darkColorScheme() else lightColorScheme()) {
                    CallScreen(call.token,call.server,standalone=true,autoAnswer=answer,
                        consumed={answer=false},openConversation={ chat ->
                            val guard=getSystemService(android.app.KeyguardManager::class.java)
                            fun openChat() {
                                if(VoiceCalls.line!==call || guard.isDeviceLocked) return
                                VoiceCalls.minimized=true
                                startActivity(Intent(this@IncomingCallActivity,MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    .putExtra("open_channel_id",chat.id))
                                finish()
                            }
                            if(guard.isKeyguardLocked) guard.requestDismissKeyguard(this@IncomingCallActivity,
                                object:android.app.KeyguardManager.KeyguardDismissCallback(){
                                    override fun onDismissSucceeded(){openChat()}
                                })
                            else openChat()
                        })
                }
            }
        }
    }
}

@Composable
internal fun IncomingSettings() {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val manager=context.getSystemService(NotificationManager::class.java)
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) revision++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val channel=remember(revision){ringChannel(context)}
    val full=remember(revision){Build.VERSION.SDK_INT<34 || manager.canUseFullScreenIntent()}
    Text("Входящие звонки",style=MaterialTheme.typography.titleMedium)
    Text(when {
        !manager.areNotificationsEnabled() -> "Включите уведомления приложения."
        channel.importance<NotificationManager.IMPORTANCE_HIGH -> "Разрешите всплывающие уведомления в канале звонков."
        channel.sound==null -> "Звук звонка отключён в Android."
        !full -> "Полноэкранный вызов отключён. Кнопки ответа доступны в уведомлении."
        else -> "Полноэкранные уведомления разрешены."
    },style=MaterialTheme.typography.bodyMedium)
    fun openSettings(intent:Intent) {
        runCatching {context.startActivity(intent)}.onFailure {
            android.widget.Toast.makeText(context,"Откройте настройки приложения в Android",0).show()
        }
    }
    TextButton(onClick={
        openSettings(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID,channel.id))
    }) {Text("Звук и вибрация звонка")}
    if(Build.VERSION.SDK_INT>=34) TextButton(onClick={
        openSettings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+context.packageName)))
    }) {Text("Полноэкранные вызовы")}
}
