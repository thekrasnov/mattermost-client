package ru.example.teamchat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatFontSheet(size: Int, change: (Int) -> Unit, cancel: () -> Unit, save: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ModalBottomSheet(
        onDismissRequest = cancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent, dragHandle = null, shape = shape,
        scrimColor = Color.Black.copy(alpha = .28f)
    ) {
        Surface(color = c.surface.copy(alpha = .89f), contentColor = c.onSurface,
            shape = shape, border = glassEdge()) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .background(Brush.verticalGradient(listOf(c.primary.copy(alpha = .09f), Color.Transparent)))
                .padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp)
                    .size(38.dp, 4.dp).background(c.onSurface.copy(alpha = .26f), CircleShape))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Размер текста", Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("$size sp", Modifier.background(c.primary.copy(alpha = .12f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp), color = c.primary, fontWeight = FontWeight.Bold)
                }
                Text("В переписке и при наборе", color = c.onSurfaceVariant, fontSize = 14.sp)
                Surface(Modifier.padding(vertical = 16.dp).align(Alignment.End),
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                    color = c.primaryContainer.copy(alpha = .9f), contentColor = c.onPrimaryContainer) {
                    Text("Привет! Как дела?", Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        fontSize = size.sp, lineHeight = (size + 5).sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("А", fontSize = 13.sp, color = c.onSurfaceVariant)
                    Slider(value = size.toFloat(), onValueChange = { change(it.roundToInt()) },
                        valueRange = 13f..24f, steps = 10,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp).semantics {
                            contentDescription = "Размер текста"
                            stateDescription = "$size sp"
                        },
                        thumb = {
                            Surface(modifier = Modifier.size(28.dp), shape = CircleShape, shadowElevation = 4.dp,
                                color = Color.White, border = BorderStroke(2.dp, c.primary)) {
                                Box(Modifier.padding(8.dp).background(c.primary, CircleShape))
                            }
                        },
                        track = {
                            Box(Modifier.fillMaxWidth().height(8.dp)
                                .background(c.onSurface.copy(alpha = .13f), CircleShape)) {
                                Box(Modifier.fillMaxWidth((size - 13) / 11f).fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(c.primary.copy(alpha = .65f), c.primary)), CircleShape))
                            }
                        })
                    Text("А", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { change(16) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("По умолчанию · 16 sp")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = cancel, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    Button(onClick = save, modifier = Modifier.weight(1f)) { Text("Сохранить") }
                }
            }
        }
    }
}
