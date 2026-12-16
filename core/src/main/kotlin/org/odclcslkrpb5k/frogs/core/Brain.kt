package org.odclcslkrpb5k.frogs.core

import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The computer's frog for [player], playing as well as its [skill] (0 clumsy to 1 sharp): it picks
 * a bug it can reach, launches to meet it at the top of its leap, and licks as it comes near, with
 * aim, timing and pauses worse the lower its skill (so it misses believably: short, long, early,
 * now and then into the water). When it [calibrates], it keeps near its rival's score: every second
 * it nudges its skill down if it is ahead of where it should be and up if behind, where it should
 * be wobbling slowly above and below the rival, so it is sometimes ahead and sometimes behind. With
 * [calibrates] off it is a fixed player (the tests' stand-in for children of every skill).
 */
data class Brain(
    val player: Int,
    val skill: Float = START_SKILL,
    val calibrates: Boolean = true,
    val readyAt: Long = FIRST_LEAP,
) {
    /** Its thoughts this tick: itself, perhaps changed, and what it asks of its frog. */
    fun think(g: Game): Pair<Brain, Act?> {
        val me = if (calibrates && g.tick % Game.RATE == 0L) calibrated(g) else this
        val f = g.frogs[player]
        return when (f.doing) {
            Doing.SITTING -> me.leap(g, f)
            Doing.LEAPING -> me to me.lick(g, f)
            Doing.SWIMMING -> me to null
        }
    }

    /**
     * Its skill, moved a little towards the player's: her scoring so far, as a whole day's worth,
     * read on how scores grow with skill, then corrected for where it stands against her (ahead of
     * where it should be, a little worse; behind, a little better). A small step a second, so it
     * never swings from clumsy to sharp (it did, overshot, and a lead cannot be given back).
     */
    private fun calibrated(g: Game): Brain {
        val rival = g.scores.indices.firstOrNull { it != player } ?: return this
        val seconds = g.tick / Game.RATE
        if (seconds < SETTLING) return this
        val herDay = g.scores[rival].toFloat() * DAY_SECONDS / seconds
        val matched = (herDay - DAY_AT_LEAST) / DAY_PER_SKILL
        val should = g.scores[rival] + sin(2 * Math.PI.toFloat() * g.tick / WOBBLE_TICKS) * WOBBLE
        val gap = g.scores[player] - should
        val target = (matched + LEAN - gap / GAP_POINTS).coerceIn(LEAST_SKILL, MOST_SKILL)
        val step = (target - skill).coerceIn(-STEP, STEP)
        return copy(skill = skill + step)
    }

    /** Sitting: once it is ready, a launch at a bug it can reach. */
    private fun leap(g: Game, f: Frog): Pair<Brain, Act?> {
        if (g.tick < readyAt) return this to null
        val target =
            g.bugs
                .filter { b -> b.flying && reachable(f, b) }
                .minByOrNull { b -> abs(b.x - f.x) + abs(b.y - f.y) } ?: return this to null
        val clumsy = 1 - skill
        // To meet the bug with its mouth at the top of the leap.
        val rise = (target.y - (f.mouthY - f.y) - Pond.PAD_Y).coerceAtLeast(MIN_RISE)
        val vy = sqrt(2 * Pond.GRAVITY * rise)
        val flight = vy / Pond.GRAVITY
        val meetX = target.x + target.vx * flight
        val facing = if (meetX >= f.x) 1f else -1f
        val apexX = meetX - facing * f.kind.tongue * MEET_SHORT
        val vx = (apexX - f.x) / flight + noise(g, 1) * clumsy * NOISE_VX
        val vyNoisy = vy * (1 + noise(g, 2) * clumsy * NOISE_VY)
        val pause = PAUSE_LEAST + (clumsy * PAUSE_MORE * unit(g, PAUSE_SALT))
        val flightTicks = (2 * flight * Game.RATE).toLong()
        return copy(readyAt = g.tick + flightTicks + (pause * Game.RATE).toLong()) to
            Act.Launch(vx, vyNoisy)
    }

    /**
     * In the air: a lick when a bug comes in front, early or late by its clumsiness, or not at all.
     */
    private fun lick(g: Game, f: Frog): Act? {
        if (g.tick % LICK_CHECK != 0L) return null
        val clumsy = 1 - skill
        val reach = f.kind.tongue * (1 + clumsy * EARLY)
        val near =
            g.bugs.any { b ->
                val ahead = (b.x - f.mouthX) * f.facing
                b.flying && ahead in 0f..reach && abs(b.y - f.mouthY) < LICK_HEIGHT
            }
        val sure = LICK_LEAST + (1 - LICK_LEAST) * skill
        return if (near && unit(g, LICK_SALT) < sure) Act.Lick else null
    }

    private fun reachable(f: Frog, b: Bug): Boolean {
        val rise = b.y - (f.mouthY - f.y) - Pond.PAD_Y
        return rise in MIN_RISE..f.kind.jump * REACH && abs(b.x - f.x) < FARTHEST
    }

    /** Noise about -1.5 to 1.5, bunched around 0, the same for the same tick. */
    private fun noise(g: Game, salt: Int): Float =
        unit(g, salt) + unit(g, salt + NOISE_SALT) + unit(g, salt + 2 * NOISE_SALT) - NOISE_MIDDLE

    private fun unit(g: Game, salt: Int): Float =
        Swarming.unit(g.seed + player * PLAYER_SALT, g.tick * SALTS + salt)

    companion object {
        const val START_SKILL: Float = 0.25f
        const val LEAST_SKILL: Float = 0.02f
        const val MOST_SKILL: Float = 0.98f

        /** How far above and below its rival it wobbles (points), and how slowly. */
        const val WOBBLE: Float = 40f
        const val WOBBLE_TICKS: Float = 45f * Game.RATE
        /** Seconds before it starts matching: too little to judge her by before. */
        private const val SETTLING = 8L
        private const val DAY_SECONDS = Day.TICKS / Game.RATE

        /** A whole day's points at the least skill, and how many more each unit of skill brings. */
        private const val DAY_AT_LEAST = 0f
        private const val DAY_PER_SKILL = 1350f
        private const val GAP_POINTS = 400f

        /** A little above her reading: read alone, it trailed her in most games. */
        private const val LEAN = 0.06f
        private const val STEP = 0.05f
        private const val FIRST_LEAP = 2L * Game.RATE
        private const val MIN_RISE = 0.6f
        private const val REACH = 0.95f
        private const val FARTHEST = 9f
        private const val MEET_SHORT = 0.5f
        private const val NOISE_VX = 7f
        private const val NOISE_VY = 0.2f
        private const val PAUSE_LEAST = 0.3f
        private const val PAUSE_MORE = 6f
        private const val LICK_CHECK = 4L
        private const val EARLY = 0.9f
        private const val LICK_HEIGHT = 0.55f
        private const val LICK_LEAST = 0.05f
        private const val PAUSE_SALT = 3
        private const val LICK_SALT = 5
        private const val NOISE_SALT = 11
        private const val NOISE_MIDDLE = 1.5f
        private const val PLAYER_SALT = 977L
        private const val SALTS = 64L
    }
}
