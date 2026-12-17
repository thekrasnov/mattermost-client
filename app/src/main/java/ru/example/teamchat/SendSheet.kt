package ru.example.teamchat
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val shortDate = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("ru"))
private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("ru"))
private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

@Composable
private fun Wheel(state:PagerState, name:String, modifier:Modifier, label:(Int)->String) {
    val scope=rememberCoroutineScope()
    val colors=MaterialTheme.colorScheme
    VerticalPager(state=state, modifier=modifier.height(220.dp).semantics {
        contentDescription=name
        stateDescription=label(state.currentPage)
    }, contentPadding=PaddingValues(vertical=88.dp), pageSize=PageSize.Fixed(44.dp)) { page ->
        val distance=abs(page-state.currentPage-state.currentPageOffsetFraction)
        val active=distance<.5f
        Box(Modifier.fillMaxSize().clickable { scope.launch { state.animateScrollToPage(page) } },
            contentAlignment=Alignment.Center) {
            Text(label(page),maxLines=1,overflow=TextOverflow.Ellipsis,
                fontSize=if(active)18.sp else 16.sp,
                fontWeight=if(active)FontWeight.SemiBold else FontWeight.Normal,
                color=if(active) colors.onSurface else colors.onSurface.copy(alpha=(.90f-distance*.31f).coerceIn(.18f,.75f)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SendSheet(poll:Boolean,draft:String,valid:Boolean,close:()->Unit,
                       send:(Long,Boolean)->Unit, pollFields:@Composable ()->Unit) {
    val c=MaterialTheme.colorScheme
    val shape=sheetCorners
    var later by rememberSaveable { mutableStateOf(false) }
    var quiet by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while(true) {
            now=System.currentTimeMillis()
            delay(60000L-now%60000L)
        }
    }
    val zone=ZoneId.systemDefault()
    val start=rememberSaveable { System.currentTimeMillis() }
    val base=Instant.ofEpochMilli(start).atZone(zone)
    val today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val initial=base.plusMinutes(10)
    val day=rememberPagerState(if(initial.toLocalDate()==base.toLocalDate())0 else 1){36525}
    val hour=rememberPagerState(initial.hour){24}
    val minute=rememberPagerState(initial.minute){60}
    fun date(index:Int)=base.toLocalDate().plusDays(index.toLong())
    fun title(d:LocalDate)=when(d){
        today -> "Сегодня"
        today.plusDays(1) -> "Завтра"
        else -> d.format(if(d.year==today.year)shortDate else fullDate)
    }
    val chosenDay=date(day.currentPage)
    val local=chosenDay.atTime(hour.currentPage,minute.currentPage)
    val due=zone.rules.getValidOffsets(local).map { local.toInstant(it).toEpochMilli() }
        .firstOrNull { it>now }
    val moving=day.isScrollInProgress || hour.isScrollInProgress || minute.isScrollInProgress
    val caption=when {
        !later && quiet -> "Отправить без звука"
        !later -> "Отправить"
        due==null -> "Выберите будущее время"
        else -> "Отправить "+title(chosenDay).lowercase()+" в "+local.format(clock)
    }
    ModalBottomSheet(onDismissRequest=close, sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=Color.Transparent,shape=shape,dragHandle=null,scrimColor=panelScrim) {
        Surface(color=panelTint(),contentColor=c.onSurface,shape=shape,border=glassEdge()) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .background(Brush.verticalGradient(listOf(c.primary.copy(alpha=.10f),Color.Transparent)))
                .padding(horizontal=18.dp).padding(bottom=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top=10.dp).size(38.dp,4.dp)
                    .background(c.onSurface.copy(alpha=.26f),CircleShape))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(poll)"Опрос" else if(later)"Отправить позже" else "Отправка сообщения",
                        Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold)
                    IconButton(onClick=close,modifier=Modifier.background(c.surface.copy(alpha=.65f),CircleShape)){
                        GlassIcon(Icons.TwoTone.Close,"Закрыть")
                    }
                }
                if(poll) pollFields() else {
                    Text(draft,Modifier.fillMaxWidth().background(c.surface.copy(alpha=.6f),RoundedCornerShape(16.dp))
                        .padding(horizontal=14.dp,vertical=10.dp),maxLines=2,overflow=TextOverflow.Ellipsis)
                    Row(Modifier.fillMaxWidth().background(c.surfaceVariant.copy(alpha=.65f),CircleShape).padding(4.dp)) {
                        listOf("Сейчас","Позже").forEachIndexed { index,name ->
                            val active=later==(index==1)
                            Surface(onClick={later=index==1},shape=CircleShape,
                                modifier=Modifier.weight(1f).semantics { this.selected = active },
                                color=if(active)c.primary else Color.Transparent,
                                contentColor=if(active)c.onPrimary else c.onSurface) {
                                Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.Center) {
                                    Text(name,fontWeight=FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(visible=later) {
                    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(44.dp).background(c.primary.copy(alpha=.14f),RoundedCornerShape(15.dp))
                            .border(1.dp,c.primary.copy(alpha=.23f),RoundedCornerShape(15.dp)))
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Wheel(day,"Дата",Modifier.weight(2.4f)){ title(date(it)) }
                            Wheel(hour,"Часы",Modifier.weight(1f)){ it.toString().padStart(2,'0') }
                            Text(":",fontSize=18.sp,fontWeight=FontWeight.Bold)
                            Wheel(minute,"Минуты",Modifier.weight(1f)){ it.toString().padStart(2,'0') }
                        }
                    }
                }
                Surface(checked=quiet,onCheckedChange={quiet=it},shape=RoundedCornerShape(20.dp),
                    color=c.surface.copy(alpha=.7f),border=glassEdge()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        GlassIcon(if(quiet)Icons.TwoTone.NotificationsOff else Icons.TwoTone.Notifications,null,tint=c.primary)
                        Text("Без звука",Modifier.weight(1f),fontWeight=FontWeight.Medium)
                        Switch(checked=quiet,onCheckedChange=null)
                    }
                }
                if(quiet) Text("Без звука в ГК Боливар для Android с версии 0.6.27. Другие клиенты могут подать сигнал.",
                    fontSize=12.sp,lineHeight=16.sp,color=c.onSurfaceVariant)
                if(later) Text("По времени телефона. Для отправки нужна сеть, возможна задержка.",
                    fontSize=12.sp,lineHeight=16.sp,color=c.onSurfaceVariant)
                Button(onClick={
                    now=System.currentTimeMillis()
                    if(!later) send(0L,quiet)
                    else if(!moving && due!=null && due>now) send(due,quiet)
                },enabled=valid && (!later || (!moving && due!=null)),
                    modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
                    Text(caption,fontWeight=FontWeight.SemiBold,fontSize=16.sp)
                }
            }
        }
    }
}
