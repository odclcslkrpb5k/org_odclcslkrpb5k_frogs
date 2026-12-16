package org.odclcslkrpb5k.frogs.core

import io.kotest.core.spec.style.StringSpec
import kotlin.math.abs

/**
 * A whole game, the first player a fixed-skill stand-in for a child ([skill]), the second the
 * computer, matching itself to her. Returns the two scores every half minute and at the end.
 */
private fun game(seed: Long, skill: Float, kind: FrogKind = FrogKind.TREE): List<Pair<Int, Int>> {
    val players =
        listOf(Player(kind, Control.AIM), Player(FrogKind.BULL, Control.AIM, computer = true))
    var g = Game.start(seed, players)
    var child = Brain(0, skill = skill, calibrates = false)
    val marks = mutableListOf<Pair<Int, Int>>()
    // Bounded by game time: a day that never ends must fail a test, not hang it.
    while (!g.over && g.tick < Day.TICKS + Game.RATE) {
        val (next, act) = child.think(g)
        child = next
        g = g.step(listOf(act, null))
        if (g.tick % (30L * Game.RATE) == 0L) marks += g.scores[0] to g.scores[1]
    }
    check(g.over) { "the day never ended" }
    return marks
}

class BrainTest :
    StringSpec({
        "a sharper fixed player catches more than a clumsy one" {
            val clumsy = (1L..3L).sumOf { game(it, 0.1f).last().first }
            val sharp = (1L..3L).sumOf { game(it, 0.9f).last().first }
            check(sharp > clumsy * 2) { "sharp $sharp, clumsy $clumsy" }
        }

        "against players of every skill, the computer frog ends close, and is ahead and behind by turns" {
            var aheadSometimes = 0
            var behindSometimes = 0
            for (skill in listOf(0.1f, 0.35f, 0.6f, 0.9f)) for (seed in 1L..2L) {
                val marks = game(seed, skill)
                val (her, it) = marks.last()
                val band = maxOf(CLOSE_POINTS, (her * CLOSE_SHARE).toInt())
                check(abs(her - it) <= band) { "skill $skill seed $seed: her $her, computer $it" }
                if (marks.any { (h, c) -> c > h }) aheadSometimes++
                if (marks.any { (h, c) -> c < h }) behindSometimes++
            }
            check(aheadSometimes >= 4 && behindSometimes >= 4) {
                "ahead in $aheadSometimes games, behind in $behindSometimes of 8"
            }
        }
    })

private const val CLOSE_POINTS = 100
private const val CLOSE_SHARE = 0.3f
