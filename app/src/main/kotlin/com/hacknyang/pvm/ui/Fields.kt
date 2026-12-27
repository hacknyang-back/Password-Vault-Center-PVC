package com.hacknyang.pvm.ui

import android.os.Build
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

enum class FieldKind { PLAIN, MULTILINE, PASSWORD_HIDDEN, PASSWORD_SHOWN }

/**
 * Text input that goes through a keyboard app. A platform EditText is used instead of a Compose
 * text field so that every flag is set explicitly (spec 2.7):
 * - the keyboard is asked not to learn from or suggest what is typed,
 * - the field is never offered to autofill and never saved into instance state,
 * - passwords and notes are marked sensitive for accessibility services that are not real
 *   accessibility tools (Android 14 and later).
 * A keyboard app can ignore the request; that limit is stated in the threat model.
 */
@Composable
fun SecretField(
    label: String,
    value: String,
    kind: FieldKind,
    modifier: Modifier = Modifier,
    hint: String? = null,
    boxed: Boolean = true,
    onChange: (String) -> Unit,
) {
    val changed = rememberUpdatedState(onChange)
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    var focused by remember { mutableStateOf(false) }
    val root = LocalView.current
    // The keyboard must not stay up over the next page once the field is gone.
    DisposableEffect(Unit) {
        onDispose {
            root.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(root.windowToken, 0)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (boxed) Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
        Surface(
            shape = CardShape,
            color = if (boxed) MaterialTheme.colorScheme.surface else Color.Transparent,
            // White on the pale page shows where to type; the line comes only with the cursor.
            border = if (boxed && focused) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                EditText(context).apply {
                    isSaveEnabled = false
                    importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                    imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or EditorInfo.IME_FLAG_NO_EXTRACT_UI or
                        EditorInfo.IME_FLAG_NO_FULLSCREEN
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                    // The box is drawn around it; no underline of its own.
                    background = null
                    val side = ((if (boxed) 14 else 9) * resources.displayMetrics.density).toInt()
                    val height = ((if (boxed) 13 else 10) * resources.displayMetrics.density).toInt()
                    setPadding(side, height, side, height)
                    setOnFocusChangeListener { _, has -> focused = has }
                    contentDescription = label
                    if (hint != null) this.hint = hint
                    setText(value)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                        override fun afterTextChanged(s: Editable?) = changed.value(s?.toString() ?: "")
                    })
                }
            },
            update = { field ->
                field.setTextColor(textColor)
                field.setHintTextColor(hintColor)
                val type = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or when (kind) {
                    FieldKind.PLAIN -> 0
                    FieldKind.MULTILINE -> InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    FieldKind.PASSWORD_HIDDEN -> InputType.TYPE_TEXT_VARIATION_PASSWORD
                    FieldKind.PASSWORD_SHOWN -> InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                }
                if (field.inputType != type) {
                    val cursor = field.selectionEnd
                    field.inputType = type
                    field.setSelection(minOf(maxOf(cursor, 0), field.text.length))
                }
                if (kind == FieldKind.MULTILINE) field.minLines = 3
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && kind != FieldKind.PLAIN) {
                    field.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                }
                if (field.text.toString() != value) {
                    field.setText(value)
                    field.setSelection(field.text.length)
                }
            },
        )
        }
    }
}

/** The search box in the white header: page-coloured, no line. Same flags as every other field (no learning, no autofill). */
@Composable
fun SearchBox(label: String, hint: String, value: String, onChange: (String) -> Unit) {
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(LineIcons.Search, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            SecretField(label, value, FieldKind.PLAIN, Modifier.weight(1f), hint = hint, boxed = false, onChange = onChange)
        }
    }
}
