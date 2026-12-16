package org.odclcslkrpb5k.frogs.core

/**
 * Bugs come and go: a new one every second or so (fewer in the shower, when they shelter), up to a
 * few at a time, of the kinds that fly at this time of day, from either edge at any height; each
 * wanders, sometimes turns back, darts from frogs; caught ones are swallowed (gone after a moment),
 * and ones that fly off the edge are gone.
 */
internal object Swarming {
    fun step(g: Game): Game {
        val moved =
            g.bugs
                .map { b -> b.step(g.tick, g.frogs, turns(g, b)) }
                .filter { b ->
                    !b.gone && (b.flying || g.tick - (b.caughtAt ?: 0) < Bug.SWALLOW_TICKS)
                }
        return spawn(g.copy(bugs = moved))
    }

    private fun turns(g: Game, b: Bug): Boolean =
        unit(g.seed, b.born * TURN_SALT + g.tick) < b.kind.turns * Game.DT

    private fun spawn(g: Game): Game {
        val phase = g.day.phase(g.tick)
        val flying = g.bugs.count { it.flying }
        if (g.tick < g.nextBug || flying >= most(phase)) return g
        val n = g.sent
        val kind = pick(phase, unit(g.seed, n * KIND_SALT))
        val left = unit(g.seed, n * SIDE_SALT) < HALF
        val lane = Bug.LOWEST + LANE_LOW + unit(g.seed, n * LANE_SALT) * LANE_SPAN
        val x = if (left) -EDGE_IN else Pond.WIDTH + EDGE_IN
        val bug =
            Bug(kind, x, lane, if (left) kind.speed else -kind.speed, lane = lane, born = g.tick)
        val gap = GAP_LEAST + unit(g.seed, n * GAP_SALT) * GAP_MORE
        val wait = (gap * if (g.day.raining(g.tick)) SHELTER else 1f).toLong()
        return g.copy(bugs = g.bugs + bug, sent = n + 1, nextBug = g.tick + wait)
    }

    /** Bugs flying at once in each part of the day. */
    private fun most(phase: Phase): Int = if (phase == Phase.DUSK) MOST_DUSK else MOST

    /** A kind for [phase], weighted, from [u] in 0..1. */
    private fun pick(phase: Phase, u: Float): BugKind {
        val weights = WEIGHTS.getValue(phase)
        var left = u * weights.map { it.second }.sum()
        for ((kind, w) in weights) {
            left -= w
            if (left <= 0f) return kind
        }
        return weights.last().first
    }

    /** A number in 0..1 from [seed] and [n], the same every time. */
    fun unit(seed: Long, n: Long): Float {
        var h = seed xor (n * MIX_A)
        h = (h xor (h ushr SHIFT)) * MIX_B
        h = h xor (h ushr SHIFT)
        return (h and MASK).toFloat() / MASK
    }

    private fun unit(seed: Long, n: Int): Float = unit(seed, n.toLong())

    private val WEIGHTS: Map<Phase, List<Pair<BugKind, Float>>> =
        mapOf(
            Phase.DAWN to listOf(BugKind.GNAT to 6f, BugKind.FLY to 2f),
            Phase.MORNING to listOf(BugKind.FLY to 5f, BugKind.GNAT to 2f, BugKind.DRAGONFLY to 1f),
            Phase.NOON to listOf(BugKind.FLY to 4f, BugKind.DRAGONFLY to 3f),
            Phase.AFTERNOON to
                listOf(BugKind.FLY to 4f, BugKind.DRAGONFLY to 2f, BugKind.MOTH to 1f),
            Phase.EVENING to listOf(BugKind.MOTH to 3f, BugKind.FLY to 3f, BugKind.FIREFLY to 2f),
            Phase.DUSK to listOf(BugKind.FIREFLY to 5f, BugKind.MOTH to 3f),
        )

    private const val MOST = 5
    private const val MOST_DUSK = 6
    private const val HALF = 0.5f
    private const val LANE_LOW = 0.4f
    private const val LANE_SPAN = 4.4f
    private const val EDGE_IN = 0.8f
    private const val GAP_LEAST = 0.6f * Game.RATE
    private const val GAP_MORE = 1.0f * Game.RATE
    private const val SHELTER = 2.5f
    private const val KIND_SALT = 7
    private const val SIDE_SALT = 13
    private const val LANE_SALT = 17
    private const val GAP_SALT = 23
    private const val TURN_SALT = 31
    private const val MIX_A = -0x61C8864680B583EBL
    private const val MIX_B = -0x40A7B892E31B1A47L
    private const val SHIFT = 31
    private const val MASK = 0xFFFFFFL
}
