package org.odclcslkrpb5k.frogs.core

/** The parts of the day, in order, by the share of the day each begins at. */
enum class Phase(val from: Float) {
    DAWN(0f),
    MORNING(MORNING_FROM),
    NOON(NOON_FROM),
    AFTERNOON(AFTERNOON_FROM),
    EVENING(EVENING_FROM),
    DUSK(DUSK_FROM),
}

private const val MORNING_FROM = 0.12f
private const val NOON_FROM = 0.35f
private const val AFTERNOON_FROM = 0.5f
private const val EVENING_FROM = 0.72f
private const val DUSK_FROM = 0.86f

/**
 * The day: [TICKS] long (three minutes, as in the originals; five felt too long), dawn to dusk,
 * then night (the game is over). Its weather, the same for the same [seed]: mist at dawn, one
 * gentle shower in the afternoon (bugs shelter from it), and sometimes a rainbow after.
 */
data class Day(val seed: Long) {
    /** When the afternoon shower begins and ends (ticks), and whether a rainbow follows. */
    val rainFrom: Long = (TICKS * (RAIN_EARLIEST + unit(seed, 1) * RAIN_SPREAD)).toLong()
    val rainTo: Long = rainFrom + (RAIN_SHORTEST + unit(seed, 2) * RAIN_LONGER).toLong()
    val rainbow: Boolean = unit(seed, 3) < RAINBOW_CHANCE

    /** How far through the day [tick] is, 0 at dawn to 1 at nightfall. */
    fun share(tick: Long): Float = (tick.toFloat() / TICKS).coerceIn(0f, 1f)

    fun phase(tick: Long): Phase = Phase.entries.last { share(tick) >= it.from }

    fun night(tick: Long): Boolean = tick >= TICKS

    fun raining(tick: Long): Boolean = tick in rainFrom until rainTo

    /** How strong the rainbow is at [tick], 0 to 1 (rising and fading after the shower). */
    fun rainbowAt(tick: Long): Float {
        if (!rainbow || tick < rainTo) return 0f
        val k = (tick - rainTo).toFloat() / RAINBOW_TICKS
        return if (k >= 1f) 0f else kotlin.math.sin(Math.PI.toFloat() * k)
    }

    /** How thick the morning mist is at [tick], 0 to 1 (thinning through the morning). */
    fun mist(tick: Long): Float = (1f - share(tick) / MIST_GONE).coerceIn(0f, 1f) * MIST

    private fun unit(seed: Long, salt: Int): Float {
        var h = seed * MIX + salt * SALT
        h = h xor (h ushr SHIFT)
        h *= MIX
        return ((h ushr SHIFT) and MASK).toFloat() / MASK
    }

    companion object {
        const val TICKS: Long = 3L * 60 * Game.RATE
        private const val RAIN_EARLIEST = 0.52f
        private const val RAIN_SPREAD = 0.12f
        private const val RAIN_SHORTEST = 12f * Game.RATE
        private const val RAIN_LONGER = 8f * Game.RATE
        private const val RAINBOW_CHANCE = 0.6f
        private const val RAINBOW_TICKS = 14f * Game.RATE
        private const val MIST_GONE = 0.14f
        private const val MIST = 0.6f
        private const val MIX = -0x61C8864680B583EBL
        private const val SALT = 0x2545F4914F6CDD1DL
        private const val SHIFT = 29
        private const val MASK = 0xFFFFL
    }
}
