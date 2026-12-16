package org.odclcslkrpb5k.frogs.core

/**
 * The frogs a player may choose, after real ones, each with its own trade-off: how high it jumps
 * ([jump], units above the pad at the top of a leap), how far its tongue reaches ([tongue], units),
 * and how bright it is ([bright], 0 camouflaged to 1 brightest): bugs shy away from bright frogs
 * sooner. Append only (saved by position).
 */
enum class FrogKind(val jump: Float, val tongue: Float, val bright: Float) {
    /** Green tree frog: all-round, and green on green. */
    TREE(TREE_JUMP, TREE_TONGUE, TREE_BRIGHT),

    /** Bullfrog, olive-brown: big leaps, well hidden, but a short tongue. */
    BULL(BULL_JUMP, BULL_TONGUE, BULL_BRIGHT),

    /** Blue poison-dart frog: small leaps, very bright, a long tongue. */
    BLUE(BLUE_JUMP, BLUE_TONGUE, BLUE_BRIGHT),

    /** Golden poison frog: small, the brightest, the longest tongue. */
    GOLDEN(GOLDEN_JUMP, GOLDEN_TONGUE, GOLDEN_BRIGHT),

    /** Tomato frog, red-orange: middling leaps, bright, a middling tongue. */
    TOMATO(TOMATO_JUMP, TOMATO_TONGUE, TOMATO_BRIGHT),
}

private const val TREE_JUMP = 5.2f
private const val TREE_TONGUE = 2.0f
private const val TREE_BRIGHT = 0.3f
private const val BULL_JUMP = 6.2f
private const val BULL_TONGUE = 1.6f
private const val BULL_BRIGHT = 0.15f
private const val BLUE_JUMP = 4.4f
private const val BLUE_TONGUE = 2.6f
private const val BLUE_BRIGHT = 0.8f
private const val GOLDEN_JUMP = 4.1f
private const val GOLDEN_TONGUE = 2.9f
private const val GOLDEN_BRIGHT = 1.0f
private const val TOMATO_JUMP = 5.0f
private const val TOMATO_TONGUE = 2.2f
private const val TOMATO_BRIGHT = 0.65f

/**
 * How a player plays: [EASY], a tap leaps a fixed arc to the other pad and back, never into the
 * water, and the tongue flicks out by itself; [AIM], a drag back from the frog launches it like a
 * slingshot, a tap in the air lashes the tongue, and missing the pads is a swim back.
 */
enum class Control {
    EASY,
    AIM,
}

/**
 * A trick a frog does in the air, one picked at random for each leap: [SPIN] (a full turn about its
 * upright axis), [BACKFLIP] (over backwards, nose up), [BARREL] (a roll along its body),
 * [CANNONBALL] (legs tucked in, a double tumble), [CORKSCREW] (a spin and a roll at once).
 */
enum class Trick {
    SPIN,
    BACKFLIP,
    BARREL,
    CANNONBALL,
    CORKSCREW,
}

/** What a frog is doing. */
enum class Doing {
    SITTING,
    LEAPING,
    SWIMMING,
}

/**
 * A frog: its [kind], where it is ([x], [y]), its velocity while leaping ([vx], [vy]), which way it
 * faces ([facing], -1 left or 1 right), what it is [doing], when its tongue last flicked out
 * ([lickAt], or null), and the leap's target pad for an easy leap.
 */
data class Frog(
    val kind: FrogKind,
    val x: Float,
    val y: Float = Pond.PAD_Y,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Float = 1f,
    val doing: Doing = Doing.SITTING,
    val lickAt: Long? = null,
    /** When it fell in (swimming), or 0. */
    val splashAt: Long = 0,
    /** The trick it does in this leap, when the leap began, and how long it should take (ticks). */
    val trick: Trick = Trick.SPIN,
    val leapAt: Long = 0,
    val flight: Long = 1,
) {
    /** How far through its leap at [tick], 0 to 1 (for its trick). */
    fun progress(tick: Long): Float = ((tick - leapAt).toFloat() / flight).coerceIn(0f, 1f)

    /** How far its tongue reaches out at [tick], 0 when it is in. */
    fun tongue(tick: Long): Float {
        val at = lickAt ?: return 0f
        val d = tick - at
        if (d !in 0 until LICK_TICKS) return 0f
        return kind.tongue * kotlin.math.sin(Math.PI.toFloat() * d / LICK_TICKS)
    }

    /** Where its mouth is: its tongue comes out from here, along [facing]. */
    val mouthX: Float
        get() = x + facing * MOUTH_AHEAD

    val mouthY: Float
        get() = y + MOUTH_UP

    companion object {
        /** How long a lick lasts, out and back, and how soon the tongue can flick out again. */
        const val LICK_TICKS: Long = 18
        const val LICK_AGAIN: Long = 24
        const val MOUTH_AHEAD: Float = 0.35f
        const val MOUTH_UP: Float = 0.4f
    }
}
