package io.github.rishabhcli.bight.knots

import android.content.Context
import kotlin.math.sqrt
import org.json.JSONArray
import org.json.JSONObject

class Step(val to: Float, val text: String)

/** One place where the tail passes another strand. [at] and [other] are positions along the rope, 0 to 1. */
class Pass(val at: Float, val other: Float, val front: Boolean, val mate: Boolean, val sign: Int)

/** A finished knot as a centerline in metres, evenly spaced from the standing end to the tail. */
class Knot(
    val id: String,
    val name: String,
    val post: Float,
    val use: String,
    val finish: String,
    val steps: List<Step>,
    val passes: List<Pass>,
    private val points: FloatArray,
    private val tight: List<FloatArray>,
    private val mate: FloatArray?,
    private val mateTight: List<FloatArray>,
) {
    private val count = points.size / 3
    private val spacing = distance(0, 1)
    val length = spacing * (count - 1)

    /**
     * The rope part-way through tying. The first [laid] of it already lies where it will end up.
     * The rest has not been led through yet, so it hangs from the leading edge.
     */
    fun trace(laid: Float, out: FloatArray) {
        val rows = out.size / 3
        val edge = laid * (count - 1)
        val i = edge.toInt().coerceAtMost(count - 2)
        val f = edge - i
        var x = lerp(i, 0, f); var y = lerp(i, 1, f); var z = lerp(i, 2, f)
        var dx = points[i * 3 + 3] - points[i * 3]; var dy = points[i * 3 + 4] - points[i * 3 + 1]; var dz = points[i * 3 + 5] - points[i * 3 + 2]
        var m = sqrt(dx * dx + dy * dy + dz * dz); dx /= m; dy /= m; dz /= m
        val step = length / (rows - 1)
        // Use metres, not mesh resolution, for both the bend radius and the loose curl.
        val bend = 1f - kotlin.math.exp(-step / .055f)
        for (r in 0 until rows) {
            val t = r.toFloat() / (rows - 1)
            if (t <= laid) {
                val at = t * (count - 1); val k = at.toInt().coerceAtMost(count - 2); val g = at - k
                out[r * 3] = lerp(k, 0, g); out[r * 3 + 1] = lerp(k, 1, g); out[r * 3 + 2] = lerp(k, 2, g)
            } else {
                // The free end keeps a little coil memory. Ease the curl out as the tail runs short.
                val free = (t - laid) * length
                val curl = .32f * kotlin.math.sin(free * 14f) * ((1f - laid) * length / .24f).coerceAtMost(1f)
                dx += (curl - dx) * bend
                dy += (-1f - dy) * bend
                dz += (.18f - dz) * bend
                m = sqrt(dx * dx + dy * dy + dz * dz); dx /= m; dy /= m; dz /= m
                val advance = minOf(step, free)
                x += dx * advance; y += dy * advance; z += dz * advance
                out[r * 3] = x; out[r * 3 + 1] = y; out[r * 3 + 2] = z
            }
        }
    }

    /** The knot being pulled tight, from 0 (loose) to 1. Every frame was checked by tools/export.mjs. */
    fun companionRope(amount: Float, out: FloatArray): Boolean {
        val start = mate ?: return false
        tighten(amount, out, start, mateTight)
        return true
    }

    fun crossing(pass: Pass, out: FloatArray) {
        if (!pass.mate) return point(pass.other, out)
        val path = requireNotNull(mate)
        val t = pass.other * (count - 1)
        val i = t.toInt().coerceAtMost(count - 2)
        for (axis in 0..2) out[axis] = path[i * 3 + axis] * (1 - (t - i)) + path[i * 3 + 3 + axis] * (t - i)
    }

    fun tighten(amount: Float, out: FloatArray, points: FloatArray = this.points, tight: List<FloatArray> = this.tight) {
        val rows = out.size / 3
        val at = amount.coerceIn(0f, 1f) * tight.size
        val i = at.toInt().coerceAtMost(tight.size - 1)
        val a = if (i == 0) points else tight[i - 1]
        val b = tight[i]
        val mix = at - i
        for (r in 0 until rows) {
            val t = r.toFloat() / (rows - 1) * (count - 1)
            val k = t.toInt().coerceAtMost(count - 2)
            val g = t - k
            for (axis in 0..2) {
                val u = a[k * 3 + axis] * (1 - g) + a[k * 3 + 3 + axis] * g
                val v = b[k * 3 + axis] * (1 - g) + b[k * 3 + 3 + axis] * g
                out[r * 3 + axis] = u * (1 - mix) + v * mix
            }
        }
    }

    class Piece(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val z: Float, val mate: Boolean)
    /** The finished knot as short pieces, farthest first, with the middle of the crossings and the height to show. */
    class Sketch(val pieces: List<Piece>, val x: Float, val y: Float, val height: Float)

    fun sketch(): Sketch {
        fun cut(path: FloatArray, isMate: Boolean) = (0 until count - 3 step 3).map { i ->
            val a = i * 3; val b = minOf(i + 3, count - 1) * 3
            Piece(path[a], path[a + 1], path[b], path[b + 1], (path[a + 2] + path[b + 2]) / 2, isMate)
        }
        val pieces = (cut(points, false) + mate?.let { cut(it, true) }.orEmpty()).sortedBy { it.z }
        val p = FloatArray(3)
        val at = passes.map { point(it.at, p); p[0] to p[1] }
        val x = (at.minOf { it.first } + at.maxOf { it.first }) / 2
        val y = (at.minOf { it.second } + at.maxOf { it.second }) / 2
        // A bowline is mostly its eye, so step back far enough to show it.
        if (id == "bowline") return Sketch(pieces, x, -.055f, .37f)
        return Sketch(pieces, x, y, if (post > 0f) .22f else .27f)
    }

    /** The stretch of path from [from] to [to], for the guide line. */
    fun path(from: Float, to: Float, out: FloatArray) {
        val rows = out.size / 3
        for (r in 0 until rows) point(from + (to - from) * r / (rows - 1), out, r * 3)
    }

    fun point(at: Float, out: FloatArray, offset: Int = 0) {
        val t = at.coerceIn(0f, 1f) * (count - 1)
        val i = t.toInt().coerceAtMost(count - 2)
        for (axis in 0..2) out[offset + axis] = lerp(i, axis, t - i)
    }

    fun stepAt(laid: Float) = steps.indexOfFirst { laid < it.to - 1e-3f }.let { if (it < 0) steps.size else it }

    private fun lerp(i: Int, axis: Int, f: Float) = points[i * 3 + axis] * (1 - f) + points[i * 3 + 3 + axis] * f
    private fun distance(a: Int, b: Int): Float {
        val x = points[a * 3] - points[b * 3]; val y = points[a * 3 + 1] - points[b * 3 + 1]; val z = points[a * 3 + 2] - points[b * 3 + 2]
        return sqrt(x * x + y * y + z * z)
    }

    companion object {
        /** Share of the rope that is already hanging before the first move. */
        const val START = 0.16f

        private fun floats(a: JSONArray) = FloatArray(a.length()) { a.getDouble(it).toFloat() }

        fun load(context: Context): Pair<Float, List<Knot>> {
            return parse(JSONObject(context.assets.open("knots.json").bufferedReader().use { it.readText() }))
        }

        fun parse(json: JSONObject): Pair<Float, List<Knot>> {
            val knots = json.getJSONObject("knots")
            return json.getDouble("radius").toFloat() to knots.keys().asSequence().map { id ->
                val k = knots.getJSONObject(id)
                val steps = k.getJSONArray("steps"); val passes = k.getJSONArray("passes"); val tight = k.getJSONArray("tight")
                Knot(
                    id, k.getString("name"), k.optDouble("post", 0.0).toFloat(), k.getString("use"), k.getString("finish"),
                    List(steps.length()) { steps.getJSONObject(it).run { Step(getDouble("to").toFloat(), getString("text")) } },
                    List(passes.length()) { passes.getJSONObject(it).run { Pass(getDouble("at").toFloat(), getDouble("other").toFloat(), getBoolean("front"), optBoolean("mate"), optInt("sign")) } },
                    floats(k.getJSONArray("points")),
                    List(tight.length()) { floats(tight.getJSONArray(it)) },
                    k.optJSONArray("mate")?.let(::floats),
                    k.optJSONArray("mateTight")?.let { frames -> List(frames.length()) { floats(frames.getJSONArray(it)) } }.orEmpty(),
                )
            }.toList()
        }
    }
}
