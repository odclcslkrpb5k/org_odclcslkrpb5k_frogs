package org.odclcslkrpb5k.frogs

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import org.odclcslkrpb5k.frogs.core.Pond

/**
 * The swamp around the pond, made fresh for each game from its seed and drawn once into a small
 * bitmap ([WIDE] by [HIGH] chunky pixels, one per [PIXEL] screen pixels), clear where the sky
 * shows: a far treeline, the bank behind the pond with reeds and cattails, cypress trees at the
 * sides hung with moss, now and then a stump, the water with its ripples, the two lily pads (a pink
 * lily on one), and grass in the near corners.
 */
class Scenery(val seed: Long) {
    /** The swamp, drawn once. */
    val bitmap: Bitmap = createBitmap(WIDE, HIGH).also { paint(Pen(Canvas(it))) }

    private fun paint(c: Pen) {
        treeline(c)
        bank(c)
        val trees = 2 + (unit(TREES_SALT) * 3).toInt()
        repeat(trees) { i -> cypress(c, i, trees) }
        if (unit(STUMP_SALT) < STUMP_CHANCE) stump(c)
        water(c)
        for (pad in Pond.PADS) pad(c, pad.middle)
        lily(c)
        grass(c)
    }

    /** A jagged line of far trees, low behind the bank. */
    private fun treeline(c: Pen) {
        val base = y(Pond.WATER_Y) - BANK_HIGH
        for (x in 0 until WIDE) {
            val top = base - FAR_LOW - (wave(x, FAR_SALT) * FAR_RISE).toInt()
            c.dot(x, top, 1, base - top, FAR)
        }
    }

    /** The bank behind the pond: grass with darker tufts, reeds and cattails. */
    private fun bank(c: Pen) {
        val water = y(Pond.WATER_Y)
        for (x in 0 until WIDE) {
            val top = water - BANK_HIGH + (wave(x, BANK_SALT) * BANK_WOBBLE).toInt()
            c.dot(x, top, 1, water - top, BANK)
            if (unit(x * TUFT_SALT) < TUFTS) c.dot(x, top + 1, 1, 2, BANK_DARK)
        }
        val reeds = REEDS_LEAST + (unit(REEDS_SALT) * REEDS_MORE).toInt()
        repeat(reeds) { i ->
            val x = (unit(i * REED_SALT + 1) * WIDE).toInt()
            val tall = REED_LEAST + (unit(i * REED_SALT + 2) * REED_MORE).toInt()
            val foot = water - BANK_HIGH / 2
            c.dot(x, foot - tall, 1, tall, REED)
            if (unit(i * REED_SALT + CATTAIL_SALT) < CATTAILS)
                c.dot(x - 1, foot - tall - CATTAIL, CATTAIL_WIDE, CATTAIL, CATTAIL_BROWN)
        }
    }

    /** Cypress tree [i] of [count], at the sides: a flared trunk, a ragged crown, hanging moss. */
    private fun cypress(c: Pen, i: Int, count: Int) {
        val left = i % 2 == 0
        val along = unit(i * TREE_SALT + 1) * SIDE
        val x = (if (left) along else WIDE - along).toInt()
        val foot = y(Pond.WATER_Y) - BANK_HIGH / 2
        val top = CROWN_TOP + (unit(i * TREE_SALT + 2) * CROWN_DROP).toInt() + i * count
        val trunk = TRUNK_LEAST + (unit(i * TREE_SALT + 3) * TRUNK_MORE).toInt()
        for (yy in top until foot) {
            // Wider towards the water: a cypress's flared foot.
            val flare = if (foot - yy < FLARE) (FLARE - (foot - yy)) / 2 else 0
            c.dot(x - trunk / 2 - flare, yy, trunk + flare * 2, 1, TRUNK)
        }
        // Bark: darker lines down the trunk.
        for (b in 0 until trunk step BARK_EVERY) c.dot(x - trunk / 2 + b, top, 1, foot - top, BARK)
        val crown = CROWN_LEAST + (unit(i * TREE_SALT + 4) * CROWN_MORE).toInt()
        repeat(BLOBS) { b ->
            val bx = x + ((unit(i * TREE_SALT + b * BLOB_SALT) - HALF) * crown * 2).toInt()
            val by = top + ((unit(i * TREE_SALT + b * BLOB_SALT + 1)) * crown).toInt()
            val r = BLOB_LEAST + (unit(i * TREE_SALT + b * BLOB_SALT + 2) * BLOB_MORE).toInt()
            c.disc(bx, by, r, if (b % LIGHT_EVERY == 0) LEAF_LIGHT else LEAF)
            // Sunlit leaves on the top of each clump.
            c.disc(bx - r / SUN_PART, by - r / 2, r / SUN_PART, LEAF_SUN)
        }
        repeat(MOSS) { m ->
            val mx = x + ((unit(i * TREE_SALT + m * MOSS_SALT) - HALF) * crown * 2).toInt()
            val my = top + crown
            val long = MOSS_LEAST + (unit(i * TREE_SALT + m * MOSS_SALT + 1) * MOSS_MORE).toInt()
            c.dot(mx, my, 1, long, MOSS_GREY)
        }
    }

    private fun stump(c: Pen) {
        val x = (STUMP_FROM + unit(STUMP_SALT + 1) * STUMP_SPAN).toInt()
        val foot = y(Pond.WATER_Y) - 2
        c.dot(x, foot - STUMP_HIGH, STUMP_WIDE, STUMP_HIGH, TRUNK)
        c.dot(x, foot - STUMP_HIGH, STUMP_WIDE, 1, STUMP_TOP)
    }

    /** The water: blue, lighter ripples. */
    private fun water(c: Pen) {
        val top = y(Pond.WATER_Y)
        c.dot(0, top, WIDE, HIGH - top, WATER)
        repeat(RIPPLES) { r ->
            val rx = (unit(r * RIPPLE_SALT) * WIDE).toInt()
            val ry = top + 2 + (unit(r * RIPPLE_SALT + 1) * (HIGH - top - 3)).toInt()
            c.dot(rx, ry, RIPPLE_LONG, 1, RIPPLE)
        }
    }

    /** A lily pad at [middle] across: a flat green oval with veins and a notch. */
    private fun pad(c: Pen, middle: Float) {
        val cx = (middle * PER_UNIT).toInt()
        val half = (Pond.PAD_HALF * PER_UNIT).toInt()
        val top = y(Pond.PAD_Y)
        val deep = y(Pond.WATER_Y) - top + PAD_BELOW
        for (row in 0 until deep) {
            val k = (row + HALF) / deep * 2 - 1
            val w = (half * kotlin.math.sqrt((1 - k * k).coerceAtLeast(0f))).toInt()
            c.dot(cx - w, top + row, w * 2, 1, if (row == 0) PAD_LIGHT else PAD)
        }
        for (v in -VEINS..VEINS) c.dot(cx + v * half / (VEINS + 1), top + 1, 1, deep - 2, PAD_DARK)
        c.dot(cx + half / 2, top + 1, NOTCH, deep - 1, WATER)
    }

    private fun lily(c: Pen) {
        val pad = if (unit(LILY_SALT) < HALF) Pond.LEFT else Pond.RIGHT
        val x = ((pad.middle + (unit(LILY_SALT + 1) - HALF) * Pond.PAD_HALF) * PER_UNIT).toInt()
        val yy = y(Pond.PAD_Y) - 2
        c.dot(x - 1, yy, LILY_WIDE, 2, LILY)
        c.dot(x, yy - 1, 1, 1, LILY_HEART)
    }

    /** Tall grass in the near corners. */
    private fun grass(c: Pen) {
        repeat(GRASS) { g ->
            val left = g % 2 == 0
            val x =
                (if (left) unit(g * GRASS_SALT) * CORNER else WIDE - unit(g * GRASS_SALT) * CORNER)
                    .toInt()
            val tall = GRASS_LEAST + (unit(g * GRASS_SALT + 1) * GRASS_MORE).toInt()
            c.dot(x, HIGH - tall, 1, tall, if (g % LIGHT_EVERY == 0) BANK_DARK else BANK)
        }
    }

    /** A smooth bumpy line, 0..1, along [x]. */
    private fun wave(x: Int, salt: Int): Float {
        val a = unit(salt) * WAVE_PHASE
        val v = kotlin.math.sin(x * WAVE_A + a) + kotlin.math.sin(x * WAVE_B + a * 2) * HALF
        return ((v + WAVE_SPAN) / (2 * WAVE_SPAN)).toFloat()
    }

    /** A number in 0..1 for [n] in this swamp, the same every time. */
    private fun unit(n: Int): Float {
        var h = seed xor (n * MIX_A)
        h = (h xor (h ushr SHIFT)) * MIX_B
        h = h xor (h ushr SHIFT)
        return (h and MASK).toFloat() / MASK
    }

    companion object {
        const val WIDE = 480
        const val HIGH = 300
        const val PIXEL = 4

        /** Chunky pixels per world unit. */
        const val PER_UNIT = WIDE / Pond.WIDTH

        /** The chunky-pixel row of world height [y]. */
        fun y(y: Float): Int = (HIGH - y * PER_UNIT).toInt()

        private const val HALF = 0.5f
        private const val BANK_HIGH = 32
        private const val BANK_WOBBLE = 6f
        private const val FAR_LOW = 12
        private const val FAR_RISE = 32f
        private const val TUFTS = 0.2f
        private const val REEDS_LEAST = 28
        private const val REEDS_MORE = 20f
        private const val REED_LEAST = 16
        private const val REED_MORE = 28f
        private const val CATTAILS = 0.5f
        private const val CATTAIL = 10
        private const val CATTAIL_WIDE = 6
        private const val CATTAIL_SALT = 3
        private const val LIGHT_EVERY = 3
        private const val LILY_WIDE = 6
        private const val SIDE = 72f
        private const val CROWN_TOP = 12
        private const val CROWN_DROP = 36f
        private const val TRUNK_LEAST = 8
        private const val TRUNK_MORE = 8f
        private const val FLARE = 20
        private const val CROWN_LEAST = 28
        private const val CROWN_MORE = 20f
        private const val BLOBS = 16
        private const val BLOB_LEAST = 10
        private const val BLOB_MORE = 10f
        private const val MOSS = 22
        private const val MOSS_LEAST = 10
        private const val MOSS_MORE = 24f
        private const val STUMP_CHANCE = 0.6f
        private const val STUMP_FROM = 180f
        private const val STUMP_SPAN = 120f
        private const val STUMP_HIGH = 14
        private const val STUMP_WIDE = 12
        private const val RIPPLES = 60
        private const val RIPPLE_LONG = 8
        private const val PAD_BELOW = 4
        private const val VEINS = 2
        private const val NOTCH = 2
        private const val GRASS = 50
        private const val CORNER = 60f
        private const val GRASS_LEAST = 12
        private const val GRASS_MORE = 24f
        private const val WAVE_PHASE = 6.28
        private const val WAVE_A = 0.045
        private const val WAVE_B = 0.115
        private const val WAVE_SPAN = 1.5
        private const val TREES_SALT = 1
        private const val STUMP_SALT = 2
        private const val FAR_SALT = 3
        private const val BANK_SALT = 4
        private const val TUFT_SALT = 5
        private const val REEDS_SALT = 6
        private const val REED_SALT = 17
        private const val TREE_SALT = 101
        private const val BLOB_SALT = 7
        private const val MOSS_SALT = 13
        private const val RIPPLE_SALT = 31
        private const val LILY_SALT = 41
        private const val GRASS_SALT = 53
        private const val MIX_A = -0x61C8864680B583EBL
        private const val MIX_B = -0x40A7B892E31B1A47L
        private const val SHIFT = 31
        private const val MASK = 0xFFFFFFL
        private const val FAR = 0xFF2E5E4E.toInt()
        private const val BANK = 0xFF3E8E41.toInt()
        private const val BANK_DARK = 0xFF2B6A2E.toInt()
        private const val REED = 0xFF5D9C3A.toInt()
        private const val CATTAIL_BROWN = 0xFF6D4C2F.toInt()
        private const val TRUNK = 0xFF6B4A32.toInt()
        private const val STUMP_TOP = 0xFFA1887F.toInt()
        private const val LEAF = 0xFF2E7D32.toInt()
        private const val LEAF_LIGHT = 0xFF4CAF50.toInt()
        private const val LEAF_SUN = 0xFF81C784.toInt()
        private const val BARK = 0xFF4E342E.toInt()
        private const val BARK_EVERY = 3
        private const val SUN_PART = 3
        private const val MOSS_GREY = 0xFF8FA58A.toInt()
        private const val WATER = 0xFF2F6FB0.toInt()
        private const val RIPPLE = 0xFF5B95CF.toInt()
        private const val PAD = 0xFF43A047.toInt()
        private const val PAD_LIGHT = 0xFF7CC576.toInt()
        private const val PAD_DARK = 0xFF2E7D32.toInt()
        private const val LILY = 0xFFF48FB1.toInt()
        private const val LILY_HEART = 0xFFFFEB3B.toInt()
    }
}

/** Chunky pixels on [canvas]: rectangles and discs. */
private class Pen(private val canvas: Canvas) {
    private val paint = Paint()

    fun dot(x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    fun disc(cx: Int, cy: Int, r: Int, color: Int) {
        for (dy in -r..r) {
            val w = kotlin.math.sqrt((r * r - dy * dy).toFloat()).toInt()
            dot(cx - w, cy + dy, w * 2 + 1, 1, color)
        }
    }
}
