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

internal val numbers=listOf("one","two","three","four","five","six")
internal const val POLL="📊 Опрос · "
internal fun optionsOf(text:String):List<String> {
    if(!text.startsWith(POLL)) return emptyList()
    val rows=text.lines().drop(1)
    if(rows.size !in 2..6 || rows.indices.any { !rows[it].startsWith("${it+1}. ") }) return emptyList()
    return rows
}

@Composable internal fun SendDialog(poll:Boolean,draft:String,close:()->Unit,submit:(String,Long,Boolean)->Unit) {
    var question by remember { mutableStateOf(draft.replace('\n',' ').take(180)) }
    val choices=remember { mutableStateListOf("","") }
    val rows=choices.map{it.trim()}
    val valid=if(poll) question.isNotBlank() && rows.all{it.isNotBlank()} && rows.distinct().size==rows.size else draft.isNotBlank()
    SendSheet(poll,draft,valid,close,{ due,quiet ->
        submit(if(poll) POLL+question.trim()+"\n"+rows.mapIndexed{i,v->"${i+1}. $v"}.joinToString("\n") else draft.trim(),due,quiet)
    }) {
            if(poll) {
                Text("Голосование открытое. Можно отметить несколько вариантов. Голоса видны как реакции.")
                OutlinedTextField(question,{question=it.replace('\n',' ').take(180)},label={Text("Вопрос")},singleLine=true)
                choices.forEachIndexed { i,v ->
                    OutlinedTextField(v,{choices[i]=it.replace('\n',' ').take(100)},label={Text("Вариант "+(i+1))},singleLine=true)
                }
                Row {
                    if(rows.size<6) TextButton(onClick={choices.add("")}){Text("+ Вариант")}
                    if(rows.size>2) TextButton(onClick={choices.removeAt(rows.lastIndex)}){Text("Убрать")}
                }
            }
    }
}
