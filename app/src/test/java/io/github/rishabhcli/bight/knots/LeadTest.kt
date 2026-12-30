package io.github.rishabhcli.bight.knots

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeadTest {
    private val knots = Knot.parse(JSONObject(File("src/main/assets/knots.json").readText())).second

    @Test fun `figure eight alternates over and under with one crossing per step`() {
        val k = knots.single { it.id == "eight" }
        assertEquals(listOf(true, false, true, false), k.passes.map { it.front })
        assertEquals(listOf(0, 1, 2, 3), k.passes.map { k.stepAt(it.at) })
    }

    @Test fun reefReversesTheSecondHalf() {
        val reef = knots.single { it.id == "reef" }
        assertEquals(listOf(1, 1, 1, -1, -1, -1), reef.passes.map { it.sign })
        assertTrue(reef.passes.all { it.mate })
        assertTrue(reef.companionRope(1f, FloatArray(720)))
    }
    @Test fun grannyRepeatsTheFirstTurn() {
        val g = knots.single { it.id == "granny" }
        assertEquals(List(6) { 1 }, g.passes.map { it.sign })
        assertEquals(listOf(true, false, true, false, true, false), g.passes.map { it.front })
    }

    @Test fun cloveHitchGoesTwiceAroundThePostAndTucksBehind() {
        val k = knots.single { it.id == "clove" }
        assertEquals(listOf(true, true, false, false), k.passes.map { it.front })
        val rope = FloatArray(720)
        for (frame in 0..20) {
            k.tighten(frame / 20f, rope)
            var turn = 0.0
            for (i in 3 until rope.size step 3) {
                val x = rope[i]; val z = rope[i+2]; val a = rope[i-3]; val b = rope[i-1]
                assertTrue(kotlin.math.hypot(x,z) > k.post + .0085f)
                turn += kotlin.math.atan2(b*x-a*z, a*x+b*z)
            }
            assertTrue(turn in (4*Math.PI)..(5*Math.PI))
        }
    }

    @Test fun crossingGateRejectsAWrongHandEvenOnALongMove() {
        val k = knots.single { it.id == "reef" }
        val pass = k.passes.first()
        val target = FloatArray(3)
        k.point(pass.at, target)
        val other = FloatArray(3)
        k.crossing(pass, other)
        val lead = Lead(k, pass.at - .032f)
        val hand = lead.hand
        val result = lead.by(target[0] - hand[0], target[1] - hand[1], other[2] - hand[2], true)
        assertTrue("$result ${lead.laid} ${pass.at}", result == Lead.Feel.WRONG_SIDE && lead.laid < pass.at)
        assertTrue(lead.shouldBeFront)
        lead.by(target[0] - hand[0], target[1] - hand[1], target[2] - hand[2], true)
        assertTrue(lead.laid >= pass.at - .001f)
    }

    @Test fun rearViewMirrorsDepthAndHorizontalPositionWithoutChangingProgress() {
        val b = io.github.rishabhcli.bight.content.Bench(knots)
        b.preview()
        val sample = floatArrayOf(.2f, .3f, -.1f)
        b.reverse(); b.orient(sample)
        assertEquals(-.2f, sample[0], 1e-5f)
        assertEquals(.3f, sample[1], 1e-5f)
        assertEquals(.1f, sample[2], 1e-5f)
        assertEquals(1f, b.laid)
        b.reverse(); assertEquals(0f, b.yaw, 0f)
        b.turn(.1f); assertTrue(b.yaw > .5f)
        b.toggleHands(); b.turn(.2f); assertEquals(0f, b.yaw, 0f)
    }

    /** Walk the hand along the real path, multiplied by [gain], as a far pinch would. */
    private fun walk(knot: Knot, gain: Float, depth: Boolean, flip: Boolean = false): Pair<Lead, Set<Lead.Feel>> {
        val lead = Lead(knot); val a = FloatArray(3); val b = FloatArray(3); val seen = mutableSetOf<Lead.Feel>()
        knot.point(Knot.START, a)
        var t = Knot.START
        while (t < 1f) {
            t += 0.002f; knot.point(t, b)
            val z = if (flip) a[2] - b[2] else b[2] - a[2]
            seen += lead.by((b[0] - a[0]) * gain, (b[1] - a[1]) * gain, z * gain, depth); b.copyInto(a)
        }
        return lead to seen
    }

    @Test fun `a hand that follows the path ties every knot`() = knots.forEach { assertEquals(it.id, 1f, walk(it, 1f, depth = true).first.laid) }

    @Test fun `a far pinch that moves faster than the rope still ties it`() =
        listOf(1.3f, 1.8f, 2.5f).forEach { g -> knots.forEach { assertTrue("${it.id} at $g", walk(it, g, depth = false).first.laid > 0.97f) } }

    @Test fun `going in front where the tail should go behind is caught`() = knots.forEach {
        val (lead, seen) = walk(it, 1f, depth = true, flip = true)
        assertTrue("${it.id} ${lead.laid} $seen", Lead.Feel.WRONG_SIDE in seen && lead.laid < 1f)
    }

    @Test fun `the tail never moves back or skips ahead`() = knots.forEach { k ->
        val lead = Lead(k); var last = lead.laid
        for (i in 0 until 4000) {
            lead.by(((i * 7919) % 13 - 6) / 400f, ((i * 104729) % 11 - 5) / 400f, ((i * 1299709) % 9 - 4) / 400f, i % 2 == 0)
            assertTrue(lead.laid >= last && lead.laid - last <= 0.036f); last = lead.laid
        }
    }

    @Test fun freeTailCurvesWithoutStretchingOrShiftingTheKnot() = knots.forEach { k ->
        val path = FloatArray(420 * 3)
        val p = FloatArray(3)
        for (frame in 0..50) {
            val laid = Knot.START + (1f - Knot.START) * frame / 50f
            k.trace(laid, path)
            assertTrue(path.all { it.isFinite() })
            for (i in 0 until 420) {
                val t = i / 419f
                if (t <= laid) {
                    k.point(t, p)
                    for (axis in 0..2) assertEquals(p[axis], path[3*i + axis], .00001f)
                } else if (t - laid > 1f / 419f) {
                    val d = (0..2).sumOf { a -> val v = path[3*i+a] - path[3*i+a-3]; (v*v).toDouble() }
                    assertEquals(k.length / 419f, kotlin.math.sqrt(d).toFloat(), .00001f)
                }
            }
            if (frame == 0 && k.id == "bowline") assertTrue(path[135*3] > path[70*3] + .015f)
        }
    }
    @Test fun wrongWayDragExplainsTheRecoveryAndAllowsANewGrip() {
        val b = io.github.rishabhcli.bight.content.Bench(knots)
        b.toggleHands(); b.grab(); b.drag(0f, .08f, 0f)
        assertTrue(b.retry && b.message.contains("Release"))
        b.release(); b.grab()
        assertTrue(!b.retry)
        b.drag(0f, -.03f, 0f)
        assertTrue(b.laid > Knot.START)
    }

    @Test fun incorrectQuizAnswerKeepsTheGrannyUntilTheUpperTurnChanges() {
        val b = io.github.rishabhcli.bight.content.Bench(knots)
        b.challenge(); b.answer(false)
        assertTrue(b.quiz && b.retry && b.knot.id == "granny")
        b.answer(true)
        assertTrue(!b.quiz && !b.retry && b.knot.id == "reef" && b.laid == 1f)
        b.next(); b.tick(3f)
        assertTrue(b.finished)
        b.preview(); assertEquals(Knot.START, b.laid)
    }
}
