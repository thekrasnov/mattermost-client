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

internal val numbers=listOf("one","two","three","four","five","six")
internal const val POLL="📊 Опрос · "
internal fun optionsOf(text:String):List<String> {
    if(!text.startsWith(POLL)) return emptyList()
    val rows=text.lines().drop(1)
    if(rows.size !in 2..6 || rows.indices.any { !rows[it].startsWith("${it+1}. ") }) return emptyList()
    return rows
}

@Composable internal fun SendDialog(poll:Boolean,draft:String,close:()->Unit,submit:(String,Long,Boolean)->Unit) {
    val context=LocalContext.current
    var date by remember { mutableLongStateOf(0L) }
    var quiet by remember { mutableStateOf(false) }
    var question by remember { mutableStateOf(draft.replace('\n',' ').take(180)) }
    val choices=remember { mutableStateListOf("","") }
    val rows=choices.map{it.trim()}
    val valid=if(poll) question.isNotBlank() && rows.all{it.isNotBlank()} && rows.distinct().size==rows.size else draft.isNotBlank()
    AlertDialog(onDismissRequest=close,title={Text(if(poll)"Опрос" else "Параметры отправки")},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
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
            } else {
                Text(draft,maxLines=3)
                TextButton(onClick={
                    val cal=Calendar.getInstance().apply {add(Calendar.MINUTE,10)}
                    android.app.DatePickerDialog(context,{_,y,m,d->
                        android.app.TimePickerDialog(context,{_,h,min->
                            cal.set(y,m,d,h,min,0); cal.set(Calendar.MILLISECOND,0)
                            if(cal.timeInMillis>System.currentTimeMillis()) date=cal.timeInMillis
                            else android.widget.Toast.makeText(context,"Выберите время в будущем",0).show()
                        },cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show()
                    },cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).apply {
                        datePicker.minDate=System.currentTimeMillis()
                    }.show()
                }){Text(if(date==0L)"Выбрать дату и время" else stamp(date))}
                if(date>0L){
                    Text("Отправка с этого телефона при наличии сети. Android может задержать доставку.")
                    TextButton(onClick={date=0}){Text("Сбросить время")}
                }
            }
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(quiet,{quiet=it});Text("Без звука")
            }
            if(quiet)Text("В ГК Боливар для Android 0.6.27 и новее. Другие клиенты могут подать сигнал.")
        }
    },confirmButton={TextButton(enabled=valid,onClick={
        if(date>0 && date<=System.currentTimeMillis()) {date=0;android.widget.Toast.makeText(context,"Выберите новое время",0).show()}
        else submit(if(poll) POLL+question.trim()+"\n"+rows.mapIndexed{i,v->"${i+1}. $v"}.joinToString("\n") else draft.trim(),date,quiet)
    }){Text(if(date>0)"Запланировать" else "Отправить")}},dismissButton={TextButton(onClick=close){Text("Отмена")}})
}
