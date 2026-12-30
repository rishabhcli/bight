package io.github.rishabhcli.bight.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.event.SceneEvents
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import io.github.rishabhcli.bight.knots.Knot
import io.github.rishabhcli.bight.rope.Rope

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val metres = LocalPhysicalLengthConverter.current
    val (radius, knots) = remember { Knot.load(context) }
    val bench = remember { Bench(knots) }
    val line = remember { FloatArray(ROWS * 3) }
    val guideLine = remember { FloatArray(GUIDE_ROWS * 3) }
    val rope = remember { bench.shape(line); Rope(ROWS, radius, line, Color4(0.86f, 0.33f, 0.16f, 1f)) }
    val guide = remember { bench.guide(guideLine); Rope(GUIDE_ROWS, radius * 0.45f, guideLine, Color4(0.55f, 0.9f, 1f, 0.55f), guide = true) }
    val handle = remember { handle(radius) }

    SpatialView(
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            detectSpatialDragGesture(
                context = context,
                targetedToEntity = TargetEntity.any(),
                onDragStart = { _, _ -> bench.grab() },
                onDragEnd = { bench.release() },
                onDragCancel = { bench.release() },
            ) {
                fun m(px: Float) = with(density) { metres.dpToLength(px.toDp(), LengthUnit.Meters) }
                bench.drag(m(it.dragAmount.x), -m(it.dragAmount.y), m(it.dragAmount.z))
            }
        },
        initial = { content, attachments ->
            for (e in listOf(rope.entity, guide.entity, handle)) e.components[TransformComponent::class.java]?.setPosition(HOME)
            content.addEntity(rope.entity)
            content.addEntity(guide.entity)
            content.addEntity(handle)
            content.addEntity(Entity().apply {
                components.set(TransformComponent().apply { setEulerAngles(EulerAngles(-50f, 25f, 0f)) })
                components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 4000f, false))
            })
            attachments.entity(PANEL)?.let {
                it.components[TransformComponent::class.java]?.setPosition(Vector3(0.36f, 1.64f, -1.0f))
                content.addEntity(it)
            }
            val at = FloatArray(3)
            content.subscribe(SceneEvents.Update::class.java) { tick ->
                if (!bench.tick(tick.deltaTime)) return@subscribe
                bench.shape(line); rope.update(line)
                guide.entity.enabled = bench.guide(guideLine)
                if (guide.entity.enabled) guide.update(guideLine)
                handle.enabled = bench.edge(at)
                handle.components[TransformComponent::class.java]?.setPosition(Vector3(HOME.x + at[0], HOME.y + at[1], HOME.z + at[2]))
            }
        },
        attachments = { AttachmentPanel(id = PANEL) { Panel(bench) } },
    )
}

@Composable
private fun Panel(bench: Bench) {
    val knot = bench.knot
    val step = bench.step
    Column(
        Modifier.width(460.dp).background(Color(0xE6121A1C), RoundedCornerShape(36.dp)).padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(knot.name, color = Color.White, style = PicoTheme.typography.titleLarge)
        Text(knot.use, color = Color(0xFFB9C6C8), style = PicoTheme.typography.bodyMedium)
        Column(Modifier.fillMaxWidth().heightIn(min = 118.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (bench.finished) "Tied" else "Step ${step + 1} of ${knot.steps.size + 1}", color = Color(0xFF8CE6FF), style = PicoTheme.typography.bodyMedium)
            Text(bench.message, color = Color.White, style = PicoTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = bench::back, enabled = bench.canGoBack) { Text("Back") }
            Button(onClick = bench::next, enabled = !bench.finished) { Text("Next step") }
            Button(onClick = bench::toggleHands) { Text(if (bench.hands) "Watch instead" else "Tie it yourself") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bench.knots.forEachIndexed { i, k -> Button(onClick = { bench.choose(i) }, enabled = i != bench.index) { Text(k.name.removeSuffix(" knot")) } }
        }
    }
}

private fun handle(radius: Float): Entity =
    ModelEntity(MeshResource.createSphere(radius * 1.7f), UnlitMaterial.create().apply { setBaseColor(Color4(0.55f, 0.9f, 1f, 1f)) }).apply {
        components.set(InteractableComponent())
        components.set(HoverEffectComponent())
        components.set(CollisionComponent(listOf(ShapeResource.createSphere(radius * 5f)), PhysicsMaterialResource()))
    }

private const val ROWS = 420
private const val GUIDE_ROWS = 60
private const val PANEL = "panel"
/** Where the knot hangs: eye level, at arm's reach. */
private val HOME = Vector3(-0.16f, 1.66f, -1.0f)
