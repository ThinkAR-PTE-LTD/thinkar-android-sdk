package com.thinkar.sample

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kotlin.math.roundToInt

// The few building blocks every screen shares, so each screen reads like the iOS sample's Form:
// a titled screen, sections of rows, and the same error row everywhere.

/** A screen with a title bar, a back arrow when [onBack] is given, and scrolling sections. */
@Composable
fun FormScreen(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = actions,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Theme.Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Theme.Spacing.large),
            content = content,
        )
    }
}

/** A group of rows under an optional [header], with an optional note under it. */
@Composable
fun Section(header: String? = null, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small)) {
        if (header != null) {
            Text(header, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = Theme.Spacing.large, vertical = Theme.Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small),
                content = content,
            )
        }
        if (footer != null) {
            Text(footer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A label with its value on the right. */
@Composable
fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = Theme.Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Plain, secondary text in a section. */
@Composable
fun NoteRow(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, color = color, modifier = Modifier.padding(vertical = Theme.Spacing.small))
}

/** A row that does one thing when tapped. */
@Composable
fun ActionRow(text: String, enabled: Boolean = true, destructive: Boolean = false, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth(),
            color = if (destructive && enabled) Theme.error else Color.Unspecified,
        )
    }
}

/** An on/off row. */
@Composable
fun SwitchRow(label: String, checked: Boolean, detail: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

/** One of a few [choices], shown by name; [onSelect] hears the one picked. */
@Composable
fun <T> ChoiceRow(label: String, choices: List<Pair<T, String>>, selected: T, enabled: Boolean = true, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { open = true }
                .padding(vertical = Theme.Spacing.medium),
        ) {
            Text(label, modifier = Modifier.weight(1f))
            Text(
                choices.firstOrNull { it.first == selected }?.second ?: selected.toString(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { (value, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    open = false
                    onSelect(value)
                })
            }
        }
    }
}

/** A number in [range] with − and + buttons. */
@Composable
fun StepperRow(label: String, value: Int, range: IntRange, step: Int = 1, enabled: Boolean = true, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        TextButton(onClick = { onChange((value - step).coerceIn(range)) }, enabled = enabled && value > range.first) { Text("−") }
        TextButton(onClick = { onChange((value + step).coerceIn(range)) }, enabled = enabled && value < range.last) { Text("+") }
    }
}

/** A 0–100 slider that sends its value once, when the finger lifts. */
@Composable
fun LevelSlider(title: String, level: Int, enabled: Boolean = true, onChange: (Int) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    Column {
        ValueRow(title, "${(dragging ?: level.toFloat()).roundToInt()}")
        Slider(
            value = dragging ?: level.toFloat(),
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onChange(it.roundToInt()) }
                dragging = null
            },
            valueRange = 0f..100f,
            enabled = enabled,
        )
    }
}

/** A text field filling the row. */
@Composable
fun TextRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    secret: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth(),
    )
}

/** A whole number in [range], typed in; out-of-range or empty input is pulled back into it. */
@Composable
fun NumberRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { typed -> onChange((typed.filter(Char::isDigit).toIntOrNull() ?: range.first).coerceIn(range)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The last error of a [CallStatus], as a row. Shows nothing when there is none. */
@Composable
fun CallErrorRow(status: CallStatus) {
    val error = status.error ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Theme.Spacing.medium)) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = Theme.error)
        Text(error, color = Theme.error)
    }
}
