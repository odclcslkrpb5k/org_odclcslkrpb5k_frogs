package org.odclcslkrpb5k.frogs.core

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll

/** The game on, while one is. */
private fun Session.game(): Game = checkNotNull((screen as? Screen.Playing)?.game)

class SessionTest :
    StringSpec({
        "the two players never have the same frog, whatever they choose" {
            checkAll(Arb.int(0, 1), Arb.enum<FrogKind>(), Arb.int(0, 1), Arb.enum<FrogKind>()) {
                p1,
                k1,
                p2,
                k2 ->
                val s = Setup().choose(p1, k1).choose(p2, k2)
                s.kinds[0] shouldNotBe s.kinds[1]
            }
        }

        "one player plays the computer, on the right; two players play each other" {
            val one = Setup().players
            one[1].computer shouldBe true
            one[0].computer shouldBe false
            val two = Setup(two = true).players
            two.none { it.computer } shouldBe true
        }

        "setup, play, three minutes of day, the fade to night, the scores; then setup again" {
            val s = Session(1)
            s.screen shouldBe Screen.Setup
            s.start()
            s.screen.shouldBeInstanceOf<Screen.Playing>()
            repeat((Day.TICKS + Session.FADE_TICKS - 1).toInt()) { s.step(listOf(null, null)) }
            s.screen.shouldBeInstanceOf<Screen.Playing>()
            s.step(listOf(null, null))
            s.screen.shouldBeInstanceOf<Screen.Ended>()
            s.again()
            s.screen shouldBe Screen.Setup
        }

        "the swamp: birds at dawn, louder at dusk, louder still into the night" {
            val g = Game.start(1, Setup().players)
            fun loud(tick: Long) = Sounds.swamp(g.copy(tick = tick)).sumOf { it.second.toDouble() }
            fun birds(tick: Long) =
                Sounds.swamp(g.copy(tick = tick)).first { it.first == Tones.BIRD }.second
            check(birds(0) > birds(Day.TICKS / 2)) { "no birds at dawn" }
            val noon = loud((Day.TICKS * Phase.NOON.from).toLong())
            val dusk = loud(Day.TICKS - 1)
            val night = loud(Day.TICKS + Session.FADE_TICKS - 1)
            check(dusk > noon && night > dusk * 1.5) { "noon $noon, dusk $dusk, night $night" }
        }

        "a new player is shown how to leap, the right way for her mode, until she has done it three times" {
            val s = Session(1)
            s.start()
            s.step(listOf(null, null))
            s.hint(0) shouldBe Hint.TAP
            s.hint(1) shouldBe null // the computer
            var leaps = 0
            var n = 0
            while (leaps < Session.LEARNED && n++ < 60 * Game.RATE) {
                val g = s.game()
                val before = g.leaps[0]
                s.step(listOf(if (g.frogs[0].doing == Doing.SITTING) Act.Leap else null, null))
                if (s.game().leaps[0] > before) leaps++
            }
            // Sitting again (where the tap hint would show): no hint now.
            var m = 0
            while (s.game().frogs[0].doing != Doing.SITTING && m++ < 10 * Game.RATE) s.step(
                listOf(null, null)
            )
            s.game().frogs[0].doing shouldBe Doing.SITTING
            repeat(2 * Game.RATE) { s.step(listOf(null, null)) }
            s.hint(0) shouldBe null
            s.learned[Hint.TAP.ordinal] shouldBe Session.LEARNED
            // Aiming: drag to aim while sitting, until learned too.
            val aim = Session(2)
            aim.control(0, Control.AIM)
            aim.start()
            aim.step(listOf(null, null))
            aim.hint(0) shouldBe Hint.DRAG
        }
    })
