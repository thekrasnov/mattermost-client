package ru.example.teamchat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class HistoryHit(val id:String,val text:String,val time:Long)
private fun sounds(ctx:Context)=ctx.getSharedPreferences("chat-tones",0)
internal fun soundChannel(ctx:Context,id:String,default:String):String {
    val channel=sounds(ctx).getString(id,null) ?: return default
    return if(ctx.getSystemService(NotificationManager::class.java).getNotificationChannel(channel)!=null) channel else default
}

private fun chooseSound(ctx:Context,id:String,uri:Uri?,name:String) {
    val prefs=sounds(ctx)
    if(uri==null) {
        prefs.edit().remove(id).remove("$id-title").apply()
        return
    }
    val manager=ctx.getSystemService(NotificationManager::class.java)
    val key="chat-"+java.util.UUID.nameUUIDFromBytes("$id|$uri".toByteArray())
    val channel=NotificationChannel(key,"Чат · $name",NotificationManager.IMPORTANCE_DEFAULT)
    channel.setShowBadge(true)
    channel.setSound(uri,AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
    manager.createNotificationChannel(channel)
    prefs.edit().putString(id,key).putString("$id-title",name).apply()
    runCatching { RingtoneManager.getRingtone(ctx,uri)?.play() }
}

// Keep each live notification's own count. A silent notification covers
// only unread chats without a live notification, avoiding double counting.
private const val TOTAL_TAG = "unread-remainder"
private const val TOTAL_CHANNEL = "unread-count"

@Synchronized
internal fun syncBadges(ctx:Context, updates:Map<String,Int>, fallback:Map<String,Int>?=null) {
    val manager=ctx.getSystemService(NotificationManager::class.java)
    if(!manager.areNotificationsEnabled()) return
    runCatching {
        // Each push refreshes just its own channel. Merge with the last full snapshot.
        val prefs=ctx.getSharedPreferences("badge_counts",0)
        val counts=if(fallback==null) updates else {
            val saved=prefs.all.mapValues { it.value as? Int ?: 0 }
            fallback + saved + updates
        }
        val editor=prefs.edit().clear()
        for((id,n) in counts) editor.putInt(id,n)
        editor.apply()
        val active=manager.activeNotifications
        val messages=active.filter { it.tag==null && it.notification.category==Notification.CATEGORY_MESSAGE }.associateBy { it.id }
        var missing=0
        for((id,raw) in counts) {
            val count=if(id==visibleChannel) 0 else raw
            val key=id.hashCode()
            val old=messages[key]?.notification
            if(count<=0) {
                if(old!=null) manager.cancel(key)
                continue
            }
            val channel=manager.getNotificationChannel(soundChannel(ctx,id,"mattermost_messages"))
            if(channel==null || !channel.canShowBadge() || channel.importance==NotificationManager.IMPORTANCE_NONE) continue
            if(old==null) missing+=count
            else if(old.number!=count) manager.notify(key,Notification.Builder.recoverBuilder(ctx,old)
                .setOnlyAlertOnce(true).setNumber(count).build())
        }
        val previous=active.firstOrNull { it.tag==TOTAL_TAG }?.notification
        if(missing==0) {
            if(previous!=null) manager.cancel(TOTAL_TAG,0)
            return
        }
        if(previous?.number==missing) return
        manager.createNotificationChannel(NotificationChannel(TOTAL_CHANNEL,"Счётчик непрочитанных",NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(true)
            setSound(null,null)
            enableVibration(false)
        })
        val intent=Intent(ctx,MainActivity::class.java).apply {
            flags=Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            action="ru.example.teamchat.UNREAD"
        }
        val open=android.app.PendingIntent.getActivity(ctx,0,intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        manager.notify(TOTAL_TAG,0,Notification.Builder(ctx,TOTAL_CHANNEL)
            .setSmallIcon(android.R.drawable.sym_action_chat).setContentTitle("ГК Боливар")
            .setContentText("Непрочитанных без отдельных уведомлений: $missing")
            .setNumber(missing).setOnlyAlertOnce(true).setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open)
            .setAutoCancel(true).build())
    }
}

@Composable
internal fun ChatTools(page:String,server:String,token:String,channel:String,messages:List<MessageItem>,
    change:(String)->Unit,wall:()->Unit,jump:(String)->Unit,pinsChanged:()->Unit) {
    val ctx=LocalContext.current
    val api=remember(server) {MattermostApi(server)}
    val scope=rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<HistoryHit>()) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<HistoryHit?>(null) }
    val pins=page=="pins"
    val audio=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            chooseSound(ctx,channel,uri,"Свой файл")
            change("")
        }.onFailure { error="Не удалось открыть файл. Выберите локальную мелодию." }
    }
    LaunchedEffect(query,page) {
        error=""
        val term=query.trim()
        if(!pins && (page!="search" || term.isEmpty())) { results=emptyList();searching=false;return@LaunchedEffect }
        results=messages.asReversed().filter { if(pins) it.pinned else it.text.contains(term,true) }
            .map {HistoryHit(it.postId,it.summary(),it.createdAt)}
        searching=true
        if(!pins) delay(400)
        try {
            val found=linkedMapOf<String,HistoryHit>()
            var before=""
            while(isActive) {
                val batch=withContext(Dispatchers.IO) {api.history(channel,token,pins,before)}
                for(hit in batch) if(pins || hit.text.contains(term,true) || hit.text.displayEmoji().contains(term,true)) found[hit.id]=hit
                results=found.values.toList()
                if(pins || batch.isEmpty() || batch.last().id==before) break
                before=batch.last().id
                delay(120)
            }
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {error="История загружена не полностью. Проверьте подключение."}
        finally {searching=false}
    }
    val detail=selected
    GlassPrompt(onDismissRequest={if(detail!=null) selected=null else change("")},
        title={Text(when {detail!=null->"Сообщение";pins->"Закреплённые";page=="search"->"Поиск в чате";page=="tone"->"Звук чата";else->"Настройки чата"})},
        text={Column(Modifier.fillMaxWidth()) {
            when {
                detail!=null -> {
                    LazyColumn(Modifier.heightIn(max=320.dp)) {item { Text(detail.text.displayEmoji()) }}
                    if(messages.any {it.postId==detail.id}) TextButton(onClick={change("");jump(detail.id)}) {Text("Перейти к сообщению")}
                    if(pins) TextButton(onClick={scope.launch {
                        try {
                            withContext(Dispatchers.IO) {api.setPinned(detail.id,false,token)}
                            pinsChanged();change("")
                        } catch(e:Exception) { error="Не удалось открепить сообщение" }
                    }}) {Text("Открепить")}
                }
                page=="menu" -> {
                    TextButton(onClick={change("pins")}) {Text("Закреплённые сообщения")}
                    TextButton(onClick={change("tone")}) {Text("Звук уведомлений")}
                    TextButton(onClick={change("");wall()}) {Text("Фон чата")}
                }
                page=="tone" -> {
                    Text("Сейчас · "+sounds(ctx).getString("$channel-title","Системный"),fontSize=13.sp)
                    TextButton(onClick={chooseSound(ctx,channel,null,"");change("")}) {Text("Системный")}
                    listOf("retro_gnome" to "Ретро · Гномик", "retro_echo" to "Ретро · Ой-ой","retro_bell" to "Ретро · Звонок","retro_pop" to "Ретро · Капля").forEach { (file,name) ->
                        TextButton(onClick={
                            chooseSound(ctx,channel,Uri.parse("android.resource://"+ctx.packageName+"/raw/"+file),name)
                            change("")
                        }) {Text(name)}
                    }
                    TextButton(onClick={audio.launch(arrayOf("audio/*"))}) {Text("Выбрать аудиофайл")}
                }
                else -> {
                    if(!pins) OutlinedTextField(query,{query=it},singleLine=true,placeholder={Text("Найти сообщение")})
                    if(searching) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=8.dp))
                    if(!searching && results.isEmpty() && (pins || query.isNotBlank())) Text(if(pins) "Нет закреплённых сообщений" else "Ничего не найдено")
                    LazyColumn(Modifier.heightIn(max=350.dp)) {
                        items(results,key={it.id}) { hit ->
                            Column(Modifier.fillMaxWidth().clickable { selected=hit }.padding(vertical=10.dp)) {
                                Text(SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(Date(hit.time)),fontSize=12.sp,color=MaterialTheme.colorScheme.primary)
                                Text(hit.text.displayEmoji(),maxLines=3)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
            if(error.isNotEmpty()) Text(error,color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={TextButton(onClick={if(detail!=null) selected=null else change("")}) {Text(if(detail!=null) "Назад" else "Закрыть")}})
}

private val symbols = buildMap {
    for (row in """
🌐 globe_with_meridians
🌍 earth_africa
🌎 earth_americas
🌏 earth_asia
🎮 video_game
🕹️ joystick
🎯 dart
🖥️ desktop_computer desktop
💻 computer laptop
📱 iphone mobile_phone
📞 telephone_receiver
☎️ phone telephone
📊 bar_chart
📈 chart_with_upwards_trend
📉 chart_with_downwards_trend
📋 clipboard
📝 memo pencil
📄 page_facing_up
📁 file_folder
📂 open_file_folder
📅 date calendar
🕒 clock3
⏰ alarm_clock
⏱️ stopwatch
⏳ hourglass_flowing_sand
📌 pushpin
📍 round_pushpin
📎 paperclip
🔗 link
🔍 mag
🔎 mag_right
🔔 bell
🔕 no_bell
📣 mega
📢 loudspeaker
📡 satellite_antenna
📶 signal_strength
🔒 lock
🔓 unlock
🛡️ shield
🛠️ hammer_and_wrench
🔧 wrench
⚙️ gear
🤖 robot robot_face
👤 bust_in_silhouette
👥 busts_in_silhouette
🏢 office
🏠 house
🏆 trophy
🥇 first_place_medal 1st_place_medal
🥈 second_place_medal 2nd_place_medal
🥉 third_place_medal 3rd_place_medal
🔝 top
🔢 1234
1️⃣ one
2️⃣ two
3️⃣ three
4️⃣ four
5️⃣ five
6️⃣ six
7️⃣ seven
8️⃣ eight
9️⃣ nine
0️⃣ zero
⚠️ warning
🚨 rotating_light
🚫 no_entry_sign
⛔ no_entry
🛑 stop_sign octagonal_sign
❌ x
❎ negative_squared_cross_mark
✅ white_check_mark
✔️ heavy_check_mark
☑️ ballot_box_with_check
ℹ️ information_source
❗ exclamation heavy_exclamation_mark
❓ question
‼️ bangbang
🔴 red_circle
🟡 yellow_circle large_yellow_circle
🟢 green_circle large_green_circle
🟠 orange_circle large_orange_circle
🔵 large_blue_circle blue_circle
🔹 small_blue_diamond
🔸 small_orange_diamond
➡️ arrow_right
⬅️ arrow_left
⬆️ arrow_up
⬇️ arrow_down
🔄 arrows_counterclockwise
⚡ zap
💡 bulb
🚀 rocket
🚗 car red_car
🔥 fire
⭐ star
🎉 tada
💯 100
👍 +1 thumbsup
👎 -1 thumbsdown
🙏 pray
👏 clap
🤝 handshake
👌 ok_hand
👋 wave
💪 muscle
👀 eyes
👉 point_right
👇 point_down
❤️ heart red_heart
💚 green_heart
💙 blue_heart
😁 grin
😀 grinning
😃 smiley
😄 smile
😊 blush
🙂 slightly_smiling_face
😉 wink
😂 joy
🤣 rofl rolling_on_the_floor_laughing
😅 sweat_smile
😎 sunglasses
😍 heart_eyes
😘 kissing_heart
🤔 thinking thinking_face
😢 cry
😭 sob
😡 rage
😮 open_mouth
🤷 shrug
🤦 facepalm
""".trim().lines()) {
        val fields = row.split(' ')
        for (alias in fields.drop(1)) put(alias, fields.first())
    }
}
private val shortcode = Regex("```[\\s\\S]*?```|`[^`\\n]*`|https?://\\S+|:([a-zA-Z0-9_+-]+):")
private val messageToken = Regex(shortcode.pattern + """|(?<![\p{L}\p{N}_*\\])\*\*([^*\n]+)\*\*(?![\p{L}\p{N}_*])|(?<![\p{L}\p{N}_*\\])\*([0-9][0-9 .,:%/-]*)\*(?![\p{L}\p{N}_*])""")

internal fun String.displayEmoji(): String {
    if (':' !in this && '*' !in this) return this
    return messageToken.replace(this) { m ->
        m.groups[2]?.value ?: m.groups[3]?.value ?: symbols[m.groupValues[1]] ?: m.value
    }
}
