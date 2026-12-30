package io.github.rishabhcli.bight.knots

import kotlin.math.sqrt

/**
 * Follows a hand that leads the tail through a knot. The tail only moves along the correct path. The hand is on a
 * short leash: a pinch from across the room moves further than the rope does, and the leash keeps the two together.
 * No Android types here, so the rules can be tested on their own.
 */
class Lead(private val knot: Knot, start: Float = Knot.START) {
    enum class Feel { MOVING, WAITING, OFF_PATH, WRONG_SIDE, DONE }

    /** Where the hand is, in the knot's own space. */
    val hand = FloatArray(3).also { knot.point(start, it) }

    var laid = start
        private set
    /** Set when the hand is on the wrong side of a strand. True if it should pass in front. */
    var shouldBeFront = false
        private set
    private val p = FloatArray(3)

    /** Move the hand. [depth] false ignores forward and back, for a pointer that cannot reach either way. */
    fun by(x: Float, y: Float, z: Float, depth: Boolean): Feel {
        hand[0] += x; hand[1] += y; hand[2] += z
        val feel = follow(hand[0], hand[1], hand[2], depth)
        knot.point(laid, p)
        if (!depth) hand[2] = p[2]
        val d = sqrt((hand[0] - p[0]) * (hand[0] - p[0]) + (hand[1] - p[1]) * (hand[1] - p[1]) + (hand[2] - p[2]) * (hand[2] - p[2]))
        if (d > LEASH) for (a in 0..2) hand[a] = p[a] + (hand[a] - p[a]) * LEASH / d
        return feel
    }

    private fun follow(x: Float, y: Float, z: Float, depth: Boolean): Feel {
        if (laid >= 1f) return Feel.DONE
        var best = Float.MAX_VALUE
        var at = laid
        var t = laid
        while (t <= laid + LOOK_AHEAD && t <= 1f) {
            knot.point(t, p)
            val dx = p[0] - x; val dy = p[1] - y; val dz = if (depth) p[2] - z else 0f
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < best) { best = d; at = t }
            t += 0.002f
        }
        // A post blocks the hand even before the first rope crossing.
        if (depth && knot.post > 0f) {
            knot.point(at, p)
            if (kotlin.math.abs(p[0]) < knot.post && p[2] < -knot.post && z > -knot.post) {
                shouldBeFront = false
                return Feel.WRONG_SIDE
            }
        }
        // Hold the tail just short of a strand until the hand is on the side it should pass.
        val pass = if (depth) knot.passes.firstOrNull { it.at > laid && it.at < laid + PASS_AHEAD } else null
        if (pass != null) {
            knot.crossing(pass, p)
            val side = if (pass.front) z - p[2] else p[2] - z
            val otherZ = p[2]
            knot.point(pass.at, p)
            val margin = kotlin.math.abs(p[2] - otherZ) * 0.45f
            if (side < margin) {
                val stop = pass.at - 0.006f
                if (at >= stop || kotlin.math.hypot(x - p[0], y - p[1]) < 0.005f) { laid = maxOf(laid, stop); shouldBeFront = pass.front; return Feel.WRONG_SIDE }
            }
        }
        if (at <= laid) return if (best > .038f) Feel.OFF_PATH else Feel.WAITING
        laid = if (at > 0.995f) 1f else at
        return if (laid >= 1f) Feel.DONE else Feel.MOVING
    }

    companion object {
        private const val LOOK_AHEAD = 0.035f
        private const val PASS_AHEAD = LOOK_AHEAD + 0.006f
        private const val LEASH = 0.045f
    }
}
