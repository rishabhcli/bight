package io.github.rishabhcli.bight.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.event.SceneEvents
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import io.github.rishabhcli.bight.knots.Knot
import io.github.rishabhcli.bight.rope.Rope

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val (radius, knots) = remember { Knot.load(context) }
    var index by remember { mutableIntStateOf(1) }
    var progress by remember { mutableFloatStateOf(1f) }
    var playing by remember { mutableStateOf(true) }
    val line = remember { FloatArray(ROWS * 3) }
    val rope = remember { knots[index].trace(progress, line); Rope(ROWS, radius, line, Color4(0.86f, 0.33f, 0.16f, 1f)) }

    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, attachments ->
            rope.entity.components[TransformComponent::class.java]?.setPosition(Vector3(-0.12f, 1.5f, -0.95f))
            content.addEntity(rope.entity)
            content.addEntity(Entity().apply {
                components.set(TransformComponent().apply { setEulerAngles(EulerAngles(-50f, 25f, 0f)) })
                components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 4000f, false))
            })
            attachments.entity(PANEL)?.let {
                it.components[TransformComponent::class.java]?.setPosition(Vector3(0.38f, 1.5f, -0.98f))
                content.addEntity(it)
            }
            content.subscribe(SceneEvents.Update::class.java) { tick ->
                if (playing) { progress += tick.deltaTime / 14f; if (progress >= 1f) { progress = 1f; playing = false } }
                knots[index].trace(progress, line)
                rope.update(line)
            }
        },
        attachments = {
            AttachmentPanel(id = PANEL) {
                Column(Modifier.width(420.dp).background(PicoTheme.colorScheme.fillPrimary, RoundedCornerShape(32.dp)).padding(28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text(knots[index].id.replaceFirstChar(Char::uppercase), style = PicoTheme.typography.titleLarge)
                    Slider(value = progress, onValueChange = { playing = false; progress = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { progress = 0f; playing = true }) { Text("Play") }
                        Button(onClick = { index = (index + 1) % knots.size; progress = 0f; playing = true }) { Text("Next knot") }
                    }
                }
            }
        },
    )
}

private const val ROWS = 420
private const val PANEL = "panel"
