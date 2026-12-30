package io.github.rishabhcli.bight.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import io.github.rishabhcli.bight.knots.Knot

private val Ink = Color(0xF20F181A)
private val Card = Color(0xFF213034)
private val Tile = Color(0xFF192528)
private val Ice = Color(0xFF90E9FF)
private val Amber = Color(0xFFFFBB78)
private val Mist = Color(0xFFC9D8DB)
private val Rope = Color(0xFFF08A4B)
private val Second = Color(0xFF4D8DF0)

/** The lesson card beside the rope: pick a knot, read one move, do it. */
@Composable
fun Panel(bench: Bench) {
    val knot = bench.knot
    Column(
        Modifier.width(560.dp).background(Ink, RoundedCornerShape(40.dp)).padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, k) in bench.knots.withIndex().sortedBy { it.value.id == "granny" }) {
                val quiz = k.id == "granny"
                KnotTile(k, if (quiz) "Quiz" else k.name.removeSuffix(" knot").removePrefix("Figure ").removePrefix("Clove ").replaceFirstChar(Char::uppercase),
                    selected = i == bench.index, modifier = Modifier.weight(1f)) { if (quiz) bench.challenge() else bench.choose(i) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (bench.quiz) "Spot the mistake" else knot.name, color = Color.White, style = PicoTheme.typography.titleLarge)
            Text(if (bench.quiz) "The two turns match. This knot can slip." else knot.use, color = Mist, style = PicoTheme.typography.bodyLarge)
        }
        Lesson(bench)
        Actions(bench)
        val hint = when {
            bench.quiz -> "Compare the two orange turns on the left."
            bench.hands && !bench.canTurn -> "Stuck? Next step shows the move."
            bench.laid == Knot.START -> "Watch each move, or lead the rope through yourself."
            bench.finished -> "Practice only. Not for climbing or rescue."
            else -> "Drag the rope to turn it around."
        }
        Text(hint, color = Mist, style = PicoTheme.typography.bodyMedium)
    }
}

@Composable
private fun Lesson(bench: Bench) {
    val steps = bench.knot.steps.size
    val label = when {
        bench.retry -> "Try again"
        bench.quiz -> "Granny or reef?"
        bench.finished -> "Tied"
        bench.laid >= 1f -> "Pull tight"
        else -> "Step ${bench.step + 1} of $steps"
    }
    Column(Modifier.fillMaxWidth().heightIn(min = 142.dp).background(Card, RoundedCornerShape(22.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!bench.quiz) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // One bar per move, and a last one for pulling the knot tight.
            repeat(steps + 1) { i ->
                val done = if (i < steps) bench.step > i else bench.finished
                val now = if (i < steps) bench.step == i else bench.laid >= 1f && !bench.finished
                Box(Modifier.weight(1f).height(6.dp).background(if (done) Ice else if (now) Ice.copy(alpha = .5f) else Color(0xFF3A4C51), RoundedCornerShape(3.dp)))
            }
        }
        Text(label, color = if (bench.retry) Amber else Ice, style = PicoTheme.typography.titleMedium)
        Text(bench.message, color = Color.White, style = PicoTheme.typography.titleLarge)
    }
}

@Composable
private fun Actions(bench: Bench) {
    val gap = Arrangement.spacedBy(10.dp)
    if (bench.quiz) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            Main("Upper half", Modifier.weight(1f)) { bench.answer(true) }
            Main("Lower half", Modifier.weight(1f)) { bench.answer(false) }
        }
        Row(horizontalArrangement = gap) { Quiet(if (bench.rear) "Front view" else "Look from behind", onClick = bench::reverse) }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
        if (bench.finished) Main("Restart", Modifier.weight(1f), onClick = bench::preview)
        else Main(if (bench.laid >= 1f) "Pull tight" else "Next step", Modifier.weight(1f), onClick = bench::next)
        Button(modifier = Modifier.weight(1f).heightIn(min = 60.dp), onClick = bench::toggleHands,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34484E), contentColor = Color.White)) { Text(if (bench.hands) "Watch" else "Tie it yourself") }
    }
    Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
        Quiet("Back", enabled = bench.canGoBack, onClick = bench::back)
        Quiet(if (bench.rear) "Front view" else "Look from behind", enabled = bench.canTurn, onClick = bench::reverse)
        if (bench.laid < 1f) Quiet("Show knot", onClick = bench::preview)
        else if (!bench.finished) Quiet("Restart", onClick = bench::preview)
    }
}

@Composable
private fun Main(text: String, modifier: Modifier, onClick: () -> Unit) =
    Button(modifier = modifier.heightIn(min = 60.dp), onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Ice, contentColor = Color(0xFF07262E))) { Text(text) }

@Composable
private fun Quiet(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(modifier = Modifier.heightIn(min = 54.dp), onClick = onClick, enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = Tile, contentColor = Mist)) { Text(text) }

/** A small drawing of the finished knot, taken from the same curve as the rope. */
@Composable
private fun KnotTile(knot: Knot, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val fill = if (selected) Color(0xFF2C4147) else Tile
    val sketch = remember(knot) { knot.sketch() }
    Column(
        modifier.clip(shape).background(fill).border(2.dp, if (selected) Ice else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(8.dp))) { draw(sketch, knot.post, fill) }
        Text(label, color = if (selected) Color.White else Mist, style = PicoTheme.typography.bodySmall)
    }
}

private fun DrawScope.draw(sketch: Knot.Sketch, post: Float, fill: Color) {
    val scale = size.height / sketch.height
    fun at(x: Float, y: Float) = Offset(size.width / 2 + (x - sketch.x) * scale, size.height / 2 - (y - sketch.y) * scale)
    val wide = size.height * .085f
    var posted = post <= 0f
    // Far pieces first. Each piece clears a gap around itself, so the strand behind looks cut.
    for (p in sketch.pieces) {
        if (!posted && p.z > 0f) {
            drawRect(Color(0xFF41646B), at(-post, sketch.y + sketch.height / 2), Size(post * 2 * scale, size.height)); posted = true
        }
        drawLine(if (post > 0f) Color(0xFF41646B).takeIf { kotlin.math.abs(p.x0) < post } ?: fill else fill, at(p.x0, p.y0), at(p.x1, p.y1), wide * 2.1f, StrokeCap.Butt)
        drawLine(if (p.mate) Second else Rope, at(p.x0, p.y0), at(p.x1, p.y1), wide, StrokeCap.Round)
    }
}
