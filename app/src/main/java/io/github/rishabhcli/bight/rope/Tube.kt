package io.github.rishabhcli.bight.rope

import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Turns a centerline into laid rope: a tube whose cross section has three strands that twist along its length.
 * All buffers are allocated once, so updating the rope every frame creates no garbage.
 */
class Tube(val rows: Int, private val sides: Int = 24, private val radius: Float) {
    val vertexCount = rows * (sides + 1)
    val indexCount = (rows - 1) * sides * 6
    private val frame = FloatArray(rows * 9)

    /** [line] holds rows * 3 floats. Writes position, normal, tangent, UV and color, 64 bytes per vertex. */
    fun write(line: FloatArray, out: ByteBuffer): Boolean {
        frames(line)
        var along = 0f
        var at = 0
        for (i in 0 until rows) {
            val p = i * 3
            if (i > 0) along += length(line[p] - line[p - 3], line[p + 1] - line[p - 2], line[p + 2] - line[p - 1])
            // Round off both ends.
            val fromEnd = minOf(i, rows - 1 - i)
            val cap = if (fromEnd == 0) 0.02f else if (fromEnd == 1) 0.8f else 1f
            val f = i * 9
            for (k in 0..sides) {
                val a = 2 * PI.toFloat() * k / sides
                val strand = STRANDS * (a - along * TWIST)
                val r = radius * cap * (0.9f + 0.1f * cos(strand))
                val slope = -radius * cap * 0.1f * STRANDS * sin(strand)
                val c = cos(a); val s = sin(a)
                val nx = frame[f + 3] * c + frame[f + 6] * s
                val ny = frame[f + 4] * c + frame[f + 7] * s
                val nz = frame[f + 5] * c + frame[f + 8] * s
                val tx = -frame[f + 3] * s + frame[f + 6] * c
                val ty = -frame[f + 4] * s + frame[f + 7] * c
                val tz = -frame[f + 5] * s + frame[f + 8] * c
                // Surface normal: radial, tilted around the tube by the strand slope and along it by the twist.
                val lean = slope * TWIST
                var x = nx * r - tx * slope + frame[f] * lean * r
                var y = ny * r - ty * slope + frame[f + 1] * lean * r
                var z = nz * r - tz * slope + frame[f + 2] * lean * r
                val m = length(x, y, z).coerceAtLeast(1e-9f)
                x /= m; y /= m; z /= m
                out.putFloat(at, line[p] + nx * r); out.putFloat(at + 4, line[p + 1] + ny * r); out.putFloat(at + 8, line[p + 2] + nz * r)
                out.putFloat(at + 12, x); out.putFloat(at + 16, y); out.putFloat(at + 20, z)
                out.putFloat(at + 24, frame[f]); out.putFloat(at + 28, frame[f + 1]); out.putFloat(at + 32, frame[f + 2]); out.putFloat(at + 36, 1f)
                out.putFloat(at + 40, k.toFloat() / sides); out.putFloat(at + 44, along * 14f)
                // Darken the grooves between strands a little so the lay reads from a distance.
                val shade = 0.62f + 0.38f * (0.5f + 0.5f * cos(strand))
                out.putFloat(at + 48, shade); out.putFloat(at + 52, shade); out.putFloat(at + 56, shade); out.putFloat(at + 60, 1f)
                at += STRIDE
            }
        }
        return true
    }

    fun writeIndices(out: ByteBuffer): Boolean {
        var at = 0
        for (i in 0 until rows - 1) for (k in 0 until sides) {
            val a = i * (sides + 1) + k
            val b = a + sides + 1
            for (v in intArrayOf(a, a + 1, b, a + 1, b + 1, b)) { out.putShort(at, v.toShort()); at += 2 }
        }
        return true
    }

    /** Tangent, normal and binormal per row, carried along without twisting. */
    private fun frames(line: FloatArray) {
        for (i in 0 until rows) {
            val a = maxOf(0, i - 1) * 3; val b = minOf(rows - 1, i + 1) * 3; val f = i * 9
            var tx = line[b] - line[a]; var ty = line[b + 1] - line[a + 1]; var tz = line[b + 2] - line[a + 2]
            val m = length(tx, ty, tz).coerceAtLeast(1e-9f); tx /= m; ty /= m; tz /= m
            var nx: Float; var ny: Float; var nz: Float
            if (i == 0) {
                if (kotlin.math.abs(tx) < 0.9f) { nx = 1f; ny = 0f; nz = 0f } else { nx = 0f; ny = 1f; nz = 0f }
            } else { nx = frame[f - 6]; ny = frame[f - 5]; nz = frame[f - 4] }
            val d = nx * tx + ny * ty + nz * tz
            nx -= tx * d; ny -= ty * d; nz -= tz * d
            val n = length(nx, ny, nz).coerceAtLeast(1e-9f); nx /= n; ny /= n; nz /= n
            frame[f] = tx; frame[f + 1] = ty; frame[f + 2] = tz
            frame[f + 3] = nx; frame[f + 4] = ny; frame[f + 5] = nz
            frame[f + 6] = ty * nz - tz * ny; frame[f + 7] = tz * nx - tx * nz; frame[f + 8] = tx * ny - ty * nx
        }
    }

    private fun length(x: Float, y: Float, z: Float) = sqrt(x * x + y * y + z * z)

    companion object {
        const val STRIDE = 64
        private const val STRANDS = 3
        /** Radians per metre. One full turn every 7 cm. */
        private const val TWIST = 90f
    }
}
