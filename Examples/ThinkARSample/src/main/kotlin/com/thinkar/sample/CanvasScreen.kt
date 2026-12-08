package com.thinkar.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassCanvas
import com.thinkar.kit.GlassClient

/** Canvas mode: draw text, a box and a line on the glass display, each from its own fields, or a whole sample drawing at once. */
@Composable
fun CanvasScreen(onBack: () -> Unit) {
    val canvas = GlassClient.shared.canvas
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    val idle = !call.isRunning
    val send: (suspend () -> Unit) -> Unit = { work -> scope.send(call, work) }
    val width = 0..GlassCanvas.WIDTH
    val height = 0..GlassCanvas.HEIGHT

    FormScreen("Canvas", onBack) {
        Section(
            "Canvas",
            footer = "The display becomes a ${GlassCanvas.WIDTH} × ${GlassCanvas.HEIGHT} surface, origin top left. An Ultra needs its canvas firmware; without it, Start fails.",
        ) {
            ActionRow("Start canvas", enabled = idle) { send { canvas.enter() } }
            ActionRow("Stop canvas", enabled = idle) { send { canvas.exit() } }
            ActionRow("Clear", enabled = idle) { send { canvas.clear() } }
        }

        Section("Text", footer = "Size is for V1. The Ultra always draws 24-pixel text.") {
            var value by remember { mutableStateOf("Hello from the phone") }
            var x by remember { mutableIntStateOf(40) }
            var y by remember { mutableIntStateOf(40) }
            var size by remember { mutableIntStateOf(4) }
            TextRow("Text", value, { value = it })
            NumberRow("X", x, width) { x = it }
            NumberRow("Y", y, height) { y = it }
            StepperRow("Size: $size", size, 1..8) { size = it }
            ActionRow("Draw text", enabled = idle) { send { canvas.drawText(value, x, y, size = size) } }
        }

        Section("Box", footer = "Filled works on V1 only; the Ultra draws an outline.") {
            var x by remember { mutableIntStateOf(40) }
            var y by remember { mutableIntStateOf(120) }
            var boxWidth by remember { mutableIntStateOf(280) }
            var boxHeight by remember { mutableIntStateOf(160) }
            var lineWidth by remember { mutableIntStateOf(2) }
            var filled by remember { mutableStateOf(false) }
            NumberRow("X", x, width) { x = it }
            NumberRow("Y", y, height) { y = it }
            NumberRow("Width", boxWidth, 1..GlassCanvas.WIDTH) { boxWidth = it }
            NumberRow("Height", boxHeight, 1..GlassCanvas.HEIGHT) { boxHeight = it }
            StepperRow("Line width: $lineWidth", lineWidth, 1..10) { lineWidth = it }
            SwitchRow("Filled", filled) { filled = it }
            ActionRow("Draw box", enabled = idle) { send { canvas.drawBox(x, y, boxWidth, boxHeight, lineWidth, filled) } }
        }

        Section("Line") {
            var x1 by remember { mutableIntStateOf(360) }
            var y1 by remember { mutableIntStateOf(120) }
            var x2 by remember { mutableIntStateOf(600) }
            var y2 by remember { mutableIntStateOf(280) }
            var lineWidth by remember { mutableIntStateOf(2) }
            NumberRow("Start X", x1, width) { x1 = it }
            NumberRow("Start Y", y1, height) { y1 = it }
            NumberRow("End X", x2, width) { x2 = it }
            NumberRow("End Y", y2, height) { y2 = it }
            StepperRow("Line width: $lineWidth", lineWidth, 1..10) { lineWidth = it }
            ActionRow("Draw line", enabled = idle) { send { canvas.drawLine(x1, y1, x2, y2, lineWidth) } }
        }

        Section(footer = "Clears the canvas, then draws a box, a label and an arrow in one call.") {
            ActionRow("Show sample drawing", enabled = idle) { send { canvas.show(SAMPLE) } }
        }
        CallErrorRow(call)
    }
}

/** One small drawing in the middle of the canvas: a labelled box with an arrow under it. Kept near the centre, where both lenses show it. */
private val SAMPLE: List<GlassCanvas.Item> = listOf(
    GlassCanvas.Item.Box(220, 150, 200, 90, lineWidth = 4),
    GlassCanvas.Item.Text("Booth 4B", 240, 180),
    GlassCanvas.Item.Line(320, 260, 320, 340, lineWidth = 4),
    GlassCanvas.Item.Line(295, 315, 320, 340, lineWidth = 4),
    GlassCanvas.Item.Line(345, 315, 320, 340, lineWidth = 4),
)
