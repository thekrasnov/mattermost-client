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
@Composable internal fun FolderDialog(shelf:Shelf,initial:String,chats:List<ChatItem>,close:(String)->Unit) {
    var name by remember { mutableStateOf(initial) }
    var ids by remember { mutableStateOf(shelf.groups[initial].orEmpty()) }
    AlertDialog(onDismissRequest={close(initial)},title={Text("Папка чатов")},text={
        Column {
            OutlinedTextField(name,{name=it.take(28)},label={Text("Название")},singleLine=true)
            LazyColumn(Modifier.heightIn(max=300.dp)) {
                items(chats) { c ->
                    Row(Modifier.fillMaxWidth().clickable {ids=if(c.id in ids) ids-c.id else ids+c.id}.padding(vertical=10.dp)) {
                        Checkbox(c.id in ids,null)
                        Text(c.name,Modifier.padding(start=10.dp))
                    }
                }
            }
        }
    },confirmButton={TextButton(enabled=name.isNotBlank() && (name.trim()==initial || name.trim() !in shelf.groups),onClick={
        if(initial.isNotEmpty() && initial!=name.trim()) shelf.folder(initial,null)
        shelf.folder(name.trim(),ids);close(name.trim())
    }){Text("Сохранить")}},dismissButton={if(initial.isNotEmpty()) TextButton(onClick={shelf.folder(initial,null);close("")}){Text("Удалить папку")}})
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
