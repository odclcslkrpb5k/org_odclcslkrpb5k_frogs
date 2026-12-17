package org.odclcslkrpb5k.frogs

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import org.odclcslkrpb5k.frogs.core.Sprite
import org.odclcslkrpb5k.frogs.core.Sprites

/**
 * Pixel art for the screens: each sprite turned into a bitmap once (in a palette), drawn scaled
 * without smoothing so it stays crisp. Also the shared text. Main thread or the render thread only.
 */
class Art {
    private val crisp = Paint().apply { isFilterBitmap = false }
    private val rect = RectF()
    private val cache = mutableMapOf<Pair<Sprite, Map<Char, Int>>, Bitmap>()

    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val text =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            isFakeBoldText = true
            setShadowLayer(SHADOW, 0f, 0f, Color.BLACK)
        }

    fun bitmap(sprite: Sprite, palette: Map<Char, Int> = Sprites.PALETTE): Bitmap =
        cache.getOrPut(sprite to palette) {
            Bitmap.createBitmap(
                sprite.pixels(palette),
                sprite.width,
                sprite.height,
                Bitmap.Config.ARGB_8888,
            )
        }

    /** [sprite] [width] pixels wide, keeping its shape, centred on ([cx], [cy]). */
    fun draw(canvas: Canvas, sprite: Sprite, cx: Float, cy: Float, width: Float) {
        drawIn(canvas, bitmap(sprite), cx, cy, width)
    }

    /** As [draw], in another [palette] (the beacon's dark lamp). */
    fun drawIn(canvas: Canvas, b: Bitmap, cx: Float, cy: Float, width: Float) {
        val h = width * b.height / b.width
        rect.set(cx - width / 2, cy - h / 2, cx + width / 2, cy + h / 2)
        canvas.drawBitmap(b, null, rect, crisp)
    }

    private companion object {
        const val SHADOW = 6f
    }
}
