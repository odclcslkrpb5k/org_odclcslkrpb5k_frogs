package org.odclcslkrpb5k.frogs.core

/**
 * What a tick sounds like: the frogs (a leap's boing, a tongue's flick, a gulp, a splash, and now
 * and then a croak, each frog's own pitch), and the swamp around (birds at dawn, insects through
 * the day, the frogs and peepers swelling at dusk and louder still into the night, rain in the
 * shower), each call at a rate set by the time of day, at random but the same for the same game.
 */
internal object Sounds {
    fun of(before: Game, after: Game, heard: (Tone) -> Unit) {
        for (i in after.players.indices) {
            if (after.leaps[i] > before.leaps[i]) heard(Tones.LEAP)
            if (after.licks[i] > before.licks[i]) heard(Tones.LICK)
            if (after.catches[i] > before.catches[i]) heard(Tones.GULP)
            if (after.splashes[i] > before.splashes[i]) heard(Tones.SPLASH)
            if (chance(after, CROAK_SALT + i, CROAK_RATE)) heard(Tones.croak(after.players[i].kind))
        }
        for ((tone, rate) in swamp(after)) if (chance(after, tone.name.hashCode(), rate))
            heard(tone)
    }

    /** Each swamp call and how many a second it makes now. */
    fun swamp(g: Game): List<Pair<Tone, Float>> {
        val share = g.day.share(g.tick)
        // Into the night (the fade), louder and louder.
        val night = ((g.tick - Day.TICKS).toFloat() / Session.FADE_TICKS).coerceIn(0f, 1f)
        val dusk = ((share - Phase.EVENING.from) / (1 - Phase.EVENING.from)).coerceIn(0f, 1f)
        val dawn = (1 - share / Phase.NOON.from).coerceIn(0f, 1f)
        val rain = if (g.day.raining(g.tick)) 1f else 0f
        val chorus = dusk + night * NIGHT_SWELL
        return listOf(
            Tones.BIRD to dawn * BIRDS,
            Tones.CRICKET to (CRICKETS * (1 - dawn) + chorus * CRICKETS),
            Tones.PEEPER to chorus * PEEPERS,
            Tones.BULLFROG to chorus * BULLFROGS,
            Tones.CICADA to (1 - dawn) * (1 - dusk) * (1 - night) * CICADAS,
            Tones.RAIN to rain * RAIN_DROPS,
            Tones.THUNDER to rain * THUNDERS,
        )
    }

    private fun chance(g: Game, salt: Int, perSecond: Float): Boolean =
        Swarming.unit(g.seed + salt * SALT, g.tick) < perSecond * Game.DT

    private const val CROAK_SALT = 101
    private const val CROAK_RATE = 0.12f
    private const val NIGHT_SWELL = 2f
    private const val BIRDS = 1.6f
    private const val CRICKETS = 0.6f
    private const val PEEPERS = 2.5f
    private const val BULLFROGS = 0.5f
    private const val CICADAS = 0.15f
    private const val RAIN_DROPS = 3f
    private const val THUNDERS = 0.05f
    private const val SALT = 7919L
}
