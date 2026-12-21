package ru.example.teamchat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val callTime=DateTimeFormatter.ofPattern("HH:mm")
private val callDay=DateTimeFormatter.ofPattern("d MMMM yyyy",Locale.forLanguageTag("ru"))
private fun CallRecord.inbound():Boolean? = incoming ?: when(result) {
    "Входящий","Пропущенный","Отклонённый","На другом устройстве" -> true
    "Исходящий" -> false
    else -> null
}
private fun callDuration(seconds:Long):String {
    val m=seconds/60
    return if(m>=60) "%d:%02d:%02d".format(m/60,m%60,seconds%60)
    else "%d:%02d".format(m,seconds%60)
}

@Composable
internal fun CallHistory(server:String,token:String?,me:String?,chats:List<ChatItem>,
                         padding:PaddingValues,open:(ChatItem)->Unit) {
    val ctx=LocalContext.current
    val c=MaterialTheme.colorScheme
    if(token==null || me==null) return
    key(server,me,token) {
        val revision by VoiceCalls.historyRevision.collectAsState()
        var history by remember { mutableStateOf<List<CallRecord>?>(null) }
        LaunchedEffect(revision) {
            history=withContext(Dispatchers.IO){ ChatCache(ctx,token,server).calls().sortedByDescending{it.date} }
        }
        var filter by rememberSaveable { mutableIntStateOf(0) }
        var query by rememberSaveable { mutableStateOf("") }
        var requested by remember { mutableStateOf<ChatItem?>(null) }
        val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ granted ->
            val target=requested
            requested=null
            if(target!=null && granted && VoiceCalls.line==null) VoiceCalls.start(ctx,Line(target,server,token,me))
            else if(!granted) VoiceCalls.problem="Разрешите доступ к микрофону для звонка"
        }
        val targets=chats.associateBy{it.id}
        val rows=history.orEmpty().filter { record ->
            val matches=when(filter){
                1 -> record.result=="Пропущенный"
                2 -> record.inbound()==true
                3 -> record.inbound()==false
                else -> true
            }
            matches && targets[record.channel]?.name.orEmpty().contains(query.trim(),ignoreCase=true)
        }
        val zone=ZoneId.systemDefault()
        val today=LocalDate.now(zone)
        val groups=rows.groupBy{Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate()}
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp)) {
            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,
                shape=CircleShape, placeholder={Text("Поиск по имени")},
                leadingIcon={GlassIcon(Icons.TwoTone.Search,null)},
                trailingIcon=if(query.isEmpty()) null else {{IconButton(onClick={query=""}){GlassIcon(Icons.TwoTone.Close,"Очистить")}}},
                colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=panelTint(),focusedContainerColor=panelTint(),
                    focusedTextColor=c.onSurface,unfocusedTextColor=c.onSurface,
                    focusedPlaceholderColor=c.onSurfaceVariant,unfocusedPlaceholderColor=c.onSurfaceVariant,
                    unfocusedBorderColor=c.outline.copy(alpha=.22f)))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=10.dp),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Все","Пропущенные","Входящие","Исходящие").forEachIndexed { index,label ->
                    val active=filter==index
                    Surface(selected=active,onClick={filter=index},shape=CircleShape,border=glassEdge(),
                        color=if(active)c.primary else panelTint(bar=true),
                        contentColor=if(active)c.onPrimary else c.onSurface) {
                        Text(label,Modifier.padding(horizontal=14.dp,vertical=10.dp),fontSize=14.sp)
                    }
                }
            }
            if(history==null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            else if(rows.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center){
                Text(when {
                    query.isNotBlank() -> "Звонки не найдены"
                    filter==1 -> "Нет пропущенных звонков"
                    else -> "Здесь появятся звонки с этого устройства"
                },color=c.onSurfaceVariant)
            } else key(filter,query) {
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp),
                    contentPadding=PaddingValues(bottom=12.dp)){
                    groups.forEach { (day,records) ->
                        item { Text(when(day){
                            today -> "Сегодня"
                            today.minusDays(1) -> "Вчера"
                            else -> day.format(callDay)
                        },Modifier.padding(start=6.dp,top=8.dp,bottom=2.dp),fontWeight=FontWeight.Bold,color=c.onSurface) }
                        items(records) { record ->
                            val chat=targets[record.channel]
                            val missed=record.result=="Пропущенный"
                            val tint=if(missed)c.error else c.primary
                            val time=Instant.ofEpochMilli(record.date).atZone(zone).format(callTime)
                            Surface(shape=RoundedCornerShape(22.dp),color=panelTint(),contentColor=c.onSurface,border=glassEdge()) {
                                Row(Modifier.fillMaxWidth().padding(end=4.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Row(Modifier.weight(1f).clickable(enabled=chat!=null,onClickLabel="Открыть чат"){
                                        chat?.let(open)
                                    }.padding(horizontal=10.dp,vertical=12.dp),
                                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                        Box(Modifier.size(42.dp).background(tint.copy(alpha=.11f),CircleShape),contentAlignment=Alignment.Center){
                                            Text(chat?.initials?.take(2)?:"—",fontWeight=FontWeight.Bold,color=tint)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(chat?.name?:"Чат недоступен",maxLines=1,overflow=TextOverflow.Ellipsis,
                                                fontWeight=FontWeight.SemiBold,color=if(missed)c.error else c.onSurface)
                                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                                GlassIcon(when {
                                                    missed -> Icons.TwoTone.CallMissed
                                                    record.inbound()==true -> Icons.TwoTone.CallReceived
                                                    record.inbound()==false -> Icons.TwoTone.CallMade
                                                    else -> Icons.TwoTone.Call
                                                },null,Modifier.size(16.dp),tint=tint)
                                                Text(record.result+if(record.seconds>0)" · "+callDuration(record.seconds) else "",
                                                    fontSize=13.sp,lineHeight=16.sp,color=if(missed)c.error else c.onSurface)
                                            }
                                        }
                                        Text(time,fontSize=13.sp,color=c.onSurface)
                                    }
                                    if(chat!=null && chat.peerId!=null) IconButton(enabled=requested==null && VoiceCalls.line==null,
                                        onClick={requested=chat;permission.launch(Manifest.permission.RECORD_AUDIO)}) {
                                        GlassIcon(Icons.TwoTone.Call,"Перезвонить "+chat.name,tint=tint)
                                    }
                                }
                            }
                        }
                    }
                    item {Text("Последние 100 звонков на этом устройстве",Modifier.padding(10.dp),fontSize=12.sp,color=c.onSurfaceVariant)}
                }
            }
        }
    }
}
