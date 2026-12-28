package io.github.rishabhcli.bight.knots

import android.content.Context
import kotlin.math.sqrt
import org.json.JSONObject

/** A finished knot as a centerline in metres, evenly spaced from the standing end to the tail. */
class Knot(val id: String, private val points: FloatArray) {
    private val count = points.size / 3
    private val spacing = distance(0, 1)
    val length = spacing * (count - 1)

    /**
     * The rope part-way through tying. The first [progress] of it already lies where it will end up.
     * The rest has not been led through yet, so it hangs from the leading edge.
     */
    fun trace(progress: Float, out: FloatArray) {
        val rows = out.size / 3
        val laid = START + (1f - START) * progress.coerceIn(0f, 1f)
        val edge = laid * (count - 1)
        val i = edge.toInt().coerceAtMost(count - 2)
        val f = edge - i
        var x = lerp(i, 0, f); var y = lerp(i, 1, f); var z = lerp(i, 2, f)
        var dx = points[i * 3 + 3] - points[i * 3]; var dy = points[i * 3 + 4] - points[i * 3 + 1]; var dz = points[i * 3 + 5] - points[i * 3 + 2]
        var m = sqrt(dx * dx + dy * dy + dz * dz); dx /= m; dy /= m; dz /= m
        val step = length / (rows - 1)
        for (r in 0 until rows) {
            val t = r.toFloat() / (rows - 1)
            if (t <= laid) {
                val at = t * (count - 1); val k = at.toInt().coerceAtMost(count - 2); val g = at - k
                out[r * 3] = lerp(k, 0, g); out[r * 3 + 1] = lerp(k, 1, g); out[r * 3 + 2] = lerp(k, 2, g)
            } else {
                // Bend toward the floor and a little toward the viewer, clear of the finished part.
                dx += (0.0f - dx) * BEND; dy += (-1f - dy) * BEND; dz += (0.12f - dz) * BEND
                m = sqrt(dx * dx + dy * dy + dz * dz); dx /= m; dy /= m; dz /= m
                x += dx * step; y += dy * step; z += dz * step
                out[r * 3] = x; out[r * 3 + 1] = y; out[r * 3 + 2] = z
            }
        }
    }

    private fun lerp(i: Int, axis: Int, f: Float) = points[i * 3 + axis] * (1 - f) + points[i * 3 + 3 + axis] * f
    private fun distance(a: Int, b: Int): Float {
        val x = points[a * 3] - points[b * 3]; val y = points[a * 3 + 1] - points[b * 3 + 1]; val z = points[a * 3 + 2] - points[b * 3 + 2]
        return sqrt(x * x + y * y + z * z)
    }

    companion object {
        /** Share of the rope that is already hanging before the first move. */
        const val START = 0.16f
        private const val BEND = 0.09f

        fun load(context: Context): Pair<Float, List<Knot>> {
            val json = JSONObject(context.assets.open("knots.json").bufferedReader().use { it.readText() })
            val knots = json.getJSONObject("knots")
            return json.getDouble("radius").toFloat() to knots.keys().asSequence().map { id ->
                val p = knots.getJSONObject(id).getJSONArray("points")
                Knot(id, FloatArray(p.length()) { p.getDouble(it).toFloat() })
            }.toList()
        }
    }
}
