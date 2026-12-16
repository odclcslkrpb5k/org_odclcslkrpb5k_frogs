package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.sin
import org.odclcslkrpb5k.frogs.core.Day
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Pond
import org.odclcslkrpb5k.frogs.core.Session

/**
 * The swamp at a time of day: the sky's colors from dawn to dusk (the only clock she sees), the sun
 * crossing it and the moon at the end, drifting clouds, the swamp's scenery, its light warm at dawn
 * and dusk and darker into the evening; mist at dawn, rain and its ripples in the shower, a rainbow
 * after; and the fade to black as night falls.
 */
class SwampPainter(private val art: Art) {
    private val crisp = Paint().apply { isFilterBitmap = false }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val box = RectF()
    private var scenery: Scenery? = null

    fun draw(canvas: Canvas, g: Game) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val day = g.day
        val share = day.share(g.tick)
        sky(canvas, share, day.raining(g.tick))
        sun(canvas, share)
        clouds(canvas, g.seed, g.tick, skyAt(share).second)
        val s = scenery?.takeIf { it.seed == g.seed } ?: Scenery(g.seed).also { scenery = it }
        box.set(0f, 0f, w, h)
        canvas.drawBitmap(s.bitmap, null, box, crisp)
        rainbow(canvas, day.rainbowAt(g.tick))
        if (day.raining(g.tick)) rain(canvas, g.tick)
        light(canvas, share)
        mist(canvas, day.mist(g.tick))
        val night = ((g.tick - Day.TICKS).toFloat() / Session.FADE_TICKS).coerceIn(0f, 1f)
        if (night > 0f) {
            art.fill.color = ((night * OPAQUE).toInt() shl ALPHA) or BLACK
            canvas.drawRect(0f, 0f, w, h, art.fill)
        }
    }

    /** The sky: bands from its top color to its horizon color, for this time of day. */
    private fun sky(canvas: Canvas, share: Float, raining: Boolean) {
        val (top, low) = skyAt(share)
        val h = canvas.height * SKY_DEPTH
        for (b in 0 until BANDS) {
            var c = blend(top, low, b / (BANDS - 1f))
            if (raining) c = blend(c, RAIN_GREY, RAIN_DULL)
            art.fill.color = c
            canvas.drawRect(
                0f,
                h * b / BANDS,
                canvas.width.toFloat(),
                h * (b + 1) / BANDS + 1,
                art.fill,
            )
        }
        art.fill.color = blend(low, low, 0f)
        canvas.drawRect(0f, h, canvas.width.toFloat(), canvas.height.toFloat(), art.fill)
    }

    /** The sun across the sky (rising left, setting right, yellow to orange), the moon at dusk. */
    private fun sun(canvas: Canvas, share: Float) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val x = w * (SUN_FROM + share * SUN_ACROSS)
        val y = h * (SUN_LOW - SUN_RISE * sin(PI * share).toFloat())
        art.fill.color = blend(SUN_NOON, SUN_LOW_COLOR, kotlin.math.abs(share - HALF) * 2)
        pixelDisc(canvas, x, y, h * SUN_SIZE)
        if (share > MOON_FROM) {
            val k = (share - MOON_FROM) / (1 - MOON_FROM)
            art.fill.color = MOON
            pixelDisc(canvas, w * MOON_X, h * (MOON_LOW - k * MOON_RISE), h * MOON_SIZE)
        }
    }

    /**
     * A few soft clouds, drifting slowly, solid (see-through puffs overlapped into stripes), lit by
     * the sky.
     */
    private fun clouds(canvas: Canvas, seed: Long, tick: Long, horizon: Int) {
        val w = canvas.width.toFloat()
        art.fill.color = blend(CLOUD, horizon, CLOUD_TINT)
        for (i in 0 until CLOUDS) {
            val u = unit(seed, i)
            val x = ((u * w + tick * CLOUD_DRIFT * (1 + i)) % (w + CLOUD_W)) - CLOUD_W / 2
            val y = canvas.height * (CLOUD_TOP + unit(seed, i + CLOUDS) * CLOUD_SPAN)
            for (p in 0 until CLOUD_PUFFS) {
                val px = x + p * CLOUD_W / CLOUD_PUFFS
                val r = CLOUD_W / CLOUD_PUFFS * (1 + unit(seed, i * CLOUD_PUFFS + p) * HALF)
                pixelDisc(canvas, px, y, r)
            }
        }
    }

    /** The light of the hour: warm at dawn, a dusky tint and darkening towards night. */
    private fun light(canvas: Canvas, share: Float) {
        val warm = (1 - share / WARM_GONE).coerceIn(0f, 1f)
        if (warm > 0f) {
            art.fill.color = ((warm * WARM_ALPHA).toInt() shl ALPHA) or WARM
            canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), art.fill)
        }
        val dark = ((share - DARK_FROM) / (1 - DARK_FROM)).coerceIn(0f, 1f)
        if (dark > 0f) {
            art.fill.color = ((dark * DUSK_ALPHA).toInt() shl ALPHA) or DUSK
            canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), art.fill)
        }
    }

    private fun mist(canvas: Canvas, thick: Float) {
        if (thick <= 0f) return
        val h = canvas.height.toFloat()
        for (b in 0 until MIST_BANDS) {
            val k = b / MIST_BANDS.toFloat()
            art.fill.color = ((thick * MIST_ALPHA * (1 - k)).toInt() shl ALPHA) or MIST
            canvas.drawRect(0f, h * (MIST_LOW - k * MIST_HIGH), canvas.width.toFloat(), h, art.fill)
        }
    }

    /** Rain: streaks falling, and rings spreading on the water. */
    private fun rain(canvas: Canvas, tick: Long) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        art.fill.color = RAIN
        for (i in 0 until DROPS) {
            val x = (unit(RAIN_SEED, i) * w + tick * RAIN_SLANT) % w
            val y = (unit(RAIN_SEED, i + DROPS) * h + tick * RAIN_FALL) % h
            canvas.drawRect(x, y, x + DROP_W, y + DROP_LONG, art.fill)
        }
        val water = h - Pond.WATER_Y * h / Pond.HEIGHT
        ring.color = RAIN
        ring.strokeWidth = DROP_W
        for (i in 0 until RINGS) {
            val age = (tick + i * RING_GAP) % RING_TICKS
            val x =
                unit(RAIN_SEED, i * RING_SALT + ((tick + i * RING_GAP) / RING_TICKS).toInt()) * w
            val r = age.toFloat() / RING_TICKS * RING_REACH
            box.set(
                x - r,
                water + RING_DOWN - r * RING_FLAT,
                x + r,
                water + RING_DOWN + r * RING_FLAT,
            )
            canvas.drawOval(box, ring)
        }
    }

    /** A rainbow arcing over the swamp, as strong as [k]. */
    private fun rainbow(canvas: Canvas, k: Float) {
        if (k <= 0f) return
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        ring.strokeWidth = h * BOW_WIDTH
        for ((i, c) in BOW.withIndex()) {
            ring.color = ((k * BOW_ALPHA).toInt() shl ALPHA) or c
            val r = h * BOW_RADIUS - i * ring.strokeWidth
            canvas.drawCircle(w / 2, h * BOW_FOOT, r, ring)
        }
    }

    /** A disc of chunky pixels, like the rest of the art. */
    private fun pixelDisc(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val px = Scenery.PIXEL.toFloat()
        val n = (r / px).toInt()
        for (dy in -n..n) {
            val half = kotlin.math.sqrt((n * n - dy * dy).toFloat()) * px
            val y = cy + dy * px
            canvas.drawRect(cx - half, y, cx + half, y + px, art.fill)
        }
    }

    private companion object {
        /** Sky colors (top, horizon) at each point of the day, blended between. */
        val SKY: List<Triple<Float, Int, Int>> =
            listOf(
                Triple(0f, 0xFF3B4A7A.toInt(), 0xFFF4A27B.toInt()),
                Triple(0.12f, 0xFF6FA8DC.toInt(), 0xFFCFE8F5.toInt()),
                Triple(0.35f, 0xFF3E8ED8.toInt(), 0xFFA6D4F2.toInt()),
                Triple(0.5f, 0xFF4A90D0.toInt(), 0xFFC5DDEB.toInt()),
                Triple(0.72f, 0xFF5B6FA8.toInt(), 0xFFF2B36B.toInt()),
                Triple(0.86f, 0xFF2B2550.toInt(), 0xFFC0607A.toInt()),
                Triple(1f, 0xFF0A0A1E.toInt(), 0xFF1A1A3A.toInt()),
            )

        fun skyAt(share: Float): Pair<Int, Int> {
            val next = SKY.indexOfFirst { it.first >= share }.coerceAtLeast(1)
            val (a, b) = SKY[next - 1] to SKY[next]
            val k = ((share - a.first) / (b.first - a.first)).coerceIn(0f, 1f)
            return blend(a.second, b.second, k) to blend(a.third, b.third, k)
        }

        /** [a] blended towards [b] by [k] (0 to 1), opaque. */
        fun blend(a: Int, b: Int, k: Float): Int {
            fun ch(shift: Int) =
                (((a ushr shift) and BYTE) * (1 - k) + ((b ushr shift) and BYTE) * k).toInt()
            return (OPAQUE shl ALPHA) or (ch(RED) shl RED) or (ch(GREEN) shl GREEN) or ch(0)
        }

        fun unit(seed: Long, i: Int): Float {
            var x = seed xor (i * MIX)
            x = (x xor (x ushr SHIFT)) * MIX
            return ((x ushr SHIFT) and MASK).toFloat() / MASK
        }

        val BOW = intArrayOf(0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x1E88E5, 0x8E24AA)
        const val HALF = 0.5f
        const val SKY_DEPTH = 0.8f
        const val BANDS = 16
        const val RAIN_DULL = 0.45f
        const val RAIN_GREY = 0xFF8A949E.toInt()
        const val SUN_FROM = 0.1f
        const val SUN_ACROSS = 0.8f
        const val SUN_LOW = 0.62f
        const val SUN_RISE = 0.5f
        const val SUN_SIZE = 0.05f
        const val SUN_NOON = 0xFFFFF176.toInt()
        const val SUN_LOW_COLOR = 0xFFFF8A50.toInt()
        const val MOON_FROM = 0.88f
        const val MOON_X = 0.8f
        const val MOON_LOW = 0.45f
        const val MOON_RISE = 0.25f
        const val MOON_SIZE = 0.035f
        const val MOON = 0xFFF5F5DC.toInt()
        const val CLOUDS = 4
        const val CLOUD_PUFFS = 4
        const val CLOUD_W = 260f
        const val CLOUD_TOP = 0.08f
        const val CLOUD_SPAN = 0.22f
        const val CLOUD_DRIFT = 0.12f
        const val CLOUD = 0xFFFFFFFF.toInt()
        const val CLOUD_TINT = 0.35f
        const val WARM_GONE = 0.15f
        const val WARM_ALPHA = 60
        const val WARM = 0xFF8A65
        const val DARK_FROM = 0.7f
        const val DUSK_ALPHA = 150
        const val DUSK = 0x1A1040
        const val MIST_BANDS = 6
        const val MIST_ALPHA = 140
        const val MIST_LOW = 1f
        const val MIST_HIGH = 0.35f
        const val MIST = 0xE0E8F0
        const val DROPS = 90
        const val RAIN_SEED = 77L
        const val RAIN_SLANT = 2f
        const val RAIN_FALL = 22f
        const val DROP_W = 3f
        const val DROP_LONG = 26f
        const val RAIN = 0xAADCEBFA.toInt()
        const val RINGS = 10
        const val RING_GAP = 13L
        const val RING_TICKS = 40L
        const val RING_SALT = 7
        const val RING_REACH = 40f
        const val RING_FLAT = 0.3f
        const val RING_DOWN = 60f
        const val BOW_WIDTH = 0.02f
        const val BOW_ALPHA = 120
        const val BOW_RADIUS = 0.75f
        const val BOW_FOOT = 0.95f
        const val OPAQUE = 255
        const val ALPHA = 24
        const val RED = 16
        const val GREEN = 8
        const val BYTE = 0xFF
        const val BLACK = 0x000000
        const val MIX = -0x61C8864680B583EBL
        const val SHIFT = 31
        const val MASK = 0xFFFFL
    }
}
