package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * The menus' pictures, drawn smooth: the play arrow, the computer (a screen with a smile), the
 * slingshot (Aim), the tapping hand (Easy, and the hints' ghost hand), and the trophy. Each is
 * drawn [size] pixels across, centred on ([cx], [cy]).
 */
class Icons {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    private val path = Path()
    private val box = RectF()

    fun play(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val r = size / 2
        path.reset()
        path.moveTo(cx - r * PLAY_BACK, cy - r)
        path.lineTo(cx + r, cy)
        path.lineTo(cx - r * PLAY_BACK, cy + r)
        path.close()
        fill.color = GREEN
        canvas.drawPath(path, fill)
        line.color = GREEN_DARK
        line.strokeWidth = size * EDGE
        canvas.drawPath(path, line)
    }

    fun computer(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val r = size / 2
        fill.color = SILVER
        box.set(cx - r, cy - r * SCREEN_TOP, cx + r, cy + r * SCREEN_LOW)
        canvas.drawRoundRect(box, r * ROUND, r * ROUND, fill)
        fill.color = DARK
        box.inset(r * BEZEL, r * BEZEL)
        canvas.drawRoundRect(box, r * ROUND, r * ROUND, fill)
        fill.color = CYAN
        canvas.drawCircle(cx - r * EYE_APART, cy - r * EYE_UP, r * EYE, fill)
        canvas.drawCircle(cx + r * EYE_APART, cy - r * EYE_UP, r * EYE, fill)
        line.color = CYAN
        line.strokeWidth = r * SMILE_WIDTH
        box.set(cx - r * SMILE, cy - r * SMILE_UP, cx + r * SMILE, cy + r * SMILE_LOW)
        canvas.drawArc(box, SMILE_FROM, SMILE_SWEEP, false, line)
        fill.color = SILVER
        box.set(cx - r * STAND, cy + r * SCREEN_LOW, cx + r * STAND, cy + r)
        canvas.drawRect(box, fill)
    }

    fun slingshot(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val r = size / 2
        line.color = WOOD
        line.strokeWidth = r * FORK
        canvas.drawLine(cx, cy + r, cx, cy, line)
        canvas.drawLine(cx, cy, cx - r * ARM, cy - r * ARM_UP, line)
        canvas.drawLine(cx, cy, cx + r * ARM, cy - r * ARM_UP, line)
        line.color = BAND
        line.strokeWidth = r * BAND_WIDTH
        path.reset()
        path.moveTo(cx - r * ARM, cy - r * ARM_UP)
        path.quadTo(cx, cy + r * POUCH, cx + r * ARM, cy - r * ARM_UP)
        canvas.drawPath(path, line)
    }

    /** A hand pointing up, its fingertip at ([tipX], [tipY]), [size] tall, [alpha] see-through. */
    fun hand(canvas: Canvas, tipX: Float, tipY: Float, size: Float, alpha: Int = OPAQUE) {
        val u = size / HAND_UNITS
        fill.color = (alpha shl ALPHA) or SKIN
        line.color = (alpha shl ALPHA) or OUTLINE
        line.strokeWidth = u * OUTLINE_WIDTH
        // The pointing finger, then the fist below it with three curled fingers and a thumb.
        box.set(tipX - u, tipY, tipX + u, tipY + u * FINGER)
        canvas.drawRoundRect(box, u, u, fill)
        canvas.drawRoundRect(box, u, u, line)
        box.set(tipX - u, tipY + u * FIST_TOP, tipX + u * FIST_W, tipY + u * HAND_UNITS)
        canvas.drawRoundRect(box, u * FIST_ROUND, u * FIST_ROUND, fill)
        canvas.drawRoundRect(box, u * FIST_ROUND, u * FIST_ROUND, line)
        for (k in 1..KNUCKLES) {
            val x = tipX + u * (k * KNUCKLE_STEP - 1)
            canvas.drawLine(x, tipY + u * FIST_TOP, x, tipY + u * KNUCKLE_LONG, line)
        }
        box.set(tipX - u * THUMB_OUT, tipY + u * THUMB_TOP, tipX + u, tipY + u * THUMB_LOW)
        canvas.drawRoundRect(box, u, u, fill)
        canvas.drawRoundRect(box, u, u, line)
    }

    fun trophy(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val r = size / 2
        fill.color = GOLD
        box.set(cx - r * CUP, cy - r, cx + r * CUP, cy + r * CUP_LOW)
        canvas.drawArc(box, 0f, HALF_TURN, true, fill)
        canvas.drawRect(cx - r * CUP, cy - r, cx + r * CUP, cy - r * CUP_RIM, fill)
        line.color = GOLD
        line.strokeWidth = r * HANDLE
        box.set(cx - r, cy - r * HANDLE_TOP, cx - r * CUP, cy)
        canvas.drawArc(box, QUARTER_TURN, HALF_TURN, false, line)
        box.set(cx + r * CUP, cy - r * HANDLE_TOP, cx + r, cy)
        canvas.drawArc(box, -QUARTER_TURN, HALF_TURN, false, line)
        fill.color = GOLD_DARK
        canvas.drawRect(cx - r * STEM, cy, cx + r * STEM, cy + r * STEM_LOW, fill)
        canvas.drawRect(cx - r * BASE, cy + r * STEM_LOW, cx + r * BASE, cy + r, fill)
    }

    private companion object {
        const val OPAQUE = 255
        const val ALPHA = 24
        const val EDGE = 0.04f
        const val PLAY_BACK = 0.7f
        const val GREEN = 0xFF66BB6A.toInt()
        const val GREEN_DARK = 0xFF2E7D32.toInt()
        const val SILVER = 0xFFB0BEC5.toInt()
        const val DARK = 0xFF1A1A2E.toInt()
        const val CYAN = 0xFF4DD0E1.toInt()
        const val SCREEN_TOP = 0.8f
        const val SCREEN_LOW = 0.5f
        const val ROUND = 0.18f
        const val BEZEL = 0.12f
        const val EYE_APART = 0.35f
        const val EYE_UP = 0.3f
        const val EYE = 0.1f
        const val SMILE = 0.35f
        const val SMILE_UP = 0.3f
        const val SMILE_LOW = 0.25f
        const val SMILE_WIDTH = 0.08f
        const val SMILE_FROM = 20f
        const val SMILE_SWEEP = 140f
        const val STAND = 0.15f
        const val WOOD = 0xFF8D6E63.toInt()
        const val BAND = 0xFFE57373.toInt()
        const val FORK = 0.18f
        const val ARM = 0.6f
        const val ARM_UP = 0.8f
        const val POUCH = 0.3f
        const val BAND_WIDTH = 0.08f
        const val SKIN = 0xFFFFFF
        const val OUTLINE = 0x607D8B
        const val HAND_UNITS = 12f
        const val OUTLINE_WIDTH = 0.35f
        const val FINGER = 6.5f
        const val FIST_TOP = 5f
        const val FIST_W = 6.5f
        const val FIST_ROUND = 2f
        const val KNUCKLES = 2
        const val KNUCKLE_STEP = 2.5f
        const val KNUCKLE_LONG = 7f
        const val THUMB_OUT = 3f
        const val THUMB_TOP = 7f
        const val THUMB_LOW = 9.5f
        const val GOLD = 0xFFFFD54F.toInt()
        const val GOLD_DARK = 0xFFFF8F00.toInt()
        const val CUP = 0.6f
        const val CUP_LOW = 0.3f
        const val CUP_RIM = 0.4f
        const val HANDLE = 0.12f
        const val HANDLE_TOP = 0.8f
        const val STEM = 0.12f
        const val STEM_LOW = 0.6f
        const val BASE = 0.45f
        const val HALF_TURN = 180f
        const val QUARTER_TURN = 90f
    }
}
