package io.github.rishabhcli.bight.content

import androidx.compose.foundation.layout.fillMaxSize
import android.media.SoundPool
import androidx.compose.runtime.DisposableEffect
import com.pico.spatial.core.ecs.AccessibilityComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import io.github.rishabhcli.bight.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
    // Something for the bowline to hold: a peg that sits in the bottom of its eye once the loop is closed.
    val peg = remember {
        ModelEntity(MeshResource.createCylinder(.17f, PEG), PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.36f, 0.23f, 0.13f, 1f)); setRoughness(0.8f)
        })
    }
    val handle = remember { handle(radius) }

    // Hit volumes follow the displayed strands, never a rectangle covering the whole scene.
    fun targets(entity: Entity, path: FloatArray) {
        if (!bench.canTurn) {
            entity.components.remove(CollisionComponent::class.java)
            return
        }
        if (!bench.resting) return
        // Removing a CollisionComponent closes its shapes and material, so every set starts from new ones.
        val hit = ShapeResource.createSphere(0.027f)
        val spheres = (0 until ROWS step 10).map { i ->
            hit.offsetByTranslation(Vector3(path[3*i], path[3*i+1], path[3*i+2]))
        }
        val collision = entity.components[CollisionComponent::class.java]
        if (collision == null) entity.components.set(CollisionComponent(spheres, PhysicsMaterialResource()))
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
            peg.enabled = false
            content.addEntity(peg)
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
            // A softer light from the far side, so the crossings still read when you walk around the knot.
            content.addEntity(Entity().apply {
                components.set(TransformComponent().apply { setEulerAngles(EulerAngles(-25f, 200f, 0f)) })
                components.set(DirectionalLightComponent(Color4(0.92f, 0.96f, 1f, 1f), 2600f, false))
            })
            attachments.entity(PANEL)?.let {
                it.components[TransformComponent::class.java]?.apply {
                    setPosition(Vector3(0.445f, 1.62f, -0.94f))
                    // Turned to face someone standing at the rope, clear of the ends of a tightened knot.
                    setEulerAngles(EulerAngles(0f, -18f, 0f))
                }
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
                peg.enabled = bench.knot.id == "bowline" && bench.laid >= 1f
                if (peg.selfEnabled) peg.components[TransformComponent::class.java]?.apply {
                    // The eye is drawn in the plane of the rope, so the peg turns with it.
                    setPosition(Vector3(HOME.x + PEG_X * kotlin.math.cos(bench.yaw), HOME.y - .225f + radius + PEG, HOME.z - PEG_X * kotlin.math.sin(bench.yaw)))
                    setEulerAngles(EulerAngles(90f, Math.toDegrees(bench.yaw.toDouble()).toFloat(), 0f))
                }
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
private const val PEG = .019f
private const val PEG_X = .02f
/** Where the knot hangs: eye level, at arm's reach. */
private val HOME = Vector3(-0.16f, 1.66f, -1.0f)
