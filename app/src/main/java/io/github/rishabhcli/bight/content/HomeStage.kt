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
import android.media.SoundPool
import androidx.compose.runtime.DisposableEffect
import com.pico.spatial.core.ecs.AccessibilityComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import io.github.rishabhcli.bight.R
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
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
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
import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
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
    val sounds = remember { SoundPool.Builder().setMaxStreams(2).build() }
    val snap = remember { sounds.load(context, R.raw.rope_snap, 1) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val line = remember { FloatArray(ROWS * 3) }
    val guideLine = remember { FloatArray(GUIDE_ROWS * 3) }
    val rope = remember { bench.shape(line); Rope(ROWS, radius, line, Color4(0.86f, 0.33f, 0.16f, 1f)) }
    val otherLine = remember { line.copyOf() }
    val other = remember { Rope(ROWS, radius, otherLine, Color4(0.055f, 0.36f, 0.81f, 1f)) }
    val guide = remember { bench.guide(guideLine); Rope(GUIDE_ROWS, radius * 0.52f, guideLine, Color4(0.45f, 0.95f, 1f, 0.85f), guide = true) }
    val post = remember {
        ModelEntity(MeshResource.createCylinder(0.46f, knots.maxOf { it.post }), PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.12f, 0.23f, 0.26f, 1f)); setRoughness(0.72f)
        })
    }
    val handle = remember { handle(radius) }

    // Hit volumes follow the displayed strands, never a rectangle covering the whole scene.
    val hit = remember { ShapeResource.createSphere(0.027f) }
    val physics = remember { PhysicsMaterialResource() }
    fun targets(entity: Entity, path: FloatArray) {
        if (!bench.canTurn) {
            entity.components.remove(CollisionComponent::class.java)
            return
        }
        if (!bench.resting) return
        val spheres = (0 until ROWS step 10).map { i ->
            hit.offsetByTranslation(Vector3(path[3*i], path[3*i+1], path[3*i+2]))
        }
        val collision = entity.components[CollisionComponent::class.java]
        if (collision == null) entity.components.set(CollisionComponent(spheres, physics))
        else collision.collisionShape = spheres
    }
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
                if (bench.canTurn) {
                    bench.turn(m(it.dragAmount.x))
                    return@detectSpatialDragGesture
                }
                bench.depth = it.interactionKind == InteractionKind.DirectPinch || it.interactionKind == InteractionKind.Poke
                bench.drag(m(it.dragAmount.x), -m(it.dragAmount.y), m(it.dragAmount.z))
            }
        },
        initial = { content, attachments ->
            for (e in listOf(rope.entity, other.entity, post, guide.entity, handle)) e.components[TransformComponent::class.java]?.setPosition(HOME)
            rope.entity.components.set(InteractableComponent())
            other.entity.components.set(InteractableComponent())
            post.enabled = false
            content.addEntity(post)
            content.addEntity(rope.entity)
            other.entity.enabled = false
            content.addEntity(other.entity)
            content.addEntity(guide.entity)
            content.addEntity(handle)
            // Feather the contact shadow across concentric translucent discs.
            repeat(7) { ring ->
                val shadow = ModelEntity(MeshResource.createCylinder(.001f, .055f + .019f * ring),
                    UnlitMaterial.create(BlendingMode.TRANSPARENT).apply { setBaseColor(Color4(.02f, .04f, .05f, .045f)) })
                shadow.components[TransformComponent::class.java]?.setPosition(Vector3(HOME.x, HOME.y - .359f + ring * .0004f, HOME.z))
                content.addEntity(shadow)
            }
            content.addEntity(Entity().apply {
                components.set(TransformComponent().apply { setEulerAngles(EulerAngles(-50f, 25f, 0f)) })
                components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 4000f, false))
            })
            attachments.entity(PANEL)?.let {
                it.components[TransformComponent::class.java]?.setPosition(Vector3(0.347f, 1.64f, -1.0f))
                content.addEntity(it)
            }
            var lastKnot = bench.knot
            var lastProgress = bench.laid
            val at = FloatArray(3)
            content.subscribe(SceneEvents.Update::class.java) { tick ->
                if (!bench.tick(tick.deltaTime)) return@subscribe
                if (lastKnot == bench.knot && bench.laid - lastProgress in 0f..0.06f &&
                    bench.knot.passes.any { it.at > lastProgress && it.at <= bench.laid }) {
                    sounds.play(snap, .28f, .28f, 0, 0, 1f)
                }
                lastKnot = bench.knot; lastProgress = bench.laid
                post.enabled = bench.knot.post > 0f
                bench.shape(line); bench.orient(line); rope.update(line)
                targets(rope.entity, line)
                other.entity.enabled = bench.knot.companionRope(bench.tight, otherLine)
                if (other.entity.selfEnabled) {
                    bench.orient(otherLine); other.update(otherLine); targets(other.entity, otherLine)
                }
                guide.entity.enabled = bench.guide(guideLine)
                if (guide.entity.selfEnabled) { bench.orient(guideLine); guide.update(guideLine) }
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
        Modifier.width(514.dp).background(Color(0xF2121A1C), RoundedCornerShape(36.dp)).padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val ice = Color(0xFF90E9FF)
        val tone = if (bench.retry) Color(0xFFFFBB78) else ice
        Text(if (bench.quiz) "Spot the mistake" else knot.name, color = Color.White, style = PicoTheme.typography.titleLarge)
        Text(if (bench.quiz) "The two turns match. This knot can slip." else knot.use, color = Color(0xFFD5E1E3), style = PicoTheme.typography.bodyLarge)
        Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).background(Color(0xFF253337), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val label = when {
                bench.retry -> "Try again"
                bench.quiz -> "Granny or reef?"
                bench.finished -> "Tied"
                bench.laid >= 1f -> "Pull tight"
                else -> "Step ${step + 1} of ${knot.steps.size}"
            }
            Text(label, color = tone, style = PicoTheme.typography.titleMedium)
            Text(bench.message, color = Color.White, style = PicoTheme.typography.titleLarge)
        }
        val hint = when {
            bench.quiz -> "Compare the two orange turns on the left."
            bench.hands && !bench.canTurn -> "Next step shows the move if you get stuck."
            bench.laid == Knot.START -> "Next step plays the move. Tie it yourself lets you drag."
            bench.finished -> "Practice only. Not for climbing or rescue."
            else -> "Drag the rope to turn it. Back undoes a move."
        }
        Text(hint, color = ice, style = PicoTheme.typography.bodyLarge, modifier = Modifier.heightIn(min = 46.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (bench.quiz) {
                Button(modifier = Modifier.heightIn(min = 54.dp), onClick = { bench.answer(false) }) { Text("Lower half") }
                Button(modifier = Modifier.heightIn(min = 54.dp), onClick = { bench.answer(true) }) { Text("Upper half") }
            } else {
                Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::back, enabled = bench.canGoBack) { Text("Back") }
                Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::next, enabled = !bench.finished) { Text(if (bench.laid >= 1f) "Pull tight" else "Next step") }
                Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::toggleHands) { Text(if (bench.hands) "Watch" else "Tie it yourself") }
            }
        }
        bench.knots.withIndex().filter { it.value.id != "granny" }.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (i, k) -> Button(modifier = Modifier.heightIn(min = 54.dp), onClick = { bench.choose(i) }, enabled = i != bench.index) { Text(k.name.removeSuffix(" knot")) } }
                if (row.any { it.value.id == "reef" } && !bench.quiz) {
                    Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::preview) { Text(if (bench.laid >= 1f) "Restart" else "Show knot") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::reverse, enabled = bench.canTurn) { Text(if (bench.rear) "Front view" else "Look from behind") }
            Button(modifier = Modifier.heightIn(min = 54.dp), onClick = bench::challenge, enabled = !bench.quiz) { Text("Spot the mistake") }
        }
    }
}

private fun handle(radius: Float): Entity =
    ModelEntity(MeshResource.createSphere(radius * 2f), UnlitMaterial.create().apply { setBaseColor(Color4(0.55f, 0.9f, 1f, 1f)) }).apply {
        components.set(InteractableComponent())
        components.set(AccessibilityComponent("Blue rope handle", "Pinch and follow the guide line"))
        components.set(HoverEffectComponent())
        components.set(CollisionComponent(listOf(ShapeResource.createSphere(radius * 6f)), PhysicsMaterialResource()))
    }

private const val ROWS = 420
private const val GUIDE_ROWS = 60
private const val PANEL = "panel"
/** Where the knot hangs: eye level, at arm's reach. */
private val HOME = Vector3(-0.16f, 1.66f, -1.0f)
