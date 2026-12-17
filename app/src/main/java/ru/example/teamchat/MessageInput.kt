package ru.example.teamchat

import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged

// Native editable text keeps Android's spelling spans and suggestion menu.
@Composable
internal fun MessageInput(value: String, modifier: Modifier, lines: Int, sizeSp: Int = 16, onChange: (String) -> Unit) {
    val callback = rememberUpdatedState(onChange)
    val colors = MaterialTheme.colorScheme
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EditText(context).apply {
                isSaveEnabled = false // Drafts belong to the channel.
                background = null
                setPadding(0, 0, 0, 0)
                minimumHeight = 0
                minHeight = 0
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                hint = "Сообщение"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE
                maxLines = lines
                doAfterTextChanged { if (tag != true) callback.value(it.toString()) }
            }
        },
        update = { field ->
            field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
            field.setTextColor(colors.onSurface.toArgb())
            field.setHintTextColor(colors.onSurfaceVariant.toArgb())
            // Leave IME composition, spelling suggestions and the cursor intact while typing.
            if (field.text.toString() != value) {
                field.tag = true
                try {
                    field.setText(value)
                    field.setSelection(value.length)
                } finally {
                    field.tag = null
                }
            }
        }
    )
}
