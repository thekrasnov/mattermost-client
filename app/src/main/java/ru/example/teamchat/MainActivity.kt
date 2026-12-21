package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import androidx.compose.runtime.key
import androidx.compose.material.icons.filled.Work

import android.Manifest
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.viewinterop.AndroidView
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.provider.ContactsContract
import android.provider.OpenableColumns
import android.provider.Settings
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.InsertPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import java.util.concurrent.Executors
import java.io.File
import java.util.Locale
import java.security.MessageDigest
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun Modifier.waveBackdrop(): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    if (dark || MaterialTheme.colorScheme.primary == Emerald) return background(MaterialTheme.colorScheme.background)
    val wavesModifier = remember {
        val shades = listOf(Color(0xFFABD6FF), Color(0xFFEAF6FF), Color(0xFFBADBFF))
        val glow = Color.White
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val base = Brush.linearGradient(shades)
            val waves = listOf(.28f, .84f, .91f).map { y ->
                val edge = Path().apply {
                    moveTo(0f, h*y)
                    cubicTo(w*.44f,h*(y-.18f),w*.58f,h*(y+.12f),w,h*(y-.13f))
                }
                val fill = Path().apply { addPath(edge); lineTo(w,h); lineTo(0f,h); close() }
                val light = Brush.verticalGradient(listOf(glow.copy(alpha=.32f),Color.Transparent), h*(y-.13f),h*(y+.13f))
                Triple(edge,fill,light)
            }
            onDrawBehind {
                drawRect(base)
                waves.forEach { (edge,fill,light) ->
                    drawPath(fill,light)
                    drawPath(edge,glow.copy(alpha=.64f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                }
            }
        }
    }
    return then(wavesModifier)
}

@Composable
internal fun glassEdge() = BorderStroke(1.dp, Brush.linearGradient(listOf(
    Color.White.copy(alpha=.65f), Color.White.copy(alpha=.13f), MaterialTheme.colorScheme.primary.copy(alpha=.32f)
)))

private enum class AppThemeMode { SYSTEM, LIGHT, DARK, EMERALD }
private val Emerald = Color(0xFF007454)

@Composable
private fun Modifier.scrollEdges(top: Dp, bottom: Dp): Modifier {
    return graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
    }.drawWithCache {
        val t = top.toPx().coerceAtMost(size.height * .45f)
        val b = bottom.toPx().coerceAtMost(size.height * .45f)
        val upper = if(t>0f) Brush.verticalGradient(0f to Color.Transparent, .55f to Color.Black.copy(alpha=.18f), 1f to Color.Black, startY=0f, endY=t) else null
        val lower = if(b>0f) Brush.verticalGradient(0f to Color.Black, .45f to Color.Black.copy(alpha=.14f), 1f to Color.Transparent, startY=size.height-b, endY=size.height) else null
        onDrawWithContent {
            drawContent()
            val mask = androidx.compose.ui.graphics.BlendMode.DstIn
            if(upper!=null) drawRect(upper,size=androidx.compose.ui.geometry.Size(size.width,t),blendMode=mask)
            if(lower!=null) drawRect(lower,topLeft=androidx.compose.ui.geometry.Offset(0f,size.height-b),size=androidx.compose.ui.geometry.Size(size.width,b),blendMode=mask)
        }
    }
}

private fun MattermostChannel.peer(me:String):String? =
    if(type=="D") name.split("__").firstOrNull { it.isNotBlank() && it!=me } else null

private val draftWriter = java.util.concurrent.ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy=true }

private class ChatExtras(private val cache:ChatCache?) {
    val statuses=androidx.compose.runtime.mutableStateMapOf<String,String>()
    val typing=androidx.compose.runtime.mutableStateMapOf<String,Long>()
    val drafts=androidx.compose.runtime.mutableStateMapOf<String,String>()
    val touched=mutableSetOf<String>()
    private var ready=false
    private var pending:java.util.concurrent.ScheduledFuture<*>?=null
    var socket:okhttp3.WebSocket?=null
    private var sequence=1
    private var lastChannel=""
    private var lastSignal=0L
    fun restore(values:Map<String,String>) {
        drafts.putAll(values.filterKeys { it !in touched })
        ready=true
        if(touched.isNotEmpty()) persist()
    }
    private fun persist() {
        val copy=drafts.toMap()
        pending?.cancel(false)
        pending=draftWriter.schedule({ cache?.saveDrafts(copy) },250,java.util.concurrent.TimeUnit.MILLISECONDS)
    }
    fun change(id:String,value:String) {
        touched.add(id)
        if(value.isEmpty()) drafts.remove(id) else drafts[id]=value
        if(ready) persist()
        val now=android.os.SystemClock.elapsedRealtime()
        if(value.isBlank() || (id==lastChannel && now-lastSignal<3000)) return
        val data=org.json.JSONObject().put("channel_id",id).put("parent_id","")
        if(socket?.send(org.json.JSONObject().put("seq",++sequence).put("action","user_typing").put("data",data).toString())==true) {
            lastChannel=id
            lastSignal=now
        }
    }
    fun status(chat:ChatItem) = chat.peerId?.let { statuses[it] }
    fun subtitle(chat:ChatItem):String {
        if(typing.containsKey(chat.id)) return "Печатает…"
        return when(status(chat)) {
            "online" -> "В сети"
            "away" -> "Отошёл"
            "dnd" -> "Не беспокоить"
            "offline" -> "Не в сети"
            else -> if(chat.isChannel) "Канал" else if(chat.peerId==null) "Чат" else "Личный чат"
        }
    }
}

internal data class ChatItem(
    val id: String,
    val name: String,
    val preview: String,
    val time: String,
    val unread: Int = 0,
    val initials: String,
    val isChannel: Boolean = false,
    val channelId: String? = null,
    val peerId: String? = null,
    val lastActivityAt: Long = 0L
)

private data class PhoneContact(val name: String, val number: String)

internal data class MessageAttachment(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long
)

internal data class MessageItem(
    val text: String,
    val time: String,
    val mine: Boolean,
    val read: Boolean = false,
    val audioFileId: String? = null,
    val attachments: List<MessageAttachment> = emptyList(),
    val createdAt: Long = 0L,
    val postId: String = "",
    val rootId: String = "",
    val replyId: String = "",
    val edited: Boolean = false,
    val pinned:Boolean = false,
    val reactions: Map<String, Set<String>> = emptyMap()
) {
    fun summary() = text.displayEmoji().ifBlank { attachments.firstOrNull()?.name ?: "Вложение" }
}

private val quickEmoji = linkedMapOf("+1" to "👍", "heart" to "❤️", "joy" to "😂", "fire" to "🔥", "clap" to "👏", "eyes" to "👀")


private val networkExecutor = Executors.newSingleThreadExecutor()
private val updateExecutor = Executors.newSingleThreadExecutor()
private val mainThreadHandler = Handler(Looper.getMainLooper())
private const val MESSAGE_NOTIFICATION_CHANNEL = "mattermost_messages"
private const val DEFAULT_MATTERMOST_URL = "https://chat.bolivar.ru:8443"
private val chatEmojis = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "😊", "😇", "🙂", "🙃", "😉", "😌", "😍",
    "🥰", "😘", "😗", "😙", "😚", "😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢", "🫣", "🤫",
    "🤔", "🫡", "🤐", "🤨", "😐", "😑", "😶", "🫥", "😏", "😒", "🙄", "😬", "😮‍💨", "🤥", "😴", "🥱",
    "😭", "😢", "🥺", "😤", "😠", "😡", "🤯", "😳", "🥵", "🥶", "😱", "😨", "🤩", "🥳", "😎", "🤓",
    "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉",
    "👆", "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🙏", "💪",
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "🩷", "🩵", "🩶", "💔", "❤️‍🔥", "❤️‍🩹", "💕",
    "💞", "💓", "💗", "💖", "💘", "💝", "💟", "❣️", "🔥", "✨", "⭐", "🌟", "🎉", "🎊", "🎈", "🎁",
    "✅", "❌", "⚠️", "💯", "💬", "💡", "☕", "🍕", "🍔", "🍟", "🍰", "🍫", "⚽", "🏆", "🚗", "✈️"
)

internal fun postNewMessageNotification(context: android.content.Context, channelId: String, title: String, newCount: Int, preview: String? = null) {
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    val notificationId = channelId.hashCode()
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("open_channel_id", channelId)
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = Notification.Builder(context, soundChannel(context,channelId,MESSAGE_NOTIFICATION_CHANNEL))
        .setSmallIcon(android.R.drawable.sym_action_chat)
        .setContentTitle(title)
        .setContentText(preview?.displayEmoji()?.takeIf { it.isNotBlank() } ?: if (newCount == 1) "Новое сообщение" else "Новых сообщений: $newCount")
        .setNumber(newCount.coerceAtLeast(1))
        .setBadgeIconType(Notification.BADGE_ICON_SMALL)
        .setVisibility(Notification.VISIBILITY_PRIVATE)
        .setCategory(Notification.CATEGORY_MESSAGE)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()
    context.getSystemService(NotificationManager::class.java).notify(notificationId, notification)
}

private fun clearExpiredAttachmentCache(context: android.content.Context) {
    val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
    val voiceFiles = context.cacheDir.listFiles()?.filter { it.name.startsWith("voice-") }.orEmpty()
    val sharedFiles = File(context.cacheDir, "shared-attachments").listFiles()?.toList().orEmpty()
    (voiceFiles + sharedFiles).filter { it.lastModified() < cutoff }.forEach { it.delete() }
}

internal fun decodeAvatar(bytes: ByteArray?): ImageBitmap? {
    if (bytes == null || bytes.isEmpty()) return null
    return runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
}

private data class UpdateCheckResult(val status: String, val installerUri: Uri? = null)

private fun signingCertificateDigests(info: android.content.pm.PackageInfo): Set<String> {
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.signingInfo?.apkContentsSigners
    } else {
        @Suppress("DEPRECATION")
        info.signatures
    }
    return signatures.orEmpty().map { signature ->
        MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { byte -> "%02x".format(byte) }
    }.toSet()
}

class MainActivity : ComponentActivity() {
    private val requestedChatChannelId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearExpiredAttachmentCache(this)
        if(intent.getBooleanExtra("show_voice",false)) VoiceCalls.minimized=false
        requestedChatChannelId.value = intent.getStringExtra("open_channel_id")
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(MESSAGE_NOTIFICATION_CHANNEL, "Сообщения", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    setShowBadge(true)
                    description = "Новые сообщения в чатах Mattermost"
                }
            )
        }
        setContent {
            TeamChatApp(requestedChatChannelId.value) { requestedChatChannelId.value = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if(intent.getBooleanExtra("show_voice",false)) VoiceCalls.minimized=false
        requestedChatChannelId.value = intent.getStringExtra("open_channel_id")
    }
}

@Composable
private fun TeamChatApp(requestedChatChannelId: String? = null, onRequestedChatConsumed: () -> Unit = {}) {
    var settingsPage by remember { mutableStateOf("appearance") }
    var selectedSection by remember { mutableStateOf("Чаты") }
    var selectedChat by remember { mutableStateOf<ChatItem?>(null) }
    val uiContext = LocalContext.current
    val context = uiContext.applicationContext
    val view = LocalView.current
    val notificationPrefs = remember { context.getSharedPreferences("teamchat_notifications", 0) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val appearancePrefs = remember { context.getSharedPreferences("teamchat_appearance", 0) }
    val defaultTabs = listOf("Чаты","Звонки","Контакты","Работа","Профиль")
    var tabs by remember {
        val saved = appearancePrefs.getString("tabs", null)?.split("|")
        val order=saved.orEmpty().filter{it in defaultTabs}.distinct().toMutableList()
        if("Чаты" in order && "Звонки" !in order) order.add(order.indexOf("Чаты")+1,"Звонки")
        mutableStateOf((order+defaultTabs).distinct())
    }
    var themeMode by remember {
        mutableStateOf(
            runCatching { AppThemeMode.valueOf(appearancePrefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM") }
                .getOrDefault(AppThemeMode.SYSTEM)
        )
    }
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT, AppThemeMode.EMERALD -> false
        AppThemeMode.DARK -> true
    }
    SideEffect {
        var currentContext = uiContext
        while (currentContext is ContextWrapper && currentContext !is Activity) {
            currentContext = currentContext.baseContext
        }
        val window = (currentContext as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    val appColorScheme = if (themeMode == AppThemeMode.EMERALD) {
        lightColorScheme(
            primary = Emerald, onPrimary = Color.White,
            primaryContainer = Color(0xFFCBF5D7), onPrimaryContainer = Color(0xFF103C29),
            secondary = Color(0xFF326755), secondaryContainer = Color(0xFFD8F6E5),
            onSecondaryContainer = Color(0xFF103C29),
            background = Color(0xFFF2EFE8), onBackground = Color(0xFF101D19),
            surface = Color.White, surfaceVariant = Color(0xFFECF2EF),
            onSurface = Color(0xFF101D19), onSurfaceVariant = Color(0xFF415750),
            surfaceTint = Emerald
        )
    } else if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF91C7FF),
            onPrimary = Color(0xFF071729),
            secondary = Color(0xFFAEC9E6),
            secondaryContainer = Color(0xFF253B54),
            background = Color(0xFF101722),
            surface = Color(0xFF1C2737),
            surfaceVariant = Color(0xFF29384C),
            onSurface = Color(0xFFF8FAFF),
            onSurfaceVariant = Color(0xFFC4D1E2)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF005BBE),
            onPrimary = Color.White,
            secondary = Color(0xFF718BAA),
            secondaryContainer = Color(0xFFD4E9FF),
            background = Color(0xFFDCEEFF),
            surface = Color(0xFFF7FBFF),
            surfaceVariant = Color(0xFFE6F2FF),
            onSurface = Color(0xFF0B1B32),
            onSurfaceVariant = Color(0xFF354860)
        )
    }
    val updateThemeMode: (AppThemeMode) -> Unit = { mode ->
        themeMode = mode
        appearancePrefs.edit().putString("theme_mode", mode.name).apply()
    }
    val sessionStore = remember { MattermostSessionStore(context) }
    var serverUrl by remember { mutableStateOf(sessionStore.serverUrl.ifBlank { DEFAULT_MATTERMOST_URL }) }
    var sessionToken by remember { mutableStateOf(sessionStore.readToken()) }
    var currentUser by remember { mutableStateOf<MattermostUser?>(null) }
    var profileAvatar by remember { mutableStateOf<ImageBitmap?>(null) }
    var isProfileSaving by remember { mutableStateOf(false) }
    var profileStatus by remember { mutableStateOf("") }
    val serverChats = remember { mutableStateListOf<ChatItem>() }
    val pinnedPrefs = remember { context.getSharedPreferences("teamchat_pinned_chats", 0) }
    var pinnedChatIds by remember {
        mutableStateOf(pinnedPrefs.getStringSet("ids", emptySet()).orEmpty().toSet())
    }
    var isConnecting by remember { mutableStateOf(false) }
    var connectionStatus by remember { mutableStateOf("") }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }
    var pendingUpdateUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUpdateTitle by remember { mutableStateOf("") }
    var showUpdatePrompt by remember { mutableStateOf(false) }
    val installUpdate: (Uri) -> Unit = { installerUri ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            updateStatus = "Разрешите установку обновлений для приложения, затем нажмите «Установить» ещё раз"
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(installerUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Установить обновление").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    val checkForUpdate: () -> Unit = {
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            updateStatus = "Проверяем GitHub Releases…"
            updateExecutor.execute {
                runCatching {
                    val release = GithubReleaseApi().latestApk()
                        ?: return@runCatching UpdateCheckResult("В GitHub пока нет опубликованного APK")
                    @Suppress("DEPRECATION")
                    val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    if (release.version.removePrefix("v") == currentVersion) {
                        return@runCatching UpdateCheckResult("Установлена последняя версия ($currentVersion)")
                    }
                    val updateDirectory = File(context.cacheDir, "updates").apply { mkdirs() }
                    val safeName = release.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update.apk" }
                    val apkFile = File(updateDirectory, "${release.version}_$safeName").apply {
                        writeBytes(GithubReleaseApi().downloadApk(release) { percent ->
                            mainThreadHandler.post { updateStatus = if(percent<0) "Скачиваем обновление…" else "Скачиваем обновление · $percent%" }
                        })
                    }
                    val packageManager = context.packageManager
                    val signingFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        PackageManager.GET_SIGNING_CERTIFICATES
                    } else {
                        @Suppress("DEPRECATION")
                        PackageManager.GET_SIGNATURES
                    }
                    @Suppress("DEPRECATION")
                    val archive = packageManager.getPackageArchiveInfo(apkFile.absolutePath, signingFlag)
                        ?: throw IllegalStateException("Файл в канале не является корректным APK")
                    if (archive.packageName != context.packageName) {
                        throw IllegalStateException("APK предназначен для другого приложения")
                    }
                    @Suppress("DEPRECATION")
                    val installed = packageManager.getPackageInfo(context.packageName, signingFlag)
                    val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) archive.longVersionCode else archive.versionCode.toLong()
                    val installedCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) installed.longVersionCode else installed.versionCode.toLong()
                    if (archiveCode <= installedCode) {
                        return@runCatching UpdateCheckResult("Установлена последняя версия (${installed.versionName ?: ""})")
                    }
                    val installedSigners = signingCertificateDigests(installed)
                    val updateSigners = signingCertificateDigests(archive)
                    if (installedSigners.isEmpty() || updateSigners != installedSigners) {
                        throw SecurityException("Подпись APK не совпадает с установленным приложением; обновление заблокировано")
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apkFile)
                    UpdateCheckResult("Доступна версия ${archive.versionName ?: release.version} (${release.version})", uri)
                }.onSuccess { result ->
                    mainThreadHandler.post {
                        isCheckingUpdate = false
                        updateStatus = result.status
                        if (result.installerUri != null) {
                            pendingUpdateUri = result.installerUri
                            pendingUpdateTitle = result.status
                            showUpdatePrompt = true
                        }
                    }
                }.onFailure { error ->
                    mainThreadHandler.post {
                        isCheckingUpdate = false
                        updateStatus = error.message ?: "Не удалось проверить обновления"
                    }
                }
            }
        }
    }
    BackHandler(enabled = selectedSection == "Настройки" && selectedChat == null) { selectedSection = "Профиль" }
    BackHandler(enabled = selectedChat != null) {
        selectedChat = null
    }
    val cache = remember(serverUrl,sessionToken) { sessionToken?.let { ChatCache(context,it,serverUrl) } }
    val extras=remember(cache) { ChatExtras(cache) }
    LaunchedEffect(extras) {
        extras.restore(withContext(Dispatchers.IO) { cache?.drafts().orEmpty() })
    }
    val conversations = remember(sessionToken) {
        mutableMapOf<String, androidx.compose.runtime.snapshots.SnapshotStateList<MessageItem>>()
    }
    var refresh by remember { mutableStateOf(0L) }
    var foreground by remember { mutableStateOf(view.hasWindowFocus()) }
    DisposableEffect(foreground,selectedChat?.channelId) {
        visibleChannel=selectedChat?.channelId?.takeIf { foreground }
        onDispose { visibleChannel=null }
    }
    DisposableEffect(view) {
        val observer = view.viewTreeObserver
        val listener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { foreground=it }
        observer.addOnWindowFocusChangeListener(listener)
        onDispose { if(observer.isAlive) observer.removeOnWindowFocusChangeListener(listener) }
    }
    LaunchedEffect(sessionToken,currentUser?.id) {
        val badgeToken=sessionToken ?: return@LaunchedEffect
        if(currentUser==null) return@LaunchedEffect
        snapshotFlow { serverChats.associate { it.id to it.unread } }.collectLatest { counts ->
            withContext(Dispatchers.IO) {
                if(sessionStore.readToken()==badgeToken) syncBadges(context,counts)
            }
        }
    }
    LaunchedEffect(cache,currentUser?.id) {
        val storage=cache ?: return@LaunchedEffect
        val user=currentUser ?: return@LaunchedEffect
        scheduleInbox(context)
        registerPush(context)
        snapshotFlow { SavedHome(currentUser ?: user,serverChats.toList()) }.collectLatest { home ->
            withContext(Dispatchers.IO) { storage.saveHome(home) }
        }
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser == null || Build.VERSION.SDK_INT < 33 || notificationPrefs.getBoolean("permission_prompted", false)) return@LaunchedEffect
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPrefs.edit().putBoolean("permission_prompted", true).apply()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(sessionToken, currentUser?.id) {
        val token = sessionToken ?: return@LaunchedEffect
        val userId = currentUser?.id ?: return@LaunchedEffect
        val api=MattermostApi(serverUrl)
        val changes=kotlinx.coroutines.channels.Channel<String>(kotlinx.coroutines.channels.Channel.UNLIMITED)
        var connected by mutableStateOf(false)
        val revisions=mutableMapOf<String,Long>()
        suspend fun refreshPresence(ids:List<String>) {
            val before=ids.associateWith { revisions[it] }
            val result=try {
                withContext(Dispatchers.IO){api.presence(ids,token)}
            } catch(cancel:kotlinx.coroutines.CancellationException){ throw cancel }
              catch(_:Exception){ null }
            for(id in ids) {
                if(before[id]!=revisions[id]) continue
                val value=result?.get(id)
                if(!value.isNullOrBlank()) extras.statuses[id]=value
                else if(result!=null || !connected) extras.statuses.remove(id)
            }
        }
        launch {
            snapshotFlow { Triple(serverChats.mapNotNull { it.peerId }.distinct().sorted(),foreground,connected) }
                .collectLatest { (ids,visible,_) ->
                    if(visible && ids.isNotEmpty()) while(isActive) {
                        val others=ids.filterNot { it==selectedChat?.peerId }
                        if(others.isNotEmpty()) refreshPresence(others)
                        delay(if(connected) 45000L else 20000L)
                    }
                }
        }
        launch {
            snapshotFlow { Triple(selectedChat?.peerId,foreground,connected) }.collectLatest { (peer,visible,_) ->
                if(peer!=null && visible) while(isActive) {
                    refreshPresence(listOf(peer))
                    delay(10000L)
                }
            }
        }
        launch {
            var retry=1500L
            while(isActive) {
                try {
                    liveChanges(serverUrl,token).collect { event ->
                        if(event.socket!=null) {extras.socket=event.socket;connected=true}
                        val id=event.channelId
                        if(event.type=="call_start") {
                            val caller=serverChats.firstOrNull { it.id==id && it.peerId==event.user && event.user!=userId }
                            if(caller!=null) VoiceCalls.incoming(context,Line(caller,serverUrl,token,userId,event.status))
                            return@collect
                        }
                        if(event.type in listOf("call_end","user_joined","user_left")) {
                            if(VoiceCalls.ringing && VoiceCalls.line?.chat?.id==id &&
                                (event.type=="call_end" || event.type=="user_left" || event.user==userId)) VoiceCalls.end(elsewhere=event.user==userId && event.type=="user_joined")
                            return@collect
                        }
                        if(event.type=="status_change") {
                            if(event.user.isNotBlank() && event.status.isNotBlank()) {
                                revisions[event.user]=(revisions[event.user] ?: 0L)+1L
                                extras.statuses[event.user]=event.status
                            }
                            return@collect
                        }
                        if(event.type=="typing") {
                            if(id.isNotBlank() && event.user!=userId) {
                                val stamp=android.os.SystemClock.elapsedRealtime()
                                extras.typing[id]=stamp
                                launch {
                                    delay(5500)
                                    if(extras.typing[id]==stamp) extras.typing.remove(id)
                                }
                            }
                            return@collect
                        }
                        if(event.type=="posted") extras.typing.remove(id)
                        connected=true
                        retry=1500L
                        changes.trySend(id)
                    }
                } catch(e:Exception) { if(!isActive) return@launch }
                connected=false
                extras.statuses.clear()
                extras.socket=null
                extras.typing.clear()
                delay(retry)
                retry=(retry*2).coerceAtMost(60000L)
            }
        }
        launch {
            while(isActive) {
                delay(if(connected) 60000L else 12000L)
                changes.trySend("*")
            }
        }
        launch { snapshotFlow { foreground }.collect { if(it) changes.trySend("*") } }
        for(first in changes) {
            delay(180)
            val ids=mutableSetOf(first)
            while(true) ids.add(changes.tryReceive().getOrNull() ?: break)
            val active=selectedChat?.channelId?.takeIf { foreground }
            if(active!=null && ("*" in ids || active in ids)) {
                refresh++
                context.getSystemService(NotificationManager::class.java).cancel(active.hashCode())
            }
            val knownIds = serverChats.mapTo(mutableSetOf()) { it.id }
            if ("*" in ids || ids.any { it !in knownIds }) {
                val fresh=withContext(Dispatchers.IO) { runCatching { api.channels(userId,token,knownIds) }.getOrNull() }
                fresh?.filter { channel -> serverChats.none { it.id==channel.id } }?.forEach { channel ->
                    ids.add(channel.id)
                    val name=channel.displayName.ifBlank { channel.name }
                    serverChats.add(ChatItem(channel.id,name,"","",0,name.take(2).uppercase(),channel.type=="O" || channel.type=="P",channel.id,channel.peer(userId),channel.lastPostAt))
                }
            }
            val known=serverChats.mapNotNull { it.channelId }
            val channels=if("*" in ids) known else known.filter { it in ids }
            val counts=withContext(Dispatchers.IO) { api.unreadCounts(userId,channels,token) }
            val changed=channels.filter { id -> id in ids || (counts[id] ?: 0) > (serverChats.firstOrNull { it.id==id }?.unread ?: 0) }
            val latest=withContext(Dispatchers.IO) { api.latestPosts(changed,userId,token) }
            for((id,count) in counts) {
                val index=serverChats.indexOfFirst { it.channelId==id }
                if(index<0) continue
                val old=serverChats[index]
                val post=latest[id]
                val visible=foreground && selectedChat?.channelId==id
                if(visible && count>0) launch(Dispatchers.IO) { runCatching { api.markChannelViewed(userId,id,token) } }
                if(!visible && post!=null && count>0 && (count>old.unread || post.createAt>old.lastActivityAt)) {
                    notifyOnce(context,userId,id,old.name,count,post)
                }
                serverChats[index]=old.copy(unread=if(visible) 0 else count,preview=post?.preview ?: old.preview,
                    time=post?.time ?: old.time,lastActivityAt=post?.createAt ?: old.lastActivityAt)
            }
        }
    }

    LaunchedEffect(Unit) {
        checkForUpdate()
        val savedToken = sessionToken ?: return@LaunchedEffect
        val home=withContext(Dispatchers.IO) { cache?.home() }
        if(home!=null && sessionToken==savedToken) {
            currentUser=home.user
            serverChats.addAll(home.chats)
        }
        isConnecting = true
        connectionStatus = "Подключаемся к Mattermost…"
        networkExecutor.execute {
            runCatching {
                val api = MattermostApi(serverUrl)
                val user = api.currentUser(savedToken)
                val channelData = api.channels(user.id, savedToken)
                val latestMessages = api.latestPosts(channelData.map { it.id }, user.id, savedToken)
                val channels = channelData.map { channel ->
                    val latest = latestMessages[channel.id]
                    ChatItem(
                        id = channel.id,
                        name = channel.displayName.ifBlank { channel.name },
                        preview = latest?.preview ?: "Нет сообщений",
                        time = latest?.time ?: "",
                        unread = channel.unreadCount,
                        initials = channel.displayName.take(2).uppercase().ifBlank { "MM" },
                        isChannel = channel.type == "O" || channel.type == "P",
                        channelId = channel.id, peerId = channel.peer(user.id),
                        lastActivityAt = latest?.createAt ?: channel.lastPostAt
                    )
                }
                val avatar = runCatching { decodeAvatar(api.profileImage(user.id, savedToken)) }.getOrNull()
                mainThreadHandler.post {
                    if(sessionToken!=savedToken) return@post
                    currentUser = user
                    profileAvatar = avatar
                    serverChats.clear()
                    serverChats.addAll(channels)
                    isConnecting = false
                    connectionStatus = "Подключено к серверу"
                }
            }.onFailure { error ->
                mainThreadHandler.post {
                    if(sessionToken!=savedToken) return@post
                    if(error !is SessionExpired && home!=null) {
                        isConnecting=false
                        connectionStatus="Нет связи. Показаны сохранённые чаты"
                        return@post
                    }
                    if(error is SessionExpired) {
                        sessionStore.clear()
                        val expiredCache=cache
                        networkExecutor.execute { expiredCache?.clear() }
                        selectedChat=null
                        cancelInbox(context)
                    }
                    sessionToken = null
                    currentUser = null
                    serverChats.clear()
                    isConnecting = false
                    connectionStatus = error.message ?: "Не удалось подключиться"
                }
            }
        }
    }

    val connectToMattermost: (String, String, String) -> Unit = { address, login, password ->
        val normalizedAddress = if (address.startsWith("https://", true)) address.trimEnd('/')
            else if (address.startsWith("http://", true)) ""
            else "https://${address.trim().trimEnd('/')}"
        if (normalizedAddress.isBlank()) {
            connectionStatus = "Для подключения через интернет нужен HTTPS-адрес сервера"
        } else {
            isConnecting = true
            connectionStatus = "Подключаемся…"
            networkExecutor.execute {
                runCatching {
                    val api = MattermostApi(normalizedAddress)
                    val (newToken, user) = api.login(login.trim(), password)
                    val channelData = api.channels(user.id, newToken)
                    val latestMessages = api.latestPosts(channelData.map { it.id }, user.id, newToken)
                    val channels = channelData.map { channel ->
                        val latest = latestMessages[channel.id]
                        ChatItem(
                            id = channel.id,
                            name = channel.displayName.ifBlank { channel.name },
                            preview = latest?.preview ?: "Нет сообщений",
                            time = latest?.time ?: "",
                            unread = channel.unreadCount,
                            initials = channel.displayName.take(2).uppercase().ifBlank { "MM" },
                            isChannel = channel.type == "O" || channel.type == "P",
                            channelId = channel.id, peerId = channel.peer(user.id),
                            lastActivityAt = latest?.createAt ?: channel.lastPostAt
                        )
                    }
                    val avatar = runCatching { decodeAvatar(api.profileImage(user.id, newToken)) }.getOrNull()
                    mainThreadHandler.post {
                        serverUrl = normalizedAddress
                        sessionStore.serverUrl = normalizedAddress
                        sessionStore.saveToken(newToken)
                        sessionToken = newToken
                        currentUser = user
                        profileAvatar = avatar
                        serverChats.clear()
                        serverChats.addAll(channels)
                        selectedSection = "Чаты"
                        isConnecting = false
                        connectionStatus = "Подключено · каналов: ${channels.size}"
                        checkForUpdate()
                    }
                }.onFailure { error ->
                    mainThreadHandler.post {
                        isConnecting = false
                        connectionStatus = error.message ?: "Ошибка подключения к серверу"
                    }
                }
            }
        }
    }

    val disconnectFromMattermost = {
        val oldCache=cache
        val previousToken=sessionToken
        val previousServer=serverUrl
        if(previousToken!=null && pushConfigured(context)) networkExecutor.execute {
            runCatching { MattermostApi(previousServer).logout(previousToken) }
        }
        sessionStore.clear()
        cancelInbox(context)
        networkExecutor.execute { oldCache?.clear() }
        sessionToken = null
        currentUser = null
        profileAvatar = null
        serverChats.clear()
        selectedChat = null
        connectionStatus = "Сеанс завершён"
    }

    val saveProfile: (String, String) -> Unit = { firstName, lastName ->
        val user = currentUser
        val token = sessionToken
        if (user != null && token != null && !isProfileSaving) {
            isProfileSaving = true
            profileStatus = "Сохраняем изменения…"
            networkExecutor.execute {
                runCatching { MattermostApi(serverUrl).updateProfile(user.id, firstName.trim(), lastName.trim(), token) }
                    .onSuccess { updatedUser ->
                        mainThreadHandler.post {
                            currentUser = updatedUser
                            isProfileSaving = false
                            profileStatus = "Профиль обновлён"
                        }
                    }
                    .onFailure { error ->
                        mainThreadHandler.post {
                            isProfileSaving = false
                            profileStatus = error.message ?: "Не удалось сохранить профиль"
                        }
                    }
            }
        }
    }

    val uploadAvatar: (Uri) -> Unit = { uri ->
        val user = currentUser
        val token = sessionToken
        if (user != null && token != null && !isProfileSaving) {
            isProfileSaving = true
            profileStatus = "Загружаем фото…"
            networkExecutor.execute {
                runCatching {
                    val resolver = context.contentResolver
                    val imageBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Не удалось прочитать выбранное фото")
                    if (imageBytes.size > 20 * 1024 * 1024) {
                        throw IllegalStateException("Размер фото превышает 20 МБ")
                    }
                    val mimeType = resolver.getType(uri) ?: "image/jpeg"
                    val api = MattermostApi(serverUrl)
                    api.uploadProfileImage(user.id, imageBytes, mimeType, token)
                    decodeAvatar(api.profileImage(user.id, token, System.currentTimeMillis()) ?: imageBytes)
                        ?: throw IllegalStateException("Сервер не вернул загруженное фото")
                }
                    .onSuccess { avatar ->
                        mainThreadHandler.post {
                            profileAvatar = avatar
                            isProfileSaving = false
                            profileStatus = "Фото профиля обновлено"
                        }
                    }
                    .onFailure { error ->
                        mainThreadHandler.post {
                            isProfileSaving = false
                            profileStatus = error.message ?: "Не удалось загрузить фото"
                        }
                    }
            }
        }
    }

    val togglePinnedChat: (String) -> Unit = { chatId ->
        val updated = pinnedChatIds.toMutableSet().apply {
            if (!add(chatId)) remove(chatId)
        }
        pinnedChatIds = updated
        pinnedPrefs.edit().putStringSet("ids", updated).apply()
    }
    val updateChatPreview: (String, MessageItem) -> Unit = { chatId, message ->
        val index = serverChats.indexOfFirst { it.id == chatId }
        if (index >= 0) {
            serverChats[index] = serverChats[index].copy(
                preview = if (message.text.isNotBlank()) {
                    if (message.mine) "Вы: ${message.text}" else message.text
                } else {
                    message.attachments.firstOrNull()?.name ?: "Вложение"
                },
                time = message.time,
                lastActivityAt = System.currentTimeMillis()
            )
        }
    }
    var locate by remember(sessionToken) { mutableStateOf("") }
    val openChat: (ChatItem) -> Unit = { chat ->
        locate=""
        selectedChat = chat
        val index = serverChats.indexOfFirst { it.id == chat.id }
        if (index >= 0) {
            serverChats[index] = serverChats[index].copy(unread = 0)
            context.getSystemService(NotificationManager::class.java).cancel(chat.channelId?.hashCode() ?: chat.id.hashCode())
        }
        val userId = currentUser?.id
        val token = sessionToken
        val channelId = chat.channelId
        if (userId != null && token != null && channelId != null) {
            networkExecutor.execute { runCatching { MattermostApi(serverUrl).markChannelViewed(userId, channelId, token) } }
        }
    }
    LaunchedEffect(requestedChatChannelId, serverChats.size) {
        val channelId = requestedChatChannelId ?: return@LaunchedEffect
        val chat = serverChats.firstOrNull { it.channelId == channelId } ?: return@LaunchedEffect
        selectedSection = "Чаты"
        openChat(chat)
        onRequestedChatConsumed()
    }

    MaterialTheme(colorScheme = appColorScheme) {
        Column(Modifier.fillMaxSize()) {
        CallScreen(sessionToken,serverUrl,openConversation={ chat ->
            VoiceCalls.minimized=true
            if (selectedChat?.id != chat.id) {
                selectedSection="Чаты"
                openChat(chat)
            }
        })
        AnimatedContent(
            modifier=Modifier.weight(1f),
            targetState = selectedChat,
            transitionSpec = {
                val enteringChat = targetState != null
                val direction = if (enteringChat) 1 else -1
                (slideInHorizontally(tween(290, easing = FastOutSlowInEasing)) { it * direction / 3 } +
                    fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(250, easing = FastOutSlowInEasing)) { -it * direction / 5 } +
                        fadeOut(tween(180)))
            },
            label = "chat-open-close-transition"
        ) { targetChat ->
          if (targetChat != null) {
            val chat = targetChat
            val messages = conversations.getOrPut(chat.id) { mutableStateListOf() }
            ConversationScreen(
                locate=locate, located={locate=""},
                activeChat = foreground && selectedChat?.channelId == chat.channelId,
                chat = chat,
                messages = messages,
                cache = cache, refresh = refresh, extras = extras,
                onBack = { selectedChat = null },
                serverUrl = serverUrl,
                sessionToken = sessionToken,
                currentUserId = currentUser?.id,
                targets = serverChats,
                onForwarded = { target, sent ->
                    conversations[target.id]?.add(sent)
                    updateChatPreview(target.id, sent)
                },
                onLastChanged = { last ->
                    val idx = serverChats.indexOfFirst { it.id == chat.id }
                    if(idx >= 0) serverChats[idx] = serverChats[idx].copy(
                        preview = last?.let { (if(it.mine) "Вы: " else "") + it.summary() } ?: "Нет сообщений",
                        time = last?.time.orEmpty(), lastActivityAt = last?.createdAt ?: 0L)
                },
                onMessageSent = { updateChatPreview(chat.id, it) }
            )
          } else if (sessionToken != null && currentUser == null) {
            Box(
                Modifier.fillMaxSize().background(appColorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(color = appColorScheme.primary)
                    Text("Подключаемся к Mattermost…", color = appColorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
            }
          } else if (currentUser == null) {
            ConnectionOnboardingScreen(
                serverUrl = serverUrl,
                isConnecting = isConnecting,
                connectionStatus = connectionStatus,
                onConnect = connectToMattermost
            )
          } else {
            MainSection(
                server=serverUrl,auth=sessionToken,me=currentUser?.id,
                openHit={ c,id -> openChat(c);locate=id },
                userKey = serverUrl+"."+currentUser?.id,
                createRoom = {
                    val me=currentUser?.id
                    val auth=sessionToken
                    if(me!=null && auth!=null) RoomButton(serverUrl,auth,me) { room ->
                        if(serverChats.none { it.id==room.id }) serverChats.add(room)
                        openChat(room)
                    }
                },
                contacts = { modifier,bottom ->
                    ContactsScreen(modifier,bottom,serverUrl,sessionToken,currentUser?.id,serverChats) { chat ->
                        if(serverChats.none { it.id==chat.id }) serverChats.add(chat)
                        openChat(chat)
                    }
                },
                stories = {
                    val storyUser=currentUser
                    val storyToken=sessionToken
                    if(storyUser!=null && storyToken!=null) androidx.compose.runtime.key(serverUrl,storyUser.id,storyToken) {
                        Stories(serverUrl,storyToken,storyUser,profileAvatar,foreground)
                    }
                },
                tabs = tabs,
                section = selectedSection,
                settingsPage = settingsPage,
                onSection = { selectedSection = it },
                onChat = openChat,
                chats = serverChats, extras = extras,
                pinnedChatIds = pinnedChatIds,
                onTogglePinnedChat = togglePinnedChat,
                isDarkTheme = darkTheme,
                profileContent = { modifier ->
                    ProfileScreen(
                        connectedUser = currentUser,
                        avatar = profileAvatar,
                        isSaving = isProfileSaving,
                        status = profileStatus,
                        onSaveProfile = saveProfile,
                        onUploadAvatar = uploadAvatar,
                        openSettings = { category ->
                            settingsPage = category
                            selectedSection = "Настройки"
                        },
                        modifier = modifier
                    )
                },
                settingsContent = { modifier ->
                    SettingsScreen(
                        tabs = tabs,
                        reorder = { order ->
                            tabs = order
                            appearancePrefs.edit().putString("tabs",order.joinToString("|")).apply()
                        },
                        page = settingsPage,
                        themeMode = themeMode,
                        onThemeMode = updateThemeMode,
                        serverUrl = serverUrl,
                        connectedUser = currentUser,
                        isConnecting = isConnecting,
                        connectionStatus = connectionStatus,
                        onConnect = connectToMattermost,
                        onDisconnect = disconnectFromMattermost,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatus = updateStatus,
                        onCheckForUpdate = checkForUpdate,
                        modifier = modifier
                    )
                }
            )
          }
        }
        }
        if (showUpdatePrompt && pendingUpdateUri != null) {
            GlassPrompt(
                onDismissRequest = {
                    showUpdatePrompt = false
                    pendingUpdateUri = null
                },
                title = { Text("Доступно обновление") },
                text = {
                    Text(
                        "$pendingUpdateTitle. APK загружен из GitHub Releases. Приложение проверило его подпись и целостность. " +
                            "Для завершения Android откроет системное окно и попросит подтвердить установку. Продолжить?"
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingUpdateUri?.let(installUpdate)
                        showUpdatePrompt = false
                    }) { Text("Установить") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showUpdatePrompt = false
                        pendingUpdateUri = null
                    }) { Text("Позже") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainSection(
    server:String,auth:String?,me:String?,openHit:(ChatItem,String)->Unit,
    userKey:String, createRoom:@Composable ()->Unit,
    contacts: @Composable (Modifier,Dp)->Unit,
    stories: @Composable () -> Unit,
    tabs: List<String>,
    settingsPage: String,
    section: String,
    onSection: (String) -> Unit,
    onChat: (ChatItem) -> Unit,
    chats: List<ChatItem>,
    extras: ChatExtras,
    pinnedChatIds: Set<String>,
    onTogglePinnedChat: (String) -> Unit,
    isDarkTheme: Boolean,
    profileContent: @Composable (Modifier) -> Unit,
    settingsContent: @Composable (Modifier) -> Unit
) {
    val swipeThreshold = with(LocalDensity.current) { 64.dp.toPx() }
    val navSurfaceColor = MaterialTheme.colorScheme.background.copy(alpha = if (isDarkTheme) .72f else .54f)
    val navTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .92f)
    val navSelectedColor = when {
        isDarkTheme -> Color(0xFFB7DDFF)
        MaterialTheme.colorScheme.primary == Emerald -> Color(0xFF00563F)
        else -> Color(0xFF003F91)
    }
    val navSelectionBackground = MaterialTheme.colorScheme.primary.copy(alpha = .12f)
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .waveBackdrop().pointerInput(section, swipeThreshold, tabs) {
                var horizontalDrag = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount -> horizontalDrag += dragAmount },
                    onDragEnd = {
                        if (kotlin.math.abs(horizontalDrag) >= swipeThreshold) {
                            val sections = tabs + if(section == "Настройки") listOf("Настройки") else emptyList()
                            val currentIndex = sections.indexOf(section).coerceAtLeast(0)
                            val nextIndex = (currentIndex + if (horizontalDrag < 0) 1 else -1)
                                .coerceIn(sections.indices)
                            if (nextIndex != currentIndex) onSection(sections[nextIndex])
                        }
                        horizontalDrag = 0f
                    },
                    onDragCancel = { horizontalDrag = 0f }
                )
            },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                modifier=Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal=12.dp,vertical=4.dp).clip(CircleShape).border(glassEdge(),CircleShape),
                windowInsets=WindowInsets(0,0,0,0),
                title = {
                    val title = when(section) {
                        "Чаты" -> "ГК Боливар"
                        "Настройки" -> when(settingsPage) {
                            "notifications" -> "Уведомления"
                            "updates" -> "Обновления"
                            "connection" -> "Подключение"
                            else -> "Оформление"
                        }
                        else -> section
                    }
                    Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = if(MaterialTheme.colorScheme.primary==Emerald) Emerald else MaterialTheme.colorScheme.onSurface)
                },
                actions = { if(section=="Чаты" || section=="Работа") createRoom() },
                navigationIcon = {
                    if (section == "Настройки") IconButton(onClick = { onSection("Профиль") }) {
                        GlassIcon(Icons.AutoMirrored.TwoTone.ArrowBack, "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = panelTint(bar=true))
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    color = navSurfaceColor,
                    contentColor = if (isDarkTheme) Color.White else Color(0xFF4F5963),
                    shadowElevation = 0.dp,
                    border = glassEdge()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val items = listOf(
                            Triple("Чаты", Icons.TwoTone.Forum, ""),
                            Triple("Контакты", Icons.TwoTone.Contacts, ""),
                            Triple("Звонки", Icons.TwoTone.Call, ""),
                            Triple("Работа", androidx.compose.material.icons.Icons.TwoTone.Work, ""),
                            Triple("Профиль", Icons.TwoTone.Person, "")
                        )
                        items.sortedBy { tabs.indexOf(it.first) }.forEach { (label, icon, _) ->
                            val selected = section == label || (section == "Настройки" && label == "Профиль")
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(animateColorAsState(if (selected) navSelectionBackground else Color.Transparent,tween(180),label="tab tint").value)
                                    .clickable { onSection(label) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val total=if(label=="Чаты") chats.sumOf { it.unread.coerceAtLeast(0) } else 0
                                androidx.compose.material3.BadgedBox(badge={
                                    if(total>0) Badge { Text(if(total>99) "99+" else total.toString()) }
                                }) {
                                    GlassIcon(icon,contentDescription=if(total>0) "Чаты, непрочитанных: $total" else label,
                                        tint=if(selected) navSelectedColor else navTextColor,modifier=Modifier.size(23.dp))
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (selected) navSelectedColor else navTextColor,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val sections = tabs + if(section == "Настройки") listOf("Настройки") else emptyList()
                val direction = if (sections.indexOf(targetState) > sections.indexOf(initialState)) 1 else -1
                val slideSpec = tween<IntOffset>(durationMillis = 275, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
                (slideInHorizontally(animationSpec = slideSpec) { it / 10 * direction } + fadeIn(animationSpec = fadeSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { -it / 10 * direction } + fadeOut(animationSpec = fadeSpec))
            },
            label = "main-section-transition"
        ) { targetSection ->
            when (targetSection) {
                "Чаты" -> ChatList(server,auth,me,openHit,stories,Modifier, padding, chats, extras, pinnedChatIds, onChat, onTogglePinnedChat)
                "Контакты" -> contacts(Modifier.padding(top=padding.calculateTopPadding()), padding.calculateBottomPadding())
                "Звонки" -> CallHistory(server,auth,me,chats,padding,onChat)
                "Работа" -> WorkList(Modifier.padding(padding),userKey,chats,onChat)
                "Профиль" -> profileContent(Modifier.padding(padding))
                else -> settingsContent(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    tabs: List<String>, reorder: (List<String>) -> Unit,
    page: String,
    themeMode: AppThemeMode,
    onThemeMode: (AppThemeMode) -> Unit,
    serverUrl: String,
    connectedUser: MattermostUser?,
    isConnecting: Boolean,
    connectionStatus: String,
    onConnect: (String, String, String) -> Unit,
    onDisconnect: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    isCheckingUpdate: Boolean,
    updateStatus: String,
    onCheckForUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var address by remember { mutableStateOf(serverUrl) }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    LaunchedEffect(serverUrl) { address = serverUrl }
    val options = listOf(
        AppThemeMode.SYSTEM to ("Как в системе" to "Автоматически подстраиваться под Android"),
        AppThemeMode.LIGHT to ("Светлое стекло" to "Голубой фон и синие акценты"),
        AppThemeMode.DARK to ("Ночная синь" to "Тёмно-синий фон и белый текст"),
        AppThemeMode.EMERALD to ("Изумруд" to "Зелёные акценты и тёплый фон")
    )

    Column(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        if (page == "appearance") SettingsPanel {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, (mode, labels) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeMode(mode) }
                            .padding(horizontal = 4.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sample = when(mode) {
                            AppThemeMode.LIGHT -> listOf(Color.White, Color(0xFF007AFF))
                            AppThemeMode.DARK -> listOf(Color(0xFF111B2B), Color(0xFF91C7FF))
                            AppThemeMode.EMERALD -> listOf(Color(0xFFD9FDD3),Emerald)
                            AppThemeMode.SYSTEM -> listOf(Color.White,Color(0xFF111B2B))
                        }
                        Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.linearGradient(sample)).border(glassEdge(),CircleShape))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(labels.first, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text(labels.second, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(selected = themeMode == mode, onClick = { onThemeMode(mode) })
                    }
                    if (index < options.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    }
                }
            }
        }

        if (page == "appearance") SettingsPanel {
            Text("Порядок вкладок", fontWeight = FontWeight.SemiBold)
            tabs.forEachIndexed { index, label ->
                androidx.compose.runtime.key(label) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f))
                        listOf(-1,1).forEach { step ->
                            IconButton(enabled = index + step in tabs.indices, onClick = {
                                reorder(tabs.toMutableList().apply { add(index + step, removeAt(index)) })
                            }) {
                                GlassIcon(if(step < 0) Icons.TwoTone.KeyboardArrowUp else Icons.TwoTone.KeyboardArrowDown,
                                    label + if(step < 0) " раньше" else " позже")
                            }
                        }
                    }
                }
            }
        }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channelEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.getNotificationChannel(MESSAGE_NOTIFICATION_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        } else true
        val notificationsEnabled = notificationManager.areNotificationsEnabled() && channelEnabled
        if (page == "notifications") SettingsPanel {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (notificationsEnabled) "Уведомления разрешены" else "Уведомления отключены в Android",
                    fontWeight = FontWeight.Medium,
                    color = if (notificationsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                IncomingSettings()
                Text(if(pushConfigured(context)) "Firebase настроен. Фоновая проверка включена." else "Push пока не подключён. В приложении сообщения приходят сразу, в фоне Android периодически проверяет новые сообщения.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        SettingsActionButton("Запросить разрешение", onRequestNotificationPermission, Modifier.fillMaxWidth(), primary = false)
                    }
                    SettingsActionButton(
                        "Настройки Android",
                        {
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        },
                        Modifier.fillMaxWidth(),
                        primary = false
                    )
                }
            }
        }

        if (page == "updates") SettingsPanel {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                @Suppress("DEPRECATION")
                val version = context.packageManager.getPackageInfo(context.packageName,0).versionName
                Text("Установлена версия $version", fontSize=16.sp, fontWeight=FontWeight.Medium)
                SettingsActionButton(
                    if (isCheckingUpdate) "Проверяем…" else "Проверить обновления",
                    onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    primary = true
                )
                if (updateStatus.isNotBlank()) {
                    Text(updateStatus, fontSize = 14.sp, color = if (updateStatus.contains("заблокировано", true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "При первом обновлении Android может попросить разрешить установку из приложения. Это системная защита; разрешение задаётся один раз.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (page == "connection") SettingsPanel {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (connectedUser != null) {
                    Text("Mattermost подключён", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(serverUrl, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (connectionStatus.isNotBlank()) {
                        Text(connectionStatus, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    SettingsActionButton("Отключить аккаунт", onDisconnect, primary = false)
                } else {
                    Text("Подключите рабочий сервер, чтобы загрузить свои чаты", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Адрес сервера") },
                        placeholder = { Text("https://chat.example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    OutlinedTextField(
                        value = login,
                        onValueChange = { login = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Логин или почта") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Пароль Mattermost") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    SettingsActionButton(
                        if (isConnecting) "Подключаемся…" else "Подключить",
                        {
                            onConnect(address, login, password)
                            password = ""
                        },
                        enabled = !isConnecting && login.isNotBlank() && password.isNotBlank(),
                        primary = true
                    )
                    if (connectionStatus.isNotBlank()) {
                        val isError = connectionStatus.contains("ошиб", true) || connectionStatus.contains("не ", true)
                        Text(connectionStatus, fontSize = 13.sp, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Пароль не сохраняется. Адрес использует защищённое HTTPS-соединение.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingsPanel(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun SettingsActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean
) {
    val background = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val foreground = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        primary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = background
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ConnectionOnboardingScreen(
    serverUrl: String,
    isConnecting: Boolean,
    connectionStatus: String,
    onConnect: (String, String, String) -> Unit
) {
    var address by remember { mutableStateOf(serverUrl) }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    LaunchedEffect(serverUrl) { address = serverUrl }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                GlassIcon(Icons.TwoTone.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("ГК Боливар", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text("Подключитесь к рабочему Mattermost", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(26.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Адрес сервера") },
                    placeholder = { Text("https://chat.example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                OutlinedTextField(
                    value = login,
                    onValueChange = { login = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Логин или почта") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Пароль Mattermost") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                if (connectionStatus.isNotBlank()) {
                    val isError = connectionStatus.contains("ошиб", true) || connectionStatus.contains("не ", true)
                    Text(
                        connectionStatus,
                        fontSize = 13.sp,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                SettingsActionButton(
                    if (isConnecting) "Подключаемся…" else "Подключиться",
                    {
                        onConnect(address, login, password)
                        password = ""
                    },
                    enabled = !isConnecting && address.isNotBlank() && login.isNotBlank() && password.isNotBlank(),
                    primary = true
                )
                Text(
                    "Пароль нужен только для входа. Приложение сохраняет защищённый токен сеанса.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatList(
    server:String,auth:String?,me:String?,openHit:(ChatItem,String)->Unit,
    stories: @Composable () -> Unit,
    modifier: Modifier,
    insets: PaddingValues,
    chats: List<ChatItem>,
    extras: ChatExtras,
    pinnedChatIds: Set<String>,
    onChat: (ChatItem) -> Unit,
    onTogglePinned: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Все") }
    val ctx=LocalContext.current
    val scope=androidx.compose.runtime.rememberCoroutineScope()
    val shelf=remember(server,me){Shelf(ctx,"$server/$me")}
    var folder by remember { mutableStateOf("") }
    var editor by remember { mutableStateOf(false) }
    var global by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }
    if(editor) FolderDialog(shelf,folder,chats){folder=it;filter="Все";editor=false}
    if(global && auth!=null) GlobalSearch(server,auth,chats,search,{c,id->global=false;openHit(c,id)},{global=false})
    val filtered = chats.withIndex().filter { (_, chat) ->
        ((filter=="Архив") == (chat.id in shelf.archived)) &&
        (folder.isBlank() || chat.id in shelf.groups[folder].orEmpty()) &&
        (filter == "Все" || filter=="Архив" || (filter == "Каналы") == chat.isChannel) && chat.name.contains(search, ignoreCase = true)
    }.sortedWith(
        compareByDescending<IndexedValue<ChatItem>> { it.value.id in pinnedChatIds }
            .thenByDescending { it.value.lastActivityAt }
            .thenBy { it.index }
    ).map { it.value }

    val top = insets.calculateTopPadding()
    val bottom = insets.calculateBottomPadding()
    LazyColumn(modifier.fillMaxSize().scrollEdges(top,bottom), contentPadding = PaddingValues(top=top,bottom=bottom+12.dp)) {
        item(key="stories") { stories() }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                shape = RoundedCornerShape(22.dp), border = glassEdge(),
                color = panelTint(bar=true)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIcon(Icons.TwoTone.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        decorationBox = { inner ->
                            Box {
                                if (search.isEmpty()) Text("Поиск чатов", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                inner()
                            }
                        }
                    )
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=10.dp)) {
                TextButton(enabled=auth!=null,onClick={global=true}) {Text("Поиск по сообщениям")}
                TextButton(enabled=auth!=null && me!=null && !opening,onClick={
                    opening=true
                    scope.launch {
                        try {
                            val id=withContext(Dispatchers.IO){MattermostApi(server).directChannel(requireNotNull(me),requireNotNull(me),requireNotNull(auth))}
                            onChat(ChatItem(id,"Избранное","","",initials="★",channelId=id))
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(_:Exception){android.widget.Toast.makeText(ctx,"Не удалось открыть Избранное",1).show()}
                        finally {opening=false}
                    }
                }){Text("★ Избранное")}
                TextButton(onClick={editor=true}){Text(if(folder.isEmpty()) "+ Папка" else "Изменить папку")}
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                val standard=listOf("Все","Личные","Каналы","Архив")
                (standard+shelf.groups.keys.sorted()).forEachIndexed { index,label ->
                    val custom=index>=standard.size
                    val active = if(custom) folder==label else folder.isEmpty() && filter==label
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable { folder=if(custom) label else "";filter=if(custom) "Все" else label },
                        shape = CircleShape,
                        border = glassEdge(), color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha=.55f)
                    ) {
                        val count=if(custom) chats.sumOf { if(it.id in shelf.groups[label].orEmpty() && it.id !in shelf.archived) it.unread else 0 } else 0
                        Text(if(count>0) "$label · $count" else label, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, fontSize = 14.sp)
                    }
                }
            }
        }
        itemsIndexed(filtered, key = { _, chat -> chat.id }) { index, chat ->
            Column {
                ChatRow(
                    chat = chat,
                    extras = extras, pinned = chat.id in pinnedChatIds,
                    onClick = { onChat(chat) },
                    archived=chat.id in shelf.archived, archive={shelf.archive(chat.id)},
                    onTogglePinned = { onTogglePinned(chat.id) }
                )
                if (index < filtered.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 83.dp, end = 18.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatRow(archived:Boolean,archive:()->Unit,chat: ChatItem, extras: ChatExtras, pinned: Boolean, onClick: () -> Unit, onTogglePinned: () -> Unit) {
    var menuExpanded by remember(chat.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface.copy(alpha=.53f)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Avatar(chat.initials, size = 52, color = if (chat.isChannel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, foreground = if (chat.isChannel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
            val dot=when(extras.status(chat)) {
                "online" -> Color(0xFF18B667)
                "away" -> Color(0xFFECA628)
                "dnd" -> Color(0xFFD84343)
                "offline" -> Color(0xFF8794A5)
                else -> null
            }
            if(dot!=null) Box(Modifier.align(Alignment.BottomEnd).size(15.dp).background(dot,CircleShape).border(2.dp,MaterialTheme.colorScheme.surface,CircleShape))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chat.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (pinned) Text("📌", fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
                if (chat.time.isNotBlank()) Text(chat.time, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val typing=extras.typing.containsKey(chat.id)
                val unsent=extras.drafts[chat.id]?.takeIf { it.isNotBlank() }
                Text(if(typing) "Печатает…" else if(unsent!=null) "Черновик: $unsent" else chat.preview.displayEmoji(), fontSize = 15.sp, color = if(typing || unsent!=null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (chat.unread > 0) {
                    Spacer(Modifier.width(8.dp))
                    Badge(containerColor = MaterialTheme.colorScheme.primary) { Text(chat.unread.toString(), color = MaterialTheme.colorScheme.onPrimary) }
                }
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                GlassIcon(Icons.TwoTone.MoreVert, "Действия с чатом", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            GlassMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = {Text(if(archived) "Вернуть из архива" else "В архив")},onClick={menuExpanded=false;archive()})
                DropdownMenuItem(
                    text = { Text(if (pinned) "Открепить чат" else "Закрепить чат") },
                    onClick = {
                        menuExpanded = false
                        onTogglePinned()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ConversationScreen(
    locate:String, located:()->Unit,
    activeChat: Boolean,
    chat: ChatItem,
    messages: MutableList<MessageItem>,
    cache: ChatCache?, refresh: Long, extras: ChatExtras,
    onBack: () -> Unit,
    serverUrl: String,
    sessionToken: String?,
    currentUserId: String?,
    targets: List<ChatItem>,
    onForwarded: (ChatItem, MessageItem) -> Unit,
    onLastChanged: (MessageItem?) -> Unit,
    onMessageSent: (MessageItem) -> Unit
) {
    val draft = extras.drafts[chat.id].orEmpty()
    var isLoadingMessages by remember(chat.id) { mutableStateOf(chat.channelId != null && messages.isEmpty()) }
    var isSending by remember { mutableStateOf(false) }
    var messageError by remember(chat.id) { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isUploadingVoice by remember { mutableStateOf(false) }
    var uploadStatus by remember { mutableStateOf("") }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableStateOf(0) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val messageListState = rememberLazyListState()
    val wallKey = "$serverUrl|$currentUserId|${chat.id}"
    var choosingWall by remember(wallKey) { mutableStateOf(false) }
    val backdrop = chatWallpaper(wallKey, choosingWall) { choosingWall = false }

    val queueVersion by queueRevision.collectAsState()
    var waiting by remember(chat.id) { mutableStateOf(emptyList<PendingPost>()) }
    var toolsMenu by remember { mutableStateOf("") }
    var pinsChanged by remember { mutableStateOf(0) }
    val screenScope=androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(cache,queueVersion,chat.id) {
        waiting=withContext(Dispatchers.IO) { runCatching {cache?.queue().orEmpty().filter { it.channel==chat.channelId }}.getOrDefault(emptyList()) }
    }
    var panel by remember(chat.id){mutableStateOf("")}
    var sourceId by remember(chat.id){mutableStateOf("")}
    val prefs=remember{context.getSharedPreferences("message-font",0)}
    var sizeSp by remember{mutableStateOf(prefs.getInt("size",16))}
    var marked by remember(chat.id){mutableStateOf(emptySet<String>())}
    val batch=if(marked.isEmpty()) emptyList() else messages.filter{it.postId in marked}
    val byId by remember(chat.id) { androidx.compose.runtime.derivedStateOf { messages.associateBy { it.postId } } }
    var voiceId by remember(chat.id){ mutableStateOf("") }
    var removing by remember(chat.id){ mutableStateOf(emptySet<String>()) }
    fun jumpTo(id:String){
        val index=messages.indexOfFirst{it.postId==id}
        if(index<0){sourceId=id;panel="media"}
        else screenScope.launch {messageListState.animateScrollToItem(index+1)}
    }
    if(panel=="media" && sessionToken!=null && chat.channelId!=null)
        ArchiveMedia(serverUrl,sessionToken,chat.channelId,currentUserId.orEmpty(),sourceId,chat.name){panel=""}
    if (panel == "font") ChatFontSheet(
        size = sizeSp,
        change = { sizeSp = it },
        cancel = { sizeSp = prefs.getInt("size", 16); panel = "" },
        save = { prefs.edit().putInt("size", sizeSp).apply(); panel = "" }
    )
    if(toolsMenu.isNotBlank() && sessionToken!=null && chat.channelId!=null) {
        ChatTools(toolsMenu,serverUrl,sessionToken,chat.channelId,messages,
            change={toolsMenu=it},wall={choosingWall=true},
            jump={ id ->
                jumpTo(id)
            },pinsChanged={pinsChanged++})
    }

    var reply by remember(chat.id) { mutableStateOf<MessageItem?>(null) }
    var selected by remember(chat.id) { mutableStateOf<MessageItem?>(null) }
    var mode by remember(chat.id) { mutableStateOf("menu") }
    var busy by remember(chat.id) { mutableStateOf(false) }
    val threshold = with(LocalDensity.current) { 54.dp.toPx() }
    fun choose(item: MessageItem, action: String) {
        if(item.postId.isNotBlank() && !busy) {
            mode = action
            selected = item
        }
    }
    fun runAction(work: (MattermostApi,String) -> (() -> Unit)) {
        val token = sessionToken ?: return
        if(busy) return
        busy = true
        selected = null
        messageError = ""
        networkExecutor.execute {
            val result = runCatching { work(MattermostApi(serverUrl),token) }
            mainThreadHandler.post {
                busy = false
                result.onSuccess { it() }.onFailure { messageError = it.message ?: "Не удалось выполнить действие" }
            }
        }
    }
    fun modify(item: MessageItem, change: (MessageItem) -> MessageItem?) {
        val index = messages.indexOfFirst { it.postId == item.postId }
        if(index < 0) return
        val last = index == messages.lastIndex
        val updated = change(messages[index])
        if(updated == null) {
            removing=removing+item.postId
            screenScope.launch(start=kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                try {delay(355)} finally {
                    messages.removeAll { it.postId==item.postId }
                    removing=removing-item.postId
                    if(last) onLastChanged(messages.lastOrNull())
                }
            }
        } else messages[index] = updated
        if(reply?.postId == item.postId) reply = updated
        if(last && updated != null && updated.text != item.text) onLastChanged(messages.lastOrNull())
    }
    fun react(item: MessageItem, emoji: String) {
        val user = currentUserId ?: return
        val remove = user in item.reactions[emoji].orEmpty()
        runAction { api, token ->
            api.react(item.postId,user,emoji,remove,token)
            return@runAction {
                modify(item) { old ->
                    val all = old.reactions.toMutableMap()
                    val group = all[emoji].orEmpty()
                    val next = if(remove) group-user else group+user
                    if(next.isEmpty()) all.remove(emoji) else all[emoji]=next
                    old.copy(reactions=all)
                }
            }
        }
    }
    if(marked.isNotEmpty()) androidx.activity.compose.BackHandler(enabled=selected==null && panel.isBlank()){marked=emptySet()}
    if(panel=="deleteMany") GlassPrompt(onDismissRequest={panel=""},title={Text("Удалить сообщений: "+batch.size+"?")},
        text={Text("Сообщения будут удалены для всех участников.")},
        dismissButton={TextButton(onClick={panel=""}){Text("Отмена")}},
        confirmButton={TextButton(enabled=batch.isNotEmpty() && batch.all{it.mine},onClick={
            panel=""
            runAction { api,token ->
                val done=batch.filter { runCatching {api.deleteMessage(it.postId,token)}.isSuccess }
                return@runAction {
                    done.forEach {modify(it){null}}
                    marked=(batch-done.toSet()).map{it.postId}.toSet()
                    if(marked.isNotEmpty()) messageError="Не удалено: "+marked.size
                }
            }
        }){Text("Удалить")}})
    if((panel=="send" || panel=="poll") && chat.channelId!=null && cache!=null)
        SendDialog(panel=="poll",draft,{panel=""}) { text,due,quiet ->
            val quoted=reply
            panel=""
            isSending=true
            screenScope.launch {
                try {
                    withContext(Dispatchers.IO){queuePost(context,cache,chat.channelId,text,quoted,due=due,quiet=quiet)}
                    if(extras.drafts[chat.id]==draft)extras.change(chat.id,"")
                    if(reply==quoted)reply=null
                } catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){messageError="Не удалось поставить сообщение в очередь"}
                finally{isSending=false}
            }
        }
    selected?.let { item ->
        var value by remember(item.postId) { mutableStateOf(item.text) }
        var query by remember(item.postId) { mutableStateOf("") }
        var destination by remember(item.postId) { mutableStateOf<ChatItem?>(null) }
        val close: () -> Unit = { selected = null }
        if (mode == "menu") {
            val colors = MaterialTheme.colorScheme
            androidx.compose.material3.ModalBottomSheet(scrimColor=panelScrim,
                onDismissRequest = close,
                containerColor = panelTint(),
                contentColor = colors.onSurface,
                shape = sheetCorners
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=8.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(item.summary(),Modifier.weight(1f).padding(start=12.dp),fontSize=15.sp,
                            color=colors.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
                        IconButton(onClick=close) { GlassIcon(Icons.TwoTone.Close,"Закрыть") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(shape=RoundedCornerShape(22.dp),color=colors.surfaceVariant.copy(alpha=.78f),
                        contentColor=colors.onSurface,border=glassEdge()) {
                        Column {
                            val actions = listOf(
                                Triple("reply","Ответить",Icons.AutoMirrored.TwoTone.Reply),
                                Triple("pin",if(item.pinned) "Открепить" else "Закрепить",Icons.TwoTone.PushPin),
                                Triple("copy","Копировать",Icons.TwoTone.ContentCopy),
                                Triple("select","Выделить",Icons.TwoTone.CheckCircle),
                                Triple("save","В избранное",Icons.TwoTone.Star),
                                Triple("forward","Переслать",Icons.AutoMirrored.TwoTone.Forward),
                                Triple("edit","Изменить",Icons.TwoTone.Edit),
                                Triple("delete","Удалить",Icons.TwoTone.Delete)
                            ).filter { (key,_,_) -> when(key) {
                                "copy" -> item.text.isNotBlank() && item.audioFileId==null
                                "edit" -> item.mine && item.text.isNotBlank() && item.audioFileId==null
                                "delete" -> item.mine
                                else -> true
                            } }
                            actions.forEachIndexed { index,(key,label,icon) ->
                                if(index>0) HorizontalDivider(Modifier.padding(start=60.dp,end=16.dp),color=colors.onSurface.copy(alpha=.10f))
                                Row(Modifier.fillMaxWidth().clickable {
                                    when(key) {
                                        "copy" -> {
                                            context.getSystemService(android.content.ClipboardManager::class.java)
                                                .setPrimaryClip(android.content.ClipData.newPlainText("Сообщение",item.text))
                                            if(Build.VERSION.SDK_INT<33) android.widget.Toast.makeText(context,"Скопировано",android.widget.Toast.LENGTH_SHORT).show()
                                            close()
                                        }
                                        "pin" -> runAction { api,token ->
                                            api.setPinned(item.postId,!item.pinned,token)
                                            return@runAction { modify(item) { it.copy(pinned=!item.pinned) }; pinsChanged++ }
                                        }
                                        "select" -> {marked=setOf(item.postId);close()}
                                        "save" -> runAction {api,token->
                                            val uid=requireNotNull(currentUserId)
                                            val id=api.directChannel(uid,uid,token)
                                            val sent=api.forwardMessage(item,id,token)
                                            return@runAction {
                                                onForwarded(ChatItem(id,"Избранное","","",initials="★",channelId=id),sent)
                                                android.widget.Toast.makeText(context,"Сохранено в Избранном",0).show()
                                            }
                                        }
                                        "reply" -> { reply=item; close() }
                                        else -> mode=key
                                    }
                                }.padding(horizontal=18.dp,vertical=16.dp), verticalAlignment=Alignment.CenterVertically) {
                                    GlassIcon(icon,null,tint=if(key=="delete") colors.error else colors.primary)
                                    Text(label,Modifier.padding(start=18.dp),fontSize=17.sp,color=if(key=="delete") colors.error else colors.onSurface)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        } else if(mode=="forward") {
            val colors=MaterialTheme.colorScheme
            val sheet=androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded=true)
            androidx.compose.material3.ModalBottomSheet(scrimColor=panelScrim,
                onDismissRequest=close,sheetState=sheet,
                containerColor=panelTint(),contentColor=colors.onSurface,
                shape=sheetCorners
            ) {
                Column(Modifier.fillMaxWidth().imePadding().padding(horizontal=16.dp,vertical=8.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("Переслать",Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.Bold)
                        IconButton(onClick=close) { GlassIcon(Icons.TwoTone.Close,"Закрыть") }
                    }
                    Surface(shape=RoundedCornerShape(18.dp),color=colors.secondaryContainer,border=glassEdge()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                            GlassIcon(Icons.AutoMirrored.TwoTone.Forward,null,tint=colors.primary)
                            Text(item.summary(),Modifier.padding(start=10.dp),maxLines=2,overflow=TextOverflow.Ellipsis,color=colors.onSurface)
                        }
                    }
                    val target=destination
                    if(target==null) {
                        Row(Modifier.fillMaxWidth().clip(CircleShape).background(colors.surfaceVariant).border(glassEdge(),CircleShape).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically) {
                            GlassIcon(Icons.TwoTone.Search,null,tint=colors.onSurfaceVariant)
                            BasicTextField(value=query,onValueChange={query=it},singleLine=true,
                                modifier=Modifier.weight(1f).padding(12.dp),cursorBrush=androidx.compose.ui.graphics.SolidColor(colors.primary),
                                textStyle=MaterialTheme.typography.bodyLarge.copy(color=colors.onSurface),
                                decorationBox={inner -> Box { if(query.isEmpty()) Text("Поиск чатов",color=colors.onSurfaceVariant); inner() } })
                            if(query.isNotEmpty()) IconButton(onClick={query=""}) { GlassIcon(Icons.TwoTone.Close,"Очистить") }
                        }
                    }
                    val matches=if(target!=null) listOf(target) else targets.filter { it.channelId!=null && it.id!=chat.id && it.name.contains(query.trim(),true) }.sortedByDescending { it.lastActivityAt }
                    LazyColumn(Modifier.fillMaxWidth().weight(1f,fill=false).clip(RoundedCornerShape(22.dp)).background(colors.surfaceVariant.copy(alpha=.55f))) {
                        if(matches.isEmpty()) this.item { Text("Нет подходящих чатов",Modifier.padding(18.dp)) }
                        items(matches,key={it.id}) { choice ->
                            Row(Modifier.fillMaxWidth().clickable { destination=if(target==null) choice else null; keyboardController?.hide() }.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                Avatar(choice.initials,44,colors.secondaryContainer,colors.primary)
                                Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                                    Text(choice.name,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                                    Text(if(target!=null) "Изменить получателя" else if(choice.isChannel) "Канал" else "Чат",color=colors.onSurfaceVariant,fontSize=13.sp)
                                }
                                GlassIcon(Icons.TwoTone.ChevronRight,null,tint=colors.primary)
                            }
                        }
                    }
                    if(target!=null) {
                        androidx.compose.material3.Button(modifier=Modifier.fillMaxWidth().height(52.dp),onClick={  runAction { api,token ->
                            val source=batch.ifEmpty{listOf(item)}
                            val sent=source.mapNotNull { msg -> runCatching { msg to api.forwardMessage(msg,requireNotNull(target.channelId),token) }.getOrNull() }
                            return@runAction {
                                sent.forEach {onForwarded(target,it.second)}
                                marked=source.map{it.postId}.toSet()-sent.map{it.first.postId}.toSet()
                                android.widget.Toast.makeText(context,"Переслано: "+sent.size+" из "+source.size+" · "+target.name,1).show()
                            }
                        }  }) {
                            GlassIcon(Icons.AutoMirrored.TwoTone.Send,null)
                            Text("Переслать",Modifier.padding(start=10.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        } else if(mode != "reactions") GlassPrompt(
            onDismissRequest = close,
            title = { Text(when(mode) {
                "edit" -> "Изменить сообщение"
                "delete" -> "Удалить сообщение?"
                else -> "Переслать в чат"
            }) },
            text = {
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(mode!="edit") Text(item.summary(),maxLines=3,overflow=TextOverflow.Ellipsis)
                    when(mode) {
                        "edit" -> MessageInput(value, Modifier.fillMaxWidth().padding(8.dp), 6, sizeSp) { value = it }
                        "delete" -> Text("Сообщение будет удалено для всех участников.")
                    }
                }
            },
            dismissButton = { TextButton(onClick=close) { Text("Отмена") } },
            confirmButton = {
                when(mode) {
                    "delete" -> TextButton(onClick={ runAction { api,token ->
                        api.deleteMessage(item.postId,token)
                        return@runAction { modify(item) { null } }
                    } }) { Text("Удалить",color=MaterialTheme.colorScheme.error) }
                    "edit" -> TextButton(enabled=value.isNotBlank() && value.trim()!=item.text,onClick={
                        val text=value.trim()
                        runAction { api,token ->
                            val saved=api.editMessage(item.postId,text,token)
                            return@runAction { modify(item) { it.copy(text=saved,edited=true) } }
                        }
                    }) { Text("Сохранить") }
                    else -> Unit
                }
            }
        )
    }

    val startVoiceRecording: () -> Unit = {
        if (chat.channelId == null || sessionToken == null) {
            messageError = "Для голосовых сообщений сначала подключитесь к Mattermost"
        } else {
            keyboardController?.hide()
            focusManager.clearFocus()
            runCatching {
                val file = File(context.cacheDir, "voice-${System.currentTimeMillis()}.m4a")
                @Suppress("DEPRECATION")
                val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
                recorder.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(96_000)
                    setAudioSamplingRate(44_100)
                    setOutputFile(file.absolutePath)
                    prepare()
                    start()
                }
                recordingFile = file
                mediaRecorder = recorder
                recordingSeconds = 0
                messageError = ""
                isRecording = true
            }.onFailure { error -> messageError = error.message ?: "Не удалось начать запись" }
        }
    }
    val recordPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        messageError = if (result.values.all { it }) "Для записи снова удерживайте кнопку" else "Для записи нужны разрешения на микрофон и, для видео, камеру"
    }
    val uploadAttachments: (List<Uri>) -> Unit = { selectedUris ->
        val replyingTo = reply
        val channelId = chat.channelId
        val token = sessionToken
        if (channelId == null || token == null) {
            messageError = "Для отправки файлов сначала подключитесь к Mattermost"
        } else if (selectedUris.size > 5) {
            messageError = "Можно прикрепить не больше 5 файлов к одному сообщению"
        } else if (selectedUris.isNotEmpty() && !isUploadingVoice) {
            isUploadingVoice = true
            uploadStatus = "Отправляем вложения…"
            messageError = ""
            networkExecutor.execute {
                runCatching {
                    queuePost(context,requireNotNull(cache),channelId,"",replyingTo,selectedUris)
                }.onSuccess {
                    mainThreadHandler.post {
                        if(reply == replyingTo) reply = null
                        isUploadingVoice = false
                        uploadStatus = ""
                        messageError = ""
                    }
                }.onFailure { error ->
                    mainThreadHandler.post {
                        isUploadingVoice = false
                        uploadStatus = ""
                        messageError = error.message ?: "Не удалось отправить вложение"
                    }
                }
            }
        }
    }
    var previews by remember(chat.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var capture by androidx.compose.runtime.saveable.rememberSaveable(chat.id) { mutableStateOf<Uri?>(null) }
    val photoCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if(ok) capture?.let { previews = (previews + it).take(5); showAttachmentMenu = true }
        capture = null
    }
    val photoPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if(allowed) capture?.let { photoCamera.launch(it) }
        else { capture=null; messageError="Для фото нужен доступ к камере" }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if(uris.isNotEmpty()) {
            val photos = (previews + uris).distinct()
            if(photos.size <= 5) previews = photos
            else android.widget.Toast.makeText(context,"Выберите до пяти фото",android.widget.Toast.LENGTH_SHORT).show()
            showAttachmentMenu = true
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uploadAttachments(uris)
    }
    val cancelVoiceRecording: () -> Unit = {
        runCatching { mediaRecorder?.stop() }
        mediaRecorder?.release()
        mediaRecorder = null
        recordingFile?.delete()
        recordingFile = null
        isRecording = false
        recordingSeconds = 0
    }
    val sendVoiceRecording: () -> Unit = {
        val replyingTo = reply
        val file = recordingFile
        val recorder = mediaRecorder
        mediaRecorder = null
        isRecording = false
        if (file != null && recorder != null) {
            val stopped = runCatching { recorder.stop() }
            recorder.release()
            if (stopped.isFailure || file.length() == 0L) {
                file.delete()
                recordingFile = null
                messageError = "Запись слишком короткая — попробуйте ещё раз"
            } else {
                val channelId = chat.channelId
                val token = sessionToken
                if (channelId != null && token != null) {
                    isUploadingVoice = true
                    uploadStatus = "Отправляем голосовое…"
                    messageError = "Отправляем голосовое сообщение…"
                    networkExecutor.execute {
                        runCatching {
                            queuePost(context,requireNotNull(cache),channelId,"Голосовое сообщение",replyingTo,voice=file)
                        }.onSuccess {
                            mainThreadHandler.post {
                                if(reply == replyingTo) reply = null
                                recordingFile = null
                                isUploadingVoice = false
                                recordingSeconds = 0
                                uploadStatus = ""
                                messageError = ""
                            }
                            file.delete()
                        }.onFailure { error ->
                            mainThreadHandler.post {
                                isUploadingVoice = false
                                uploadStatus = ""
                                messageError = error.message ?: "Не удалось отправить голосовое сообщение"
                                recordingFile = null
                            }
                            file.delete()
                        }
                    }
                }
            }
        }
    }

    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var movie by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<RoundCapture?>(null) }
    var finishing by remember { mutableStateOf(false) }
    fun finishCapture(send:Boolean) {
        locked=false
        val active=camera
        if(active!=null) {
            if(finishing && send) return
            finishing=active.stop(send)
            if(!send || !finishing) {
                camera=null
                isRecording=false
                if(send) messageError="Камера ещё не готова. Удерживайте чуть дольше"
            }
        } else if(isRecording) {
            if(send) sendVoiceRecording() else cancelVoiceRecording()
        }
    }
    fun startCapture():Boolean {
        if(isUploadingVoice || isSending || isRecording || chat.channelId==null || sessionToken==null) return false
        val permissions=if(movie) arrayOf(Manifest.permission.RECORD_AUDIO,Manifest.permission.CAMERA) else arrayOf(Manifest.permission.RECORD_AUDIO)
        if(permissions.any { ContextCompat.checkSelfPermission(context,it)!=PackageManager.PERMISSION_GRANTED }) {
            recordPermissions.launch(permissions)
            return false
        }
        locked=false
        messageError=""
        showEmojiPicker=false
        if(!movie) startVoiceRecording()
        else {
            keyboardController?.hide()
            focusManager.clearFocus()
            val active=RoundCapture(context,owner)
            camera=active
            recordingSeconds=0
            isRecording=true
            active.start { file ->
                if(camera===active) {
                    camera=null
                    finishing=false
                    isRecording=false
                    locked=false
                    if(file==null) messageError="Слишком короткая запись или фронтальная камера недоступна"
                    else uploadAttachments(listOf(FileProvider.getUriForFile(context,context.packageName+".files",file)))
                } else file?.delete()
            }
        }
        return isRecording
    }
    DisposableEffect(owner,chat.id) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _, event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_PAUSE) finishCapture(false)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); finishCapture(false) }
    }
    androidx.activity.compose.BackHandler(enabled=isRecording) { finishCapture(false) }
    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000)
            if (isRecording) recordingSeconds++
        }
    }

    var cacheReady by remember(chat.id) { mutableStateOf(false) }
    LaunchedEffect(chat.id,cache) {
        if(messages.isEmpty()) {
            val cached=withContext(Dispatchers.IO) { cache?.loadMessages(chat.id).orEmpty() }
            if(messages.isEmpty() && cached.isNotEmpty()) {
                messages.addAll(cached)
                isLoadingMessages=false
            }
        }
        cacheReady=true
        snapshotFlow { messages.toList() to isLoadingMessages }.collectLatest { (items,loading) ->
            if(!loading && (items.isNotEmpty() || messageError.isEmpty())) withContext(Dispatchers.IO) { cache?.saveMessages(chat.id,items) }
        }
    }
    LaunchedEffect(chat.id, sessionToken,refresh,cacheReady,queueVersion,pinsChanged) {
        if(!cacheReady) return@LaunchedEffect
        val channelId = chat.channelId ?: return@LaunchedEffect
        val token = sessionToken ?: return@LaunchedEffect
        val userId = currentUserId ?: return@LaunchedEffect
        val before=messages.toList()
        val result=withContext(Dispatchers.IO) {
            runCatching { MattermostApi(serverUrl).posts(channelId,userId,token,trackReadStatus = !chat.isChannel) }
        }
        result.onSuccess { loaded ->
            val current = messages.toList()
            if (current == before || (current.size == before.size && current.indices.all { i ->
                    current[i].copy(read = before[i].read) == before[i]
                })) {
                val merged = if (chat.isChannel) loaded else mergeReadMarks(loaded, current, userId)
                if (current != merged) { messages.clear(); messages.addAll(merged) }
            }
            if(messageError.startsWith("Нет связи")) messageError=""
        }.onFailure { error ->
            if(error is SessionExpired) messageError="Сеанс истёк. Войдите заново"
            else messageError="Нет связи. Повторяем подключение…"
        }
        isLoadingMessages=false
    }
    // Follow the bottom only if it was visible before the IME or composer resized.
    val bottomSlack = with(LocalDensity.current) { 12.dp.roundToPx() }
    LaunchedEffect(messageListState, chat.id, bottomSlack, isLoadingMessages) {
        if (isLoadingMessages) return@LaunchedEffect
        var previousHeight = 0
        var pinned = false
        snapshotFlow {
            val info = messageListState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            val atBottom = last != null && last.index == info.totalItemsCount - 1 &&
                last.offset + last.size <= info.viewportEndOffset - info.afterContentPadding + bottomSlack
            Triple(info.viewportSize.height - info.afterContentPadding, atBottom, messageListState.isScrollInProgress)
        }.collect { (height, atBottom, scrolling) ->
            val follow = height > 0 && height < previousHeight && pinned && !scrolling
            previousHeight = height
            pinned = atBottom
            if (follow && !atBottom && !messageListState.isScrollInProgress) {
                // A user drag can cancel this scroll without cancelling the observer.
                launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                    messageListState.scrollBy(1_000_000f)
                }
                pinned = !messageListState.canScrollForward
            }
        }
    }
    var opened by remember(chat.id) { mutableStateOf(false) }
    LaunchedEffect(chat.id, isLoadingMessages, messages.lastOrNull()?.postId) {
        if (!isLoadingMessages && messages.isNotEmpty()) {
            // Open and update directly at the newest message; animating from item 0
            // makes the conversation appear to jump through the entire history.
            val nearEnd=(messageListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0)>=messages.size-2
            if (!opened || (!nearEnd && messages.last().mine)) messageListState.scrollToItem(messages.size)
            else if (nearEnd) messageListState.animateScrollToItem(messages.size)
            opened=true
        }
    }
    LaunchedEffect(chat.id, sessionToken, currentUserId) {
        val channelId = chat.channelId ?: return@LaunchedEffect
        if (chat.isChannel) return@LaunchedEffect
        val token = sessionToken ?: return@LaunchedEffect
        val userId = currentUserId ?: return@LaunchedEffect
        while (true) {
            delay(5_000)
            if (messages.none { it.mine && !it.read && it.createdAt > 0L }) continue
            val lastViewedAt = withContext(Dispatchers.IO) {
                MattermostApi(serverUrl).otherMembersLastViewedAt(channelId, userId, token)
            }
            if (lastViewedAt > 0L) {
                messages.indices.forEach { index ->
                    val message = messages[index]
                    if (message.mine && !message.read && message.createdAt > 0L && message.createdAt <= lastViewedAt) {
                        messages[index] = message.copy(read = true)
                    }
                }
            }
        }
    }
    LaunchedEffect(locate,opened,isLoadingMessages) {
        if(locate.isNotBlank() && !isLoadingMessages && (opened || messages.isEmpty())) {
            delay(300); jumpTo(locate);located()
        }
    }
    if (showAttachmentMenu) {
        val dismiss = { showAttachmentMenu = false; previews = emptyList<Uri>() }
        androidx.compose.material3.ModalBottomSheet(scrimColor=panelScrim,
            onDismissRequest = dismiss,
            containerColor = panelTint(),
            shape = sheetCorners
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Вложения",Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.Bold)
                    IconButton(onClick=dismiss) { GlassIcon(Icons.TwoTone.Close,"Закрыть") }
                }
                previews.chunked(3).forEach { group ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        group.forEach { uri ->
                            var preview by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
                            LaunchedEffect(uri) {
                                preview = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds=true }
                                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) }
                                        opts.inJustDecodeBounds=false
                                        opts.inSampleSize=(maxOf(opts.outWidth,opts.outHeight)/320).coerceAtLeast(1)
                                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts)?.asImageBitmap() }
                                    }.getOrNull()
                                }
                            }
                            Box(Modifier.weight(1f).height(104.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.secondaryContainer)) {
                                preview?.let { Image(it,"Фото",Modifier.fillMaxSize(),contentScale=ContentScale.Crop) }
                                IconButton(onClick={previews=previews-uri},modifier=Modifier.align(Alignment.TopEnd)) {
                                    GlassIcon(Icons.TwoTone.Close,"Убрать фото",Modifier.background(Color.Black.copy(alpha=.55f),CircleShape).padding(3.dp),tint=Color.White)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                    listOf(Triple("Камера",Icons.TwoTone.PhotoCamera,Color(0xFF178776)),Triple("Фото",Icons.TwoTone.InsertPhoto,Color(0xFF0076EE)),Triple("Файл",Icons.TwoTone.InsertDriveFile,Color(0xFF7950D7))).forEachIndexed { index,(label,icon,tint) ->
                        if(index>=2 && previews.isNotEmpty() || index!=2 && previews.size==5) return@forEachIndexed
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable {
                            runCatching {
                                when(index) {
                                    0 -> {
                                        val dir = File(context.cacheDir,"shared-attachments").apply { mkdirs() }
                                        val uri = FileProvider.getUriForFile(context,context.packageName+".files",File.createTempFile("photo_",".jpg",dir))
                                        capture=uri
                                        if(ContextCompat.checkSelfPermission(context,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
                                            photoCamera.launch(uri)
                                        else photoPermission.launch(Manifest.permission.CAMERA)
                                    }
                                    1 -> photoPicker.launch("image/*")
                                    else -> { dismiss(); documentPicker.launch(arrayOf("*/*")) }
                                }
                            }.onFailure { android.widget.Toast.makeText(context,"Не удалось открыть: "+label,android.widget.Toast.LENGTH_SHORT).show() }
                        }.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            GlassIcon(icon,null,Modifier.size(58.dp).background(Brush.verticalGradient(listOf(tint.copy(alpha=.72f),tint)),CircleShape).border(glassEdge(),CircleShape).padding(15.dp),tint=Color.White)
                            Spacer(Modifier.height(6.dp))
                            Text(label,fontSize=14.sp)
                        }
                    }
                }
                if(previews.isNotEmpty()) androidx.compose.material3.Button(onClick={ uploadAttachments(previews); dismiss() },modifier=Modifier.fillMaxWidth()) { Text("Отправить фото ("+previews.size+")") }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize().then(backdrop).imePadding(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal=12.dp, vertical=3.dp).height(50.dp).clip(CircleShape).border(glassEdge(),CircleShape),
                expandedHeight = 50.dp,
                windowInsets = WindowInsets(0,0,0,0),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(chat.initials, size = 32, color = MaterialTheme.colorScheme.secondaryContainer, foreground = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(chat.name, fontSize=15.sp,lineHeight=18.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurface)
                            Text(extras.subtitle(chat),fontSize=11.sp,lineHeight=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { GlassIcon(Icons.AutoMirrored.TwoTone.ArrowBack, "Назад") } },
                actions = {
                    if(chat.peerId!=null && chat.channelId!=null && sessionToken!=null && currentUserId!=null) CallButton(chat,serverUrl,sessionToken,currentUserId)
                    IconButton(onClick={toolsMenu="search"}) {GlassIcon(Icons.TwoTone.Search,"Поиск в переписке")}
                    var options by remember{mutableStateOf(false)}
                    Box {
                    IconButton(onClick={options=true}) {GlassIcon(Icons.TwoTone.MoreVert,"Настройки чата и закреплённые сообщения")}
                    GlassMenu(expanded=options,onDismissRequest={options=false}){
                        DropdownMenuItem(text={Text("Материалы чата")},onClick={options=false;sourceId="";panel="media"})
                        DropdownMenuItem(text={Text("Создать опрос")},enabled=cache!=null && !isSending,onClick={options=false;panel="poll"})
                        DropdownMenuItem(text={Text("Размер текста")},onClick={options=false;panel="font"})
                        DropdownMenuItem(text={Text("Настройки и закреплённые")},onClick={options=false;toolsMenu="menu"})
                    }
                    }
                },

                colors = TopAppBarDefaults.topAppBarColors(containerColor = panelTint(bar=true))
            )
        },
        bottomBar = {
            Column {
                if(marked.isNotEmpty()) Surface {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically){
                        IconButton(onClick={marked=emptySet()}){GlassIcon(Icons.TwoTone.Close,"Снять выделение")}
                        Text("Выбрано: "+batch.size)
                        TextButton(enabled=!busy && batch.isNotEmpty(),onClick={choose(batch.first(),"forward")}){Text("Переслать")}
                        TextButton(enabled=!busy && batch.isNotEmpty() && batch.all{it.mine},onClick={panel="deleteMany"}){Text("Удалить")}
                    }
                }
                if(waiting.isNotEmpty() && cache!=null) {
                    val pending=waiting.minBy { it.due }
                    Surface(color=MaterialTheme.colorScheme.surface,shape=RoundedCornerShape(14.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text((if(pending.failed) "Не отправлено" else if(pending.due>0) stamp(pending.due) else "В очереди · "+waiting.size)+" — "+pending.summary(),
                                Modifier.weight(1f).padding(vertical=10.dp),maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=13.sp)
                            if(pending.due>System.currentTimeMillis()) IconButton(onClick={
                                screenScope.launch(Dispatchers.IO){cache.removePending(pending)}
                            }) {GlassIcon(Icons.TwoTone.Close,"Отменить отправку")}
                            if(pending.failed) {
                                TextButton(onClick={screenScope.launch(Dispatchers.IO) {
                                    cache.updateQueue { all -> all.map { if(it.id==pending.id) it.copy(failed=false) else it } }
                                    scheduleDelivery(context)
                                }}) {Text("Повторить")}
                                IconButton(onClick={screenScope.launch(Dispatchers.IO) {
                                    cache.removePending(pending);scheduleDelivery(context)
                                }}) {GlassIcon(Icons.TwoTone.Close,"Удалить из очереди")}
                            }
                        }
                    }
                }
                messages.lastOrNull { it.pinned }?.let { pinned ->
                    Surface(Modifier.fillMaxWidth().clickable {toolsMenu="pins"},color=MaterialTheme.colorScheme.surface) {
                        Text("📌 "+pinned.summary(),Modifier.padding(horizontal=16.dp,vertical=8.dp),maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=13.sp)
                    }
                }
                if(busy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                reply?.let { parent ->
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(start=16.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ответ на сообщение",color=MaterialTheme.colorScheme.primary,fontSize=13.sp)
                            Text(parent.summary(),maxLines=1,overflow=TextOverflow.Ellipsis,color=MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick={reply=null}) { GlassIcon(Icons.TwoTone.Close,"Отменить ответ",tint=MaterialTheme.colorScheme.onSurface) }
                    }
                }
                if(sessionToken!=null && chat.channelId!=null) {
                    Mentions(serverUrl,sessionToken,chat.channelId,draft) { extras.change(chat.id,it) }
                    if(showEmojiPicker && !isUploadingVoice) ArtBar({ uploadAttachments(listOf(it)); showEmojiPicker=false }) { art ->
                        val replying=reply
                        showEmojiPicker=false
                        isUploadingVoice=true
                        networkExecutor.execute {
                            val result=runCatching { queuePost(context,requireNotNull(cache),chat.channelId,"",replying,art=art()) }
                            mainThreadHandler.post {
                                isUploadingVoice=false
                                if(result.isSuccess && reply==replying) reply=null
                                messageError=result.exceptionOrNull()?.message.orEmpty()
                            }
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showEmojiPicker,
                    enter = androidx.compose.animation.fadeIn(tween(160)) + androidx.compose.animation.expandVertically(animationSpec = tween(180)),
                    exit = androidx.compose.animation.fadeOut(tween(120)) + androidx.compose.animation.shrinkVertically(animationSpec = tween(160))
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 232.dp).padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(chatEmojis, key = { it }) { emoji ->
                            Box(
                                Modifier.fillMaxWidth().clip(CircleShape).clickable { extras.change(chat.id,draft+emoji) }.padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 23.sp)
                            }
                        }
                    }
                }
                Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp), border = glassEdge(),
                    color = panelTint(bar=true)
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showEmojiPicker = !showEmojiPicker }, modifier = Modifier.size(40.dp)) {
                            GlassIcon(Icons.TwoTone.InsertEmoticon, "Эмодзи", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        }
                        if (isRecording) {
                            Text((if(locked) "Закреплено" else "↑ Замок")+" · ${recordingSeconds} с", Modifier.weight(1f).padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        } else if (isUploadingVoice) {
                            Text(uploadStatus.ifBlank { "Отправляем…" }, Modifier.weight(1f).padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        } else {
                            key(chat.id) {
                                MessageInput(draft, Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 5.dp), 4, sizeSp) {
                                    extras.change(chat.id, it)
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                if (isRecording) finishCapture(false)
                                else showAttachmentMenu = true
                            },
                            enabled = !isUploadingVoice,
                            modifier = Modifier.size(40.dp)
                        ) {
                            GlassIcon(
                                if (isRecording) Icons.TwoTone.Close else Icons.TwoTone.AttachFile,
                                if (isRecording) "Отменить запись" else "Прикрепить файл",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    modifier = Modifier.size(44.dp).clip(CircleShape).then(
                        if(draft.isBlank() || isRecording) Modifier.holdRecorder(
                            tap = {
                                if(locked) finishCapture(true)
                                else if(!isRecording && !isUploadingVoice) {
                                    movie=!movie
                                    android.widget.Toast.makeText(context,if(movie) "Удерживайте для видео" else "Удерживайте для голосового",android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            begin = { startCapture() },
                            lock = { if(isRecording) locked=true },
                            release = { finishCapture(true) },
                            cancel = { finishCapture(false) }
                        ) else Modifier.combinedClickable(enabled=!isUploadingVoice && !isSending,
                            onLongClickLabel="Отправить позже или без звука",onLongClick={panel="send"},onClick={
                            val textToSend = draft.trim()
                            val replyingTo = reply
                            val channelId = chat.channelId
                            val token = sessionToken
                            if (channelId != null && token != null) {
                                if (!isSending) {
                                    isSending = true
                                    messageError = ""
                                    networkExecutor.execute {
                                        runCatching { queuePost(context,requireNotNull(cache),channelId,textToSend,replyingTo) }
                                            .onSuccess {
                                                mainThreadHandler.post {
                                                    if(reply == replyingTo) reply = null
                                                    if(extras.drafts[chat.id]==draft) extras.change(chat.id,"")
                                                    isSending = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                            }
                                            .onFailure { error ->
                                                mainThreadHandler.post {
                                                    messageError = error.message ?: "Не удалось отправить сообщение"
                                                    isSending = false
                                                }
                                            }
                                    }
                                }
                            } else {
                                messages.add(MessageItem(textToSend, "сейчас", true))
                                if(extras.drafts[chat.id]==draft) extras.change(chat.id,"")
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                        })
                     ),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRecording) {
                            GlassIcon(if(locked) Icons.AutoMirrored.TwoTone.Send else Icons.TwoTone.StopCircle, "Остановить и отправить запись", tint = MaterialTheme.colorScheme.onPrimary)
                        } else if (draft.isBlank()) {
                            GlassIcon(if(movie) Icons.TwoTone.Videocam else Icons.TwoTone.Mic, if(movie) "Удерживайте для видео" else "Удерживайте для голоса", tint = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            GlassIcon(Icons.AutoMirrored.TwoTone.Send, "Отправить", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
                }
            }
        }
    ) { padding ->
        val underHeader = if(isLoadingMessages || messageError.isNotBlank()) 0.dp else padding.calculateTopPadding()
        val underInput = minOf(padding.calculateBottomPadding(), 80.dp)
        if (panel.isEmpty() && activeChat && !isLoadingMessages && chat.peerId != null && chat.channelId != null &&
            sessionToken != null && !showAttachmentMenu && toolsMenu.isEmpty() && selected == null) {
            DirectReadMarks(serverUrl,sessionToken,chat.channelId,messages,messageListState,underHeader,underInput)
        }
        Column(Modifier.fillMaxSize().padding(top=padding.calculateTopPadding()-underHeader,
            bottom=padding.calculateBottomPadding()-underInput)) {
        if (isLoadingMessages) {
            Text("Загружаем сообщения…", Modifier.padding(horizontal = 18.dp, vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        if (messageError.isNotBlank()) {
            Text(messageError, Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        if (!isLoadingMessages) {
        LazyColumn(
            Modifier.weight(1f).scrollEdges(underHeader,underInput),
            state = messageListState,
            contentPadding = PaddingValues(start=14.dp,end=14.dp,top=underHeader+8.dp,bottom=underInput+8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) { Text("Сегодня", Modifier.padding(horizontal = 13.dp, vertical = 6.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
                }
            }
            itemsIndexed(messages, key={index,item -> item.postId.ifBlank { "local-$index" }}) { _, message ->
                var distance by remember(message.postId) { mutableStateOf(0f) }
                val pop = remember { androidx.compose.animation.core.Animatable(
                    if (opened && message.mine && message == messages.lastOrNull() &&
                        System.currentTimeMillis() - message.createdAt in 0L..3000L) .88f else 1f
                ) }
                LaunchedEffect(pop) { if (pop.value < 1f) pop.animateTo(1f,tween(220)) }
                Row(Modifier.fillMaxWidth().animateItem(
                    fadeInSpec = tween(210), placementSpec = tween(235, easing = FastOutSlowInEasing),
                    fadeOutSpec = null
                ).dissolve(message.postId in removing), horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start) {
                    val outgoing = message.mine && message.audioFileId == null && message.attachments.isEmpty()
                    val green = MaterialTheme.colorScheme.primary == Emerald
                    val ink = if(outgoing && !green) Color.White else MaterialTheme.colorScheme.onSurface
                    if(mode=="reactions" && selected?.postId==message.postId) {
                        val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
                        androidx.compose.ui.window.Popup(
                            popupPositionProvider=object: androidx.compose.ui.window.PopupPositionProvider {
                                override fun calculatePosition(
                                    anchorBounds: androidx.compose.ui.unit.IntRect,
                                    windowSize: androidx.compose.ui.unit.IntSize,
                                    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                    popupContentSize: androidx.compose.ui.unit.IntSize
                                ): IntOffset {
                                    val x = if(message.mine) anchorBounds.right-popupContentSize.width else anchorBounds.left
                                    val above = anchorBounds.top-popupContentSize.height-gap
                                    val y = if(above>=gap) above else anchorBounds.bottom+gap
                                    return IntOffset(x.coerceIn(0,(windowSize.width-popupContentSize.width).coerceAtLeast(0)),
                                        y.coerceIn(0,(windowSize.height-popupContentSize.height).coerceAtLeast(0)))
                                }
                            },
                            onDismissRequest={selected=null},
                            properties=androidx.compose.ui.window.PopupProperties(focusable=true)
                        ) {
                            Surface(shape=CircleShape,color=MaterialTheme.colorScheme.surface,border=glassEdge(),shadowElevation=8.dp) {
                                Row(Modifier.width(300.dp).padding(6.dp)) {
                                    quickEmoji.forEach { (name,symbol) ->
                                        val mine=currentUserId!=null && message.reactions[name]?.contains(currentUserId)==true
                                        Box(Modifier.weight(1f).height(48.dp).clip(CircleShape)
                                            .background(if(mine) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                            .clickable { react(message,name) },contentAlignment=Alignment.Center) {
                                            Text(symbol,fontSize=24.sp,modifier=Modifier.bounceOnce(name))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.widthIn(max=340.dp)
                            .graphicsLayer {
                                translationX = distance
                                scaleX = pop.value
                                scaleY = pop.value
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f,1f)
                            }
                            .pointerInput(message,threshold) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag={ _,dx -> distance=(distance+dx).coerceIn(-threshold*1.35f,threshold*1.35f) },
                                    onDragCancel={distance=0f},
                                    onDragEnd={
                                        if (!busy && marked.isEmpty() && message.postId.isNotBlank()) {
                                            when (messageSwipe(distance, threshold)) {
                                                MessageSwipe.REPLY -> { showEmojiPicker=false; reply=message }
                                                MessageSwipe.FORWARD -> choose(message,"forward")
                                                MessageSwipe.NONE -> Unit
                                            }
                                        }
                                        distance=0f
                                    }
                                )
                            }
                            .then(if(message.postId in marked) Modifier.border(3.dp,MaterialTheme.colorScheme.tertiary,RoundedCornerShape(21.dp)) else Modifier)
                            .combinedClickable(onLongClickLabel="Действия",onLongClick={if(marked.isEmpty())choose(message,"menu")},onClickLabel=if(marked.isEmpty())"Реакции" else "Выделить",onClick={
                                if(marked.isEmpty()) choose(message,"reactions")
                                else if(message.postId.isNotBlank()) marked=if(message.postId in marked) marked-message.postId else marked+message.postId
                            }),
                        shape = RoundedCornerShape(21.dp,21.dp,if(message.mine) 5.dp else 21.dp,if(message.mine) 21.dp else 5.dp),
                        color = when {
                            green && message.mine -> Color(0xFFD9FDD3)
                            outgoing -> Color(0xFF1859A1)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shadowElevation = 1.dp
                    ) {
                        Column(Modifier.widthIn(max = 340.dp).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            if(message.replyId.isNotBlank()) {
                                val original = byId[message.replyId]
                                Column(Modifier.clickable {jumpTo(message.replyId)}.background(ink.copy(alpha=.12f),RoundedCornerShape(10.dp)).padding(8.dp)) {
                                    Text("Ответ",color=ink,fontSize=12.sp,fontWeight=FontWeight.Bold)
                                    Text(original?.summary() ?: "Исходное сообщение недоступно",color=ink,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=13.sp)
                                }
                            }
                            val textOnly = message.audioFileId == null && message.attachments.isEmpty()
                            if (textOnly) {
                                CompactMessageText(message, sizeSp, ink)
                            } else {
                                if (message.audioFileId != null && sessionToken != null) {
                                    AudioMessageBubble(
                                        message.audioFileId,
                                        serverUrl,
                                        sessionToken,
                                        message.time,
                                        message.mine,
                                        message.read,
                                        message.attachments.firstOrNull { it.id==message.audioFileId }?.size ?: 0L,
                                        sizeSp,voiceId,{if(it.isNotBlank() || voiceId==message.audioFileId) voiceId=it},{
                                            val pos=messages.indexOfFirst { it.postId==message.postId }
                                            val next=if(pos>=0) messages.getOrNull(pos+1) else null
                                            voiceId=next?.audioFileId.orEmpty()
                                            if(voiceId.isNotBlank() && messageListState.layoutInfo.visibleItemsInfo.none { it.index==pos+2 }) {
                                                screenScope.launch {messageListState.scrollToItem(pos+2)}
                                            }
                                        }
                                    )
                                } else {
                                    if (message.text.isNotBlank()) {
                                        Text(chatLinks(message.text,context), color = ink, fontSize = sizeSp.sp, lineHeight = (sizeSp+5).sp)
                                    }
                                    message.attachments.forEach { attachment ->
                                        AttachmentMessageBubble(attachment, serverUrl, sessionToken ?: return@forEach)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(message.time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (message.mine) {
                                            ReceiptIcon(message.read, if (message.read) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            optionsOf(message.text).forEachIndexed { index,option ->
                                val voters=message.reactions[numbers[index]].orEmpty()
                                Row(Modifier.fillMaxWidth().clickable(enabled=!busy){react(message,numbers[index])}.padding(vertical=8.dp)) {
                                    Text((if(currentUserId in voters) "☑ " else "☐ ")+option,Modifier.weight(1f),color=ink)
                                    Text(voters.size.toString(),color=ink)
                                }
                            }
                            if(message.edited) Text("изменено",fontSize=11.sp,color=ink.copy(alpha=.85f))
                            message.reactions.entries.toList().chunked(3).forEach { group ->
                                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                    group.forEach { (name,users) ->
                                        val mine=currentUserId!=null && currentUserId in users
                                        Text((quickEmoji[name] ?: ":$name:".displayEmoji())+" "+users.size, color=ink,fontSize=14.sp,maxLines=1,
                                            modifier=Modifier.bounceOnce(name to users).padding(top=4.dp).clip(CircleShape).background(ink.copy(alpha=if(mine) .25f else .10f)).clickable { react(message,name) }.padding(horizontal=8.dp,vertical=5.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}
    if(isRecording) CaptureOverlay(camera,locked)
    }
}

@Composable
internal fun AttachmentMessageBubble(attachment: MessageAttachment, serverUrl: String, token: String) {
    if (attachment.name.startsWith(ROUND_PREFIX) && attachment.name.endsWith(".mp4") && attachment.size in 1L..ROUND_LIMIT) {
        RoundAttachment(attachment,serverUrl,token)
        return
    }
    val context = LocalContext.current
    var preview by remember(attachment.id) { mutableStateOf<ImageBitmap?>(null) }
    var isOpening by remember(attachment.id) { mutableStateOf(false) }
    var error by remember(attachment.id) { mutableStateOf("") }
    val isImage = attachment.mimeType.startsWith("image/")
    val sticker=attachment.name=="bolivar.png"

    var viewer by remember(attachment.id) { mutableStateOf(false) }
    if(viewer) MediaDialog(serverUrl,token,attachment) { viewer=false }
    if(attachment.mimeType.startsWith("video/") || attachment.name.endsWith(".mp4",true)) {
        androidx.compose.material3.FilledTonalButton(onClick={ viewer=true }) { Text("▶  "+attachment.name,maxLines=1) }
        return
    }
    if (isImage) {
        LaunchedEffect(attachment.id,serverUrl,token) {
            val cacheKey=serverUrl+"|"+java.util.UUID.nameUUIDFromBytes(token.toByteArray())+"|"+attachment.id
            preview = recentPreviews.get(cacheKey) ?: withContext(Dispatchers.IO) {
                runCatching { decodeAvatar(MattermostApi(serverUrl).downloadFile(attachment.id, token)) }.getOrNull()?.also {recentPreviews.put(cacheKey,it)}
            }
        }
        Column {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Box(
                    Modifier.size(width = 230.dp, height = 180.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        viewer=true
                    },
                    contentAlignment = Alignment.Center
                ) {
                    if (preview != null) {
                        Image(preview!!, contentDescription = attachment.name, modifier = Modifier.fillMaxSize().then(if(sticker) Modifier.bounceOnce(attachment.id,true) else Modifier), contentScale = ContentScale.Fit)
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
            }
            if(!sticker) Text(attachment.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (error.isNotBlank()) Text(error, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }
    } else {
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                if (!isOpening) {
                    isOpening = true
                    error = ""
                    openMattermostAttachment(context, serverUrl, token, attachment) { message ->
                        isOpening = false
                        error = message.orEmpty()
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                GlassIcon(Icons.TwoTone.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(attachment.name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(formatAttachmentSize(attachment.size), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isOpening) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else GlassIcon(Icons.TwoTone.Download, contentDescription = "Скачать и открыть", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (error.isNotBlank()) Text(error, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
    }
}

internal fun formatAttachmentSize(bytes: Long): String = when {
    bytes <= 0L -> "Файл"
    bytes < 1024L -> "$bytes Б"
    bytes < 1024L * 1024L -> "${bytes / 1024L} КБ"
    else -> String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024.0 * 1024.0))
}

internal fun openMattermostAttachment(
    context: android.content.Context,
    serverUrl: String,
    token: String,
    attachment: MessageAttachment,
    onFinished: (String?) -> Unit
) {
    networkExecutor.execute {
        runCatching {
            val bytes = MattermostApi(serverUrl).downloadFile(attachment.id, token)
            val directory = File(context.cacheDir, "shared-attachments").apply { mkdirs() }
            val safeName = attachment.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "attachment" }
            val file = File(directory, "${attachment.id}_$safeName").apply { writeBytes(bytes) }
            FileProvider.getUriForFile(context, "${context.packageName}.files", file) to file
        }.onSuccess { (uri, _) ->
            mainThreadHandler.post {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, attachment.mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, attachment.name))
                    onFinished(null)
                }.onFailure { error -> onFinished(error.message ?: "Не удалось открыть файл") }
            }
        }.onFailure { error ->
            mainThreadHandler.post { onFinished(error.message ?: "Не удалось скачать файл") }
        }
    }
}

@Composable
private fun ContactsScreen(modifier:Modifier,bottom:Dp,server:String,token:String?,me:String?,
    chats:List<ChatItem>,onOpen:(ChatItem)->Unit) {
    var phone by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var phoneQuery by remember { mutableStateOf("") }
    var serverQuery by remember { mutableStateOf("") }
    val focus=LocalFocusManager.current
    Column(modifier.fillMaxSize()) {
        Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=5.dp),
            color=MaterialTheme.colorScheme.surface.copy(alpha=.78f),shape=CircleShape,border=glassEdge()) {
            Row(Modifier.padding(4.dp)) {
                listOf("Mattermost","Телефон").forEachIndexed { index,title ->
                    val selected=phone==(index==1)
                    val color by animateColorAsState(if(selected) MaterialTheme.colorScheme.primary.copy(alpha=.16f)
                        else Color.Transparent,tween(160),label="contact source")
                    Box(Modifier.weight(1f).height(44.dp).clip(CircleShape).background(color)
                        .clickable {focus.clearFocus();phone=index==1},contentAlignment=Alignment.Center) {
                        Text(title,fontWeight=if(selected) FontWeight.Bold else FontWeight.Medium,
                            color=if(selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        if(phone) PhoneContactsScreen(Modifier.weight(1f),bottom,phoneQuery) {phoneQuery=it}
        else if(token!=null && me!=null) {
            androidx.compose.runtime.key(server,me,token) {
                ServerContacts(Modifier.weight(1f),bottom,server,token,me,chats,serverQuery,{serverQuery=it},onOpen)
            }
        } else Text("Войдите в Mattermost для просмотра сотрудников",Modifier.padding(16.dp))
    }
}

@Composable
private fun ServerContacts(modifier:Modifier,bottom:Dp,server:String,token:String,me:String,
    chats:List<ChatItem>,search:String,onSearch:(String)->Unit,onOpen:(ChatItem)->Unit) {
    val api=remember(server) { MattermostApi(server) }
    val scope=androidx.compose.runtime.rememberCoroutineScope()
    var users by remember { mutableStateOf(emptyList<MattermostUser>()) }
    var attempt by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf<String?>(null) }
    val context=LocalContext.current
    val focus=LocalFocusManager.current
    LaunchedEffect(attempt) {
        loading=true
        error=false
        try {
            val people=linkedMapOf<String,MattermostUser>()
            var page=0
            while(isActive) {
                val batch=withContext(Dispatchers.IO) { api.directoryPage(token,page) }
                if(batch.second==0) break
                batch.first.filter { it.id!=me }.forEach { people[it.id]=it }
                if(batch.second<100) break
                page++
            }
            users=people.values.sortedBy { it.displayName.lowercase() }
        } catch(e:kotlinx.coroutines.CancellationException) {throw e}
        catch(e:Exception) {error=true}
        finally {loading=false}
    }
    val filtered=remember(users,search) {
        val terms=search.trim().removePrefix("@").split(Regex("\\s+"))
        users.filter { u ->
            val text="${u.displayName} ${u.nickname} ${u.username}"
            terms.all { text.contains(it,true) }
        }
    }
    Column(modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp)) {
        ContactSearch(search,onSearch,"Имя или @логин")
        when {
            loading -> androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=12.dp))
            error -> TextButton(onClick={attempt++}) {Text("Не удалось загрузить список · Повторить")}
            filtered.isEmpty() -> Text(if(search.isBlank()) "Нет доступных сотрудников" else "Ничего не найдено",
                Modifier.padding(vertical=16.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyColumn(Modifier.fillMaxSize().scrollEdges(12.dp,bottom),contentPadding=PaddingValues(top=8.dp,bottom=bottom+8.dp)) {
                items(filtered,key={it.id}) { user ->
                    val initials=user.displayName.split(' ').filter { it.isNotBlank() }.take(2)
                        .joinToString("") { it.take(1) }.uppercase()
                    var image by remember(user.id) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(user.id) {
                        delay(160)
                        image=withContext(Dispatchers.IO) {runCatching {decodeAvatar(api.profileImage(user.id,token))}.getOrNull()}
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled=opening==null) {
                        focus.clearFocus()
                        val existing=chats.firstOrNull { it.peerId==user.id }
                        if(existing!=null) onOpen(existing)
                        else {
                            opening=user.id
                            scope.launch {
                                try {
                                    val id=withContext(Dispatchers.IO) {api.directChannel(me,user.id,token)}
                                    onOpen(chats.firstOrNull { it.id==id } ?: ChatItem(id,user.displayName,"","",
                                        initials=initials,channelId=id,peerId=user.id))
                                } catch(e:kotlinx.coroutines.CancellationException) {throw e}
                                catch(e:Exception) {android.widget.Toast.makeText(context,"Не удалось открыть личный чат",android.widget.Toast.LENGTH_SHORT).show()}
                                finally {opening=null}
                            }
                        }
                    }.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                        ProfileAvatar(initials,image,46)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName,fontSize=15.sp,color=MaterialTheme.colorScheme.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text("@"+user.username,fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if(opening==user.id) CircularProgressIndicator(Modifier.size(20.dp))
                        else GlassIcon(Icons.TwoTone.Forum,"Написать",tint=MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(color=MaterialTheme.colorScheme.onSurface.copy(alpha=.08f))
                }
            }
        }
    }
}

@Composable
private fun ContactSearch(search:String,onSearch:(String)->Unit,hint:String) {
    Surface(Modifier.fillMaxWidth(), shape=CircleShape, border=glassEdge(),
        color=MaterialTheme.colorScheme.surface.copy(alpha=.76f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically) {
            GlassIcon(Icons.TwoTone.Search,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value=search,onValueChange=onSearch,singleLine=true,
                modifier=Modifier.weight(1f).padding(horizontal=10.dp,vertical=14.dp),
                cursorBrush=androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                textStyle=MaterialTheme.typography.bodyLarge.copy(color=MaterialTheme.colorScheme.onSurface),
                decorationBox={ inner ->
                    Box {
                        if(search.isEmpty()) Text(hint,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                }
            )
            if(search.isNotEmpty()) IconButton(onClick={onSearch("")}) {
                GlassIcon(Icons.TwoTone.Close,"Очистить поиск",tint=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PhoneContactsScreen(modifier: Modifier, bottom: Dp,search:String,onSearch:(String)->Unit) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    val contacts = remember { mutableStateListOf<PhoneContact>() }
    var loadError by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        loadError = ""
        isLoading = true
        networkExecutor.execute {
            runCatching {
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC"
                )?.use { cursor ->
                    val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    buildList {
                        while (cursor.moveToNext()) {
                            val name = cursor.getString(nameColumn).orEmpty().trim()
                            val number = cursor.getString(numberColumn).orEmpty().trim()
                            if (name.isNotBlank() && number.isNotBlank()) add(PhoneContact(name, number))
                        }
                    }.distinctBy { it.number }
                }.orEmpty()
            }.onSuccess { loaded ->
                mainThreadHandler.post {
                    contacts.clear()
                    contacts.addAll(loaded)
                    isLoading = false
                }
            }.onFailure { error ->
                mainThreadHandler.post {
                    loadError = error.message ?: "Не удалось прочитать контакты"
                    isLoading = false
                }
            }
        }
    }

    val filtered = contacts.filter { it.name.contains(search, true) || it.number.contains(search, true) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (!hasPermission) {
            Text("Разрешите доступ, чтобы показать контакты из телефонной книги.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Surface(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                    permissionRequest.launch(Manifest.permission.READ_CONTACTS)
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text("Разрешить доступ к контактам", Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            ContactSearch(search,onSearch,"Имя или номер телефона")
            if (loadError.isNotBlank()) Text(loadError, Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.error)
            if (isLoading) Text("Загружаем контакты…", Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else if (loadError.isBlank() && filtered.isEmpty()) {
                val emptyText = if (contacts.isEmpty()) "В телефонной книге нет контактов с номером телефона" else "Ничего не найдено"
                Text(emptyText, Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(Modifier.fillMaxSize().scrollEdges(12.dp,bottom), contentPadding = PaddingValues(top=8.dp,bottom=bottom+8.dp)) {
                items(filtered, key = { it.number }) { contact ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(contact.name.take(1).uppercase(), 46, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(contact.name, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(contact.number, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    connectedUser: MattermostUser?,
    avatar: ImageBitmap?,
    isSaving: Boolean,
    status: String,
    onSaveProfile: (String, String) -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    openSettings: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var firstName by remember(connectedUser?.id) { mutableStateOf(connectedUser?.firstName.orEmpty()) }
    var lastName by remember(connectedUser?.id) { mutableStateOf(connectedUser?.lastName.orEmpty()) }
    LaunchedEffect(connectedUser?.firstName, connectedUser?.lastName) {
        firstName = connectedUser?.firstName.orEmpty()
        lastName = connectedUser?.lastName.orEmpty()
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadAvatar(uri)
    }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (connectedUser != null) {
            var edit by remember { mutableStateOf(false) }
            BackHandler(enabled = edit) { edit=false }
            Box(Modifier.clickable(enabled = !isSaving) { avatarPicker.launch("image/*") }) {
                Box(Modifier.border(2.dp, Color.White.copy(alpha=.65f), CircleShape).padding(4.dp)) {
                    ProfileAvatar(connectedUser.displayName.take(2).uppercase(), avatar, 128)
                }
                GlassIcon(Icons.TwoTone.PhotoCamera,"Изменить фото",Modifier.align(Alignment.BottomEnd).background(MaterialTheme.colorScheme.primary,CircleShape).padding(10.dp), tint=MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.height(14.dp))
            Text(connectedUser.displayName, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("@${connectedUser.username}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(22.dp))
            if (!edit) Surface(Modifier.fillMaxWidth(), shape=RoundedCornerShape(24.dp),border=glassEdge(),color=MaterialTheme.colorScheme.surface, contentColor=MaterialTheme.colorScheme.onSurface) {
                Column {
                    listOf(
                        Triple("Изменить профиль", Icons.TwoTone.Person, "edit"),
                        Triple("Уведомления", Icons.TwoTone.Notifications, "notifications"),
                        Triple("Оформление", Icons.TwoTone.Palette, "appearance"),
                        Triple("Обновления", Icons.TwoTone.SystemUpdate, "updates"),
                        Triple("Подключение", Icons.TwoTone.Wifi, "connection")
                    ).forEachIndexed { index, (title,icon,key) ->
                        if(index>0) HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.onSurface.copy(alpha=.12f))
                        Row(Modifier.fillMaxWidth().clickable { if(key=="edit") edit=!edit else openSettings(key) }.padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
                            GlassIcon(icon,null,tint=MaterialTheme.colorScheme.primary)
                            Text(title,Modifier.weight(1f).padding(start=14.dp),fontSize=16.sp)
                            GlassIcon(Icons.TwoTone.ChevronRight,null)
                        }
                    }
                }
            }
            if(edit) {
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("Личные данные", Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                        IconButton(onClick={edit=false}) { GlassIcon(Icons.TwoTone.Close,"Закрыть") }
                    }
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Имя") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Фамилия") },
                        singleLine = true
                    )
                    Surface(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(
                            enabled = !isSaving && (firstName != connectedUser.firstName || lastName != connectedUser.lastName)
                        ) { onSaveProfile(firstName, lastName) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSaving || (firstName == connectedUser.firstName && lastName == connectedUser.lastName)) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            if (isSaving) "Сохраняем…" else "Сохранить изменения",
                            Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            color = if (isSaving || (firstName == connectedUser.firstName && lastName == connectedUser.lastName)) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            }
            if (status.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(status, fontSize = 13.sp, color = if (status.contains("не ", true) || status.contains("ошиб", true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Avatar("MM", size = 82, color = MaterialTheme.colorScheme.secondaryContainer, foreground = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Профиль Mattermost появится после подключения сервера в разделе «Настройки».", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProfileAvatar(initials: String, image: ImageBitmap?, size: Int) {
    if (image == null) {
        Avatar(initials, size, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.primary)
    } else {
        Surface(shape = CircleShape, modifier = Modifier.size(size.dp)) {
            Image(image, contentDescription = "Аватар профиля", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun Avatar(initials: String, size: Int, color: Color, foreground: Color) {
    Surface(shape = CircleShape, color = color, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(initials, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = (size / 3.2f).sp)
        }
    }
}

@Composable
private fun chatWallpaper(key: String, show: Boolean, dismiss: () -> Unit): Modifier {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("wallpapers", 0) }
    val id = remember(key) { java.util.UUID.nameUUIDFromBytes(key.toByteArray()).toString() }
    val file = remember(id) { File(context.noBackupFilesDir,"wall-$id.jpg") }
    var mode by remember(id) { mutableStateOf(prefs.getString(id,"default")) }
    var photo by remember(id) { mutableStateOf<ImageBitmap?>(null) }
    var selected by remember(id) { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selected = it }
    fun choose(value: String) {
        mode = value
        prefs.edit().putString(id,value).apply()
        if (value != "photo") { photo = null; file.delete() }
        dismiss()
    }
    LaunchedEffect(id,selected) {
        val uri = selected
        if (uri == null) {
            if (mode == "photo" && photo == null) photo = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(file.path)?.asImageBitmap()
            }
        } else {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
                        android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(resolver,uri)) { decoder, info, _ ->
                            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                            val max = maxOf(info.size.width,info.size.height)
                            if(max > 1600) decoder.setTargetSize((info.size.width*1600L/max).toInt().coerceAtLeast(1),
                                (info.size.height*1600L/max).toInt().coerceAtLeast(1))
                        }
                    } else {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) }
                        opts.inJustDecodeBounds = false
                        while (maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize.coerceAtLeast(1) > 1600)
                            opts.inSampleSize = opts.inSampleSize.coerceAtLeast(1)*2
                        requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) })
                    }
                    val tmp = File.createTempFile("wall", ".jpg", context.noBackupFilesDir)
                    try {
                        tmp.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,90,it)) }
                        check(tmp.renameTo(file))
                    } finally { tmp.delete() }
                    bitmap.asImageBitmap()
                }.getOrNull()
            }
            if (result != null) { photo = result; choose("photo") }
            else android.widget.Toast.makeText(context,"Не удалось открыть фото",android.widget.Toast.LENGTH_SHORT).show()
            selected = null
        }
    }
    val base = MaterialTheme.colorScheme.background
    val presets = listOf("Океан" to Color(0xFF2688D8),"Мята" to Color(0xFF00A486),"Сирень" to Color(0xFF9764CF),"Персик" to Color(0xFFE68849))
    if (show) GlassPrompt(onDismissRequest=dismiss,title={ Text("Фон этого чата") },
        text={ Column {
            (listOf("default" to base) + presets).forEach { (name,tint) ->
                Row(Modifier.fillMaxWidth().clickable { choose(name) }.padding(vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).background(tint,CircleShape).border(glassEdge(),CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Text(if (name=="default") "Как в теме" else name, Modifier.weight(1f))
                    if (mode==name) Text("✓",color=MaterialTheme.colorScheme.primary)
                }
            }
        } },
        dismissButton={ TextButton(onClick=dismiss) { Text("Закрыть") } },
        confirmButton={ TextButton(onClick={ picker.launch("image/*") }) { Text("Выбрать фото") } })
    val image = photo
    if (mode=="photo" && image!=null) return Modifier.paint(
        androidx.compose.ui.graphics.painter.BitmapPainter(image),sizeToIntrinsics=false,contentScale=ContentScale.Crop
    ).background(base.copy(alpha=.35f))
    val tint = presets.firstOrNull { it.first==mode }?.second ?: return Modifier.waveBackdrop()
    return Modifier.background(base).background(Brush.linearGradient(listOf(tint.copy(alpha=.4f),tint.copy(alpha=.08f),tint.copy(alpha=.28f))))
}

private const val ROUND_LIMIT = 16L * 1024 * 1024
private const val ROUND_PREFIX = "bolivar-round-"

@Composable
private fun RoundPlayer(file: File, diameter: Dp, close: () -> Unit) {
    val context = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var playing by remember(file) { mutableStateOf(false) }
    var ready by remember(file) { mutableStateOf(false) }
    var failed by remember(file) { mutableStateOf(false) }
    val texture = remember(file,owner) { android.view.TextureView(context) }
    val player = remember(file,owner) { MediaPlayer() }
    DisposableEffect(file, owner) {
        var surface: android.view.Surface? = null
        fun fail() {
            playing=false
            failed=true
            ready=false

        }
        fun crop() {
            if(player.videoWidth<=0 || player.videoHeight<=0) return
            val aspect=player.videoWidth.toFloat()/player.videoHeight
            texture.setTransform(android.graphics.Matrix().apply {
                setScale(maxOf(1f,aspect),maxOf(1f,1f/aspect),texture.width/2f,texture.height/2f)
            })
        }
        fun attach(t: android.graphics.SurfaceTexture) {
            surface=android.view.Surface(t)
            player.setSurface(surface)
            if (ready) { crop(); player.seekTo(player.currentPosition) }
        }
        texture.surfaceTextureListener=object: android.view.TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(t:android.graphics.SurfaceTexture,w:Int,h:Int) { attach(t) }
            override fun onSurfaceTextureSizeChanged(t:android.graphics.SurfaceTexture,w:Int,h:Int) { if(ready) crop() }
            override fun onSurfaceTextureUpdated(t:android.graphics.SurfaceTexture) {}
            override fun onSurfaceTextureDestroyed(t:android.graphics.SurfaceTexture):Boolean {
                if(playing) { player.pause(); playing=false }
                player.setSurface(null)
                surface?.release()
                surface=null
                return true
            }
        }
        texture.surfaceTexture?.let { attach(it) }
        player.setOnErrorListener { _,_,_ -> fail(); true }
        player.setOnCompletionListener { playing=false; close() }
        player.setOnPreparedListener {
            if(it.videoWidth<=0 || it.duration !in 1..61000) fail()
            else {
                crop()
                it.seekTo(0)
                ready=true

                if(owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    it.start()
                    playing=true
                }
            }
        }
        runCatching { player.setDataSource(file.path); player.prepareAsync() }.onFailure { fail() }
        val observer=androidx.lifecycle.LifecycleEventObserver { _,event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_PAUSE && playing) {
                player.pause()
                playing=false
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            texture.surfaceTextureListener=null
            player.release()
            surface?.release()
        }
    }
    Box(Modifier.size(diameter).clip(CircleShape).background(Color.Black).clickable(enabled=ready) {
        if(playing) player.pause() else player.start()
        playing=!playing
    },contentAlignment=Alignment.Center) {
        AndroidView(factory={ texture },modifier=Modifier.fillMaxSize())
        if(failed) Text("Видео недоступно\nили дольше 60 с",color=Color.White)
        else if(!ready) CircularProgressIndicator(color=Color.White)
        else if(!playing) GlassIcon(Icons.TwoTone.PlayArrow,"Воспроизвести",Modifier.size(52.dp).background(Color.Black.copy(alpha=.45f),CircleShape).padding(10.dp),tint=Color.White)
    }
}

private val roundFrames = android.util.LruCache<String, ImageBitmap>(24)
private val frameSlots = kotlinx.coroutines.sync.Semaphore(2)

// Fetch only the MP4 blocks needed by the decoder. Some proxies ignore Range.
private class RoundSource(private val directory:File,server:String, private val token:String, private val attachment:MessageAttachment) :
    android.media.MediaDataSource() {
    private val url=java.net.URL(server.trimEnd('/')+"/api/v4/files/"+attachment.id)
    private var start=-1L
    private var block=ByteArray(0)
    private var fallback:File?=null
    private var reader:java.io.RandomAccessFile?=null
    init {
        require(attachment.id.matches(Regex("[a-zA-Z0-9]+")) && attachment.size in 1L..ROUND_LIMIT)
    }
    override fun getSize()=attachment.size
    private fun connect(range:String?=null):java.net.HttpURLConnection {
        val conn=url.openConnection() as java.net.HttpURLConnection
        conn.instanceFollowRedirects=false
        conn.connectTimeout=10000
        conn.readTimeout=20000
        conn.setRequestProperty("Authorization","Bearer $token")
        conn.setRequestProperty("Accept-Encoding","identity")
        if(range!=null) conn.setRequestProperty("Range",range)
        return conn
    }
    private fun copy(conn:java.net.HttpURLConnection,file:File) {
        conn.inputStream.use { input -> file.outputStream().use { out ->
            val buf=ByteArray(32768)
            var total=0L
            while(true) {
                val n=input.read(buf)
                if(n<0) break
                total+=n
                check(total<=attachment.size)
                out.write(buf,0,n)
            }
            check(total==attachment.size)
        } }
    }
    fun download(file:File) {
        val conn=connect()
        try {
            check(conn.responseCode==200)
            copy(conn,file)
        } finally { conn.disconnect() }
    }
    @Synchronized override fun readAt(position:Long,buffer:ByteArray,offset:Int,size:Int):Int {
        if(size==0) return 0
        if(position<0 || position>=attachment.size) return -1
        if(reader==null && (position<start || position>=start+block.size)) {
            val end=minOf(attachment.size-1,position+262143L)
            val conn=connect("bytes=$position-$end")
            try {
                when(conn.responseCode) {
                    206 -> {
                        check(conn.getHeaderField("Content-Range")?.startsWith("bytes $position-")==true)
                        block=ByteArray((end-position+1).toInt())
                        java.io.DataInputStream(conn.inputStream).use { it.readFully(block) }
                        start=position
                    }
                    200 -> {
                        val tmp=File.createTempFile("frame-", ".mp4",directory)
                        fallback=tmp
                        copy(conn,tmp)
                        reader=java.io.RandomAccessFile(tmp,"r")
                    }
                    else -> throw java.io.IOException("Video unavailable")
                }
            } finally { conn.disconnect() }
        }
        reader?.let { it.seek(position); return it.read(buffer,offset,size) }
        val index=(position-start).toInt()
        val count=minOf(size,block.size-index)
        block.copyInto(buffer,offset,index,index+count)
        return count
    }
    @Synchronized override fun close() {
        reader?.close()
        fallback?.delete()
    }
}

@Composable
private fun RoundAttachment(attachment: MessageAttachment, server: String, token: String) {
    val context=LocalContext.current
    val key=remember(server,token,attachment.id) {
        java.util.UUID.nameUUIDFromBytes("$server|$token|${attachment.id}".toByteArray()).toString()
    }
    val dir=remember { File(context.cacheDir,"shared-attachments") }
    var frame by remember(key) { mutableStateOf(roundFrames.get(key)) }
    var open by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        if(frame==null) {
            delay(180)
            frame=withContext(Dispatchers.IO) {
                frameSlots.withPermit {
                    roundFrames.get(key) ?: runCatching {
                        dir.mkdirs()
                        RoundSource(dir,server,token,attachment).use { source ->
                            val decoder=android.media.MediaMetadataRetriever()
                            try {
                                decoder.setDataSource(source)
                                decoder.getScaledFrameAtTime(0L,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,384,384)
                                    ?.asImageBitmap()?.also { roundFrames.put(key,it) }
                            } finally { decoder.release() }
                        }
                    }.getOrNull()
                }
            }
        }
    }
    Box(Modifier.size(124.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
        .clickable(onClickLabel="Открыть видеосообщение") { open=true },contentAlignment=Alignment.Center) {
        frame?.let { Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop) }
        GlassIcon(Icons.TwoTone.PlayArrow,"Смотреть видео",Modifier.size(38.dp)
            .background(Color.Black.copy(alpha=.42f),CircleShape).padding(7.dp),tint=Color.White)
    }
    if(!open) return
    var attempt by remember(key) { mutableStateOf(0) }
    var ready by remember(key,attempt) { mutableStateOf(false) }
    var failed by remember(key,attempt) { mutableStateOf(false) }
    val file=remember(key,attempt) { File(dir,"clip-"+java.util.UUID.randomUUID()+".mp4") }
    DisposableEffect(file) { onDispose { file.delete() } }
    LaunchedEffect(file) {
        try {
            ready=withContext(Dispatchers.IO) {
                runCatching {
                    dir.mkdirs()
                    RoundSource(dir,server,token,attachment).use { it.download(file) }
                }.isSuccess
            }
            failed=!ready
        } finally { if(!ready) file.delete() }
    }
    Dialog(onDismissRequest={ open=false },properties=DialogProperties(usePlatformDefaultWidth=false)) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha=.52f)).clickable { open=false },
            contentAlignment=Alignment.Center
        ) {
            val diameter=minOf(maxWidth-32.dp,maxHeight-100.dp,380.dp).coerceAtLeast(1.dp)
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                if(ready) RoundPlayer(file,diameter) { open=false }
                else Box(Modifier.size(diameter).clip(CircleShape).background(Color.Black),contentAlignment=Alignment.Center) {
                    frame?.let { Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alpha=.6f) }
                    if(failed) TextButton(onClick={ attempt++ }) { Text("Повторить",color=Color.White) }
                    else CircularProgressIndicator(color=Color.White)
                }
                IconButton(onClick={ open=false },modifier=Modifier.padding(top=16.dp).background(Color.Black.copy(alpha=.45f),CircleShape)) {
                    GlassIcon(Icons.TwoTone.Close,"Закрыть видео",tint=Color.White)
                }
            }
        }
    }
}
