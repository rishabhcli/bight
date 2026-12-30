package io.github.rishabhcli.bight.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.rishabhcli.bight.knots.Knot
import io.github.rishabhcli.bight.knots.Lead

/** Everything the learner can change: which knot, how far along it is, and who is moving the rope. */
class Bench(val knots: List<Knot>) {
    var index by mutableIntStateOf(knots.indexOfFirst { it.id == "overhand" }.coerceAtLeast(0)); private set
    /** Share of the rope already in place, then how tight the finished knot is. */
    var laid by mutableFloatStateOf(Knot.START); private set
    var tight by mutableFloatStateOf(0f); private set
    var hands by mutableStateOf(false); private set
    private var feel by mutableStateOf(Lead.Feel.WAITING)
    private var targetLaid by mutableFloatStateOf(Knot.START)
    private var targetTight by mutableFloatStateOf(0f)
    private var front by mutableStateOf(false)
    private var lead: Lead? = null
    private var astray = 0
    private var gripped = 0f
    private var dirty = true
    /** Depth counts only when a hand is close enough to reach in and out. */
    var depth = false
    var yaw by mutableFloatStateOf(0f); private set
    val rear get() = kotlin.math.cos(yaw) < 0f
    val canTurn get() = !hands || laid >= 1f
    val resting get() = laid == targetLaid && tight == targetTight && canTurn
    fun turn(dx: Float) { if (canTurn) { yaw += dx * 9f; dirty = true } }
    fun reverse() { if (canTurn) { yaw = if (rear) 0f else Math.PI.toFloat(); dirty = true } }
    fun orient(path: FloatArray) {
        if (yaw == 0f) return
        val c = kotlin.math.cos(yaw); val s = kotlin.math.sin(yaw)
        for (i in path.indices step 3) {
            val x = path[i]; val z = path[i + 2]
            path[i] = c*x + s*z; path[i+2] = c*z - s*x
        }
    }

    val knot get() = knots[index]
    val step get() = knot.stepAt(laid)
    val finished get() = laid >= 1f && tight >= 1f
    val canGoBack get() = laid > Knot.START + 0.002f || tight > 0f
    val retry get() = (quiz && response.isNotEmpty()) || (hands &&
        (feel == Lead.Feel.WRONG_SIDE || feel == Lead.Feel.OFF_PATH))
    val message: String
        get() = when {
            response.isNotEmpty() -> response
            quiz -> "Which half should change to make a reef knot? Follow orange on the left."
            finished -> "Drag the rope to check the crossings, or try the next knot."
            hands && feel == Lead.Feel.OFF_PATH -> "Off the line. Release, pinch the blue dot again and follow the curve."
            hands && feel == Lead.Feel.WRONG_SIDE -> if (front) "Bring the dot toward you, in front of the strand." else "Move the dot away from you, behind the crossing."
            hands && laid <= Knot.START + 0.001f -> "Pinch the blue dot. Trace the line, then release to pause."
            step >= knot.steps.size -> knot.finish
            else -> knot.steps[step].text
        }

    var quiz by mutableStateOf(false); private set
    var response by mutableStateOf(""); private set
    fun challenge() {
        choose(knots.indexOfFirst { it.id == "granny" })
        quiz = true; laid = 1f; targetLaid = 1f
    }
    fun answer(upper: Boolean) {
        if (!upper) { response = "Keep the lower half. Orange goes behind blue at the top left. Try the upper half."; return }
        choose(knots.indexOfFirst { it.id == "reef" })
        laid = 1f; targetLaid = 1f
        response = "Correct. Orange now crosses in front at both turns on the left."
    }
    fun choose(i: Int) { quiz = false; response = ""; index = i; hands = false; reset() }
    fun preview() {
        hands = false
        val replay = laid >= 1f
        reset()
        if (!replay) { laid = 1f; targetLaid = 1f }
    }
    fun next() {
        response = ""
        lead = null; feel = Lead.Feel.WAITING
        if (step < knot.steps.size) targetLaid = knot.steps[step].to else { targetLaid = 1f; targetTight = 1f }
    }
    fun back() {
        response = ""
        lead = null; feel = Lead.Feel.WAITING
        if (tight > 0f) { targetTight = 0f; return }
        val i = knot.steps.indexOfLast { it.to < laid - 0.01f }
        targetLaid = if (i < 0) Knot.START else knot.steps[i].to
    }
    fun toggleHands() { release(); dirty = true; hands = !hands; if (hands) reset() }
    private fun reset() { yaw = 0f; response = ""; laid = Knot.START; targetLaid = laid; tight = 0f; targetTight = 0f; feel = Lead.Feel.WAITING; lead = null; dirty = true }

    fun grab() { if (!hands || laid >= 1f) return; targetLaid = laid; feel = Lead.Feel.WAITING; astray = 0; gripped = laid; lead = Lead(knot, laid) }
    fun drag(x: Float, y: Float, z: Float) {
        val l = lead ?: return
        val now = l.by(x, y, z, depth); front = l.shouldBeFront
        // A quick hand cuts corners for a moment. Call it off the line if it starts out wrong or stays there.
        astray = if (now == Lead.Feel.OFF_PATH) astray + 1 else 0
        if (now != Lead.Feel.OFF_PATH || astray >= ASTRAY || l.laid - gripped < .01f) feel = now
        laid = l.laid; targetLaid = laid; dirty = true
        if (feel == Lead.Feel.DONE) { lead = null; targetTight = 1f }
    }
    fun release() { lead = null; depth = false }

    /** Advance the animation. False when nothing moved, so the mesh can be left alone. */
    fun tick(seconds: Float): Boolean {
        val moved = dirty || laid != targetLaid || tight != targetTight
        if (tight > targetTight || laid == targetLaid) tight = toward(tight, targetTight, seconds / 2.4f)
        if (tight == 0f || targetLaid >= laid) laid = toward(laid, targetLaid, seconds * 0.13f)
        dirty = false
        return moved
    }
    private fun toward(a: Float, b: Float, by: Float) = if (a < b) minOf(b, a + by) else maxOf(b, a - by)

    fun shape(out: FloatArray) = if (tight > 0f) knot.tighten(tight, out) else knot.trace(laid, out)
    fun guide(out: FloatArray): Boolean {
        val to = knot.steps.getOrNull(step)?.to ?: return false
        if (to - laid < 0.01f) return false
        knot.path(laid, to, out)
        return true
    }
    fun edge(out: FloatArray): Boolean { knot.point(laid, out); return hands && laid < 1f }

    private companion object { const val ASTRAY = 12 }
}
