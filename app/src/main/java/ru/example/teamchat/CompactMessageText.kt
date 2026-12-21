package ru.example.teamchat

import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

// Keep the clock and receipt together, outside the link-bearing message text.
@Composable
internal fun CompactMessageText(message: MessageItem, sizeSp: Int, ink: Color) {
    val context = LocalContext.current
    val body = remember(message.text, context) { chatLinks(message.text, context) }
    val style = LocalTextStyle.current.copy(
        color = ink, fontSize = sizeSp.sp, lineHeight = (sizeSp + 5).sp,
        textAlign = TextAlign.Left, lineBreak = LineBreak.Simple
    )
    val measurer = rememberTextMeasurer(cacheSize = 2)
    val stampColor = ink.copy(alpha = .92f)
    Layout(content = {
        Text(body, style = style)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(message.time, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, color = stampColor)
            if (message.mine) ReceiptIcon(message.read, ink)
        }
    }) { parts, bounds ->
        val limit = bounds.maxWidth
        val stamp = parts[1].measure(Constraints(maxWidth = limit))
        val gap = 7.dp.roundToPx()
        val measured = measurer.measure(body, style, constraints = Constraints(maxWidth = limit))
        val last = measured.lineCount - 1
        fun right(line: Int) = ceil(measured.getLineRight(line)).toInt().coerceIn(0, limit)
        val longest = (0..last).maxOf { right(it) }
        val tail = right(last)
        val inline = tail + gap + stamp.width <= limit &&
            measured.getLineBottom(last) - measured.getLineTop(last) >= stamp.height
        // A spare pixel prevents fractional glyph advances from wrapping again.
        val textWidth = (longest + 1).coerceIn(1, limit.coerceAtLeast(1))
        val content = parts[0].measure(Constraints(maxWidth = textWidth))
        val sameLine = inline && content.height == measured.size.height
        val needed = if (sameLine) tail + gap + stamp.width else stamp.width
        val width = maxOf(content.width, needed).coerceIn(bounds.minWidth, limit)
        val height = content.height + if (sameLine) 0 else stamp.height
        layout(width, height) {
            content.place(0, 0)
            stamp.place(width - stamp.width, height - stamp.height)
        }
    }
}
