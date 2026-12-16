package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import org.odclcslkrpb5k.frogs.core.Placed
import org.odclcslkrpb5k.frogs.core.Sprites

/**
 * Draws a model's placed cubes ([org.odclcslkrpb5k.frogs.core.Voxels.place]), farthest first, each
 * a square a little bigger than its spacing (so no gaps show), farther ones a little darker so the
 * shape reads, in a palette (each frog's own colors).
 */
class VoxelPainter(private val art: Art) {
    /** [placed] with its middle at ([cx], [cy]), [u] pixels a cube, colored from [palette]. */
    fun draw(
        canvas: Canvas,
        placed: List<Placed>,
        at: Pair<Float, Float>,
        u: Float,
        palette: Map<Char, Int> = Sprites.PALETTE,
    ) {
        if (placed.isEmpty()) return
        val (cx, cy) = at
        val far = placed.first().near
        val span = (placed.last().near - far).coerceAtLeast(1f)
        val half = u * CUBE / 2
        for (p in placed) {
            val light = DARKEST + (1 - DARKEST) * (p.near - far) / span
            art.fill.color = shade(palette.getValue(p.color), light)
            val x = cx + p.x * u
            val y = cy - p.y * u
            canvas.drawRect(x - half, y - half, x + half, y + half, art.fill)
        }
    }

    private companion object {
        /** [color] with its red, green and blue scaled by [light]. */
        fun shade(color: Int, light: Float): Int {
            fun channel(shift: Int) = (((color ushr shift) and BYTE) * light).toInt() shl shift
            return (color and ALPHA_MASK) or channel(RED) or channel(GREEN) or channel(0)
        }

        const val CUBE = 1.12f
        const val DARKEST = 0.62f
        const val BYTE = 0xFF
        const val RED = 16
        const val GREEN = 8
        const val ALPHA_MASK = -0x1000000
    }
}
