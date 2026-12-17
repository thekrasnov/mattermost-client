package ru.example.teamchat

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

internal val panelShape=RoundedCornerShape(28.dp)
internal val sheetCorners=RoundedCornerShape(topStart=30.dp,topEnd=30.dp)
internal val panelScrim=Color.Black.copy(alpha=.28f)

@Composable internal fun panelTint(bar:Boolean=false):Color {
    val c=MaterialTheme.colorScheme
    val dark=c.surface.luminance()<.4f
    return c.surface.copy(alpha=when {
        bar && dark -> .82f
        bar -> .74f
        dark -> .94f
        else -> .91f
    })
}

@Composable
internal fun GlassPrompt(
    onDismissRequest:()->Unit,
    confirmButton:@Composable ()->Unit,
    dismissButton:(@Composable ()->Unit)?=null,
    title:(@Composable ()->Unit)?=null,
    text:(@Composable ()->Unit)?=null
) {
    val c=MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest=onDismissRequest,confirmButton=confirmButton,
        dismissButton=dismissButton,title=title,text=text,
        modifier=Modifier.border(glassEdge(),panelShape),
        shape=panelShape,containerColor=panelTint(),tonalElevation=0.dp,
        titleContentColor=c.onSurface,textContentColor=c.onSurface
    )
}

@Composable
internal fun GlassMenu(expanded:Boolean,onDismissRequest:()->Unit,
                       content:@Composable ColumnScope.()->Unit) {
    DropdownMenu(expanded=expanded,onDismissRequest=onDismissRequest,
        shape=RoundedCornerShape(22.dp),containerColor=panelTint(),
        tonalElevation=0.dp,shadowElevation=6.dp,border=glassEdge(),content=content)
}
