package ru.example.teamchat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.util.Calendar

internal data class Hit(val id:String,val channel:String,val text:String,val date:Long)
internal fun stamp(ms:Long)=java.text.SimpleDateFormat("dd.MM.yyyy HH:mm",java.util.Locale.getDefault()).format(java.util.Date(ms))
internal class Shelf(ctx:android.content.Context,key:String) {
    private val prefs=ctx.getSharedPreferences("shelf-"+java.util.UUID.nameUUIDFromBytes(key.toByteArray()),0)
    var groups by mutableStateOf(prefs.all.keys.filter { it.startsWith("f:") }.associate { it.drop(2) to prefs.getStringSet(it,null).orEmpty().toSet() })
    var archived by mutableStateOf(prefs.getStringSet("archive",null).orEmpty().toSet())
    fun archive(id:String) {
        archived=if(id in archived) archived-id else archived+id
        prefs.edit().putStringSet("archive",archived).apply()
    }
    fun folder(name:String,ids:Set<String>?) {
        groups=if(ids==null) groups-name else groups+(name to ids)
        prefs.edit().putStringSet("f:"+name,ids).apply()
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun FolderDialog(shelf:Shelf,initial:String,chats:List<ChatItem>,close:(String)->Unit) {
    var name by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    var ids by remember { mutableStateOf(shelf.groups[initial].orEmpty()) }
    var confirm by remember { mutableStateOf(false) }
    val c=MaterialTheme.colorScheme
    val shape=androidx.compose.foundation.shape.RoundedCornerShape(topStart=30.dp,topEnd=30.dp)
    val clean=name.trim()
    val duplicate=clean!=initial && (clean in shelf.groups || clean in listOf("Все","Личные","Каналы","Архив"))
    ModalBottomSheet(onDismissRequest={close(initial)},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        shape=shape,dragHandle=null,containerColor=androidx.compose.ui.graphics.Color.Transparent,
        scrimColor=androidx.compose.ui.graphics.Color.Black.copy(alpha=.28f)) {
        Surface(color=c.surface.copy(alpha=.92f),shape=shape,border=glassEdge()) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(.85f).imePadding()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.primary.copy(alpha=.09f),androidx.compose.ui.graphics.Color.Transparent)))
                .padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Папка чатов · "+ids.size,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    TextButton(onClick={close(initial)}){Text("Отмена")}
                }
                OutlinedTextField(name,{name=it.take(28)},Modifier.fillMaxWidth(),
                    shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),isError=duplicate,
                    label={Text(if(duplicate)"Название занято" else "Название")},singleLine=true)
                TextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Найти чат")},
                    shape=androidx.compose.foundation.shape.CircleShape,
                    colors=TextFieldDefaults.colors(focusedIndicatorColor=androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor=androidx.compose.ui.graphics.Color.Transparent))
                LazyColumn(Modifier.weight(1f)) {
                    val options=chats.filter{it.name.contains(query.trim(),true) && it.id !in shelf.archived}
                    if(options.isEmpty())item { Text("Чаты не найдены",Modifier.padding(12.dp)) }
                    items(options,key={it.id}) { chat ->
                        Surface(checked=chat.id in ids,onCheckedChange={ids=if(it) ids+chat.id else ids-chat.id},
                            shape=androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            color=if(chat.id in ids)c.primary.copy(alpha=.10f) else androidx.compose.ui.graphics.Color.Transparent) {
                            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).padding(horizontal=10.dp),
                                verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(chat.id in ids,null)
                                Text(chat.name,Modifier.padding(start=12.dp),maxLines=2)
                            }
                        }
                    }
                }
                Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    if(initial.isNotEmpty()) TextButton(onClick={
                        if(confirm){shelf.folder(initial,null);close("")} else confirm=true
                    }){Text(if(confirm)"Удалить папку?" else "Удалить",color=c.error)}
                    Button(enabled=clean.isNotEmpty() && !duplicate,modifier=Modifier.weight(1f),onClick={
                        if(initial.isNotEmpty() && initial!=clean) shelf.folder(initial,null)
                        shelf.folder(clean,ids);close(clean)
                    }){Text("Сохранить")}
                }
            }
        }
    }
}
@Composable internal fun GlobalSearch(server:String,token:String,chats:List<ChatItem>,initial:String,open:(ChatItem,String)->Unit,close:()->Unit) {
    var term by remember { mutableStateOf(initial) }
    var hits by remember { mutableStateOf(emptyList<Hit>()) }
    var page by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var more by remember { mutableStateOf(false) }
    LaunchedEffect(term,page) {
        if(page==0) hits=emptyList()
        more=false
        if(term.isBlank()){status="";return@LaunchedEffect}
        status="Поиск…";delay(450)
        try {
            val result=withContext(Dispatchers.IO){ MattermostApi(server).searchEverywhere(term.trim(),page,token) }
            hits=(hits+result).distinctBy { it.id }
            more=result.size>=40
            status=if(hits.isEmpty()) "Ничего не найдено" else ""
        } catch(e:CancellationException){throw e} catch(_:Exception){status="Поиск недоступен. Проверьте подключение."}
    }
    AlertDialog(onDismissRequest=close,title={Text("Поиск по сообщениям")},text={
        Column {
            OutlinedTextField(term,{page=0;term=it},singleLine=true,label={Text("Во всех чатах")})
            if(status.isNotBlank()) Text(status,Modifier.padding(8.dp))
            LazyColumn(Modifier.heightIn(max=400.dp)) {
                items(hits){h->
                    val c=chats.firstOrNull { it.channelId==h.channel }
                    Column(Modifier.fillMaxWidth().clickable(enabled=c!=null){c?.let {open(it,h.id)}}.padding(vertical=10.dp)){
                        Text(c?.name ?: "Чат вне списка",color=MaterialTheme.colorScheme.primary)
                        Text(h.text,maxLines=4)
                        Text(stamp(h.date),style=MaterialTheme.typography.labelSmall)
                    }
                    HorizontalDivider()
                }
                if(more)item {TextButton(onClick={more=false;page++}){Text("Ещё")}}
            }
        }
    },confirmButton={TextButton(onClick=close){Text("Закрыть")}})
}
