package org.odclcslkrpb5k.frogs.core

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.float
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlin.math.abs
import kotlin.math.sqrt

private const val LEAPS = 200

private val TWO = listOf(Player(FrogKind.TREE, Control.AIM), Player(FrogKind.BLUE, Control.AIM))

/** Steps [g] until [stop] or [limit] ticks, every player asking [act] each tick. */
private fun run(
    g: Game,
    limit: Int,
    act: (Game) -> List<Act?> = { emptyList() },
    stop: (Game) -> Boolean,
): Game {
    var w = g
    var n = 0
    while (!stop(w) && n++ < limit) w = w.step(act(w))
    return w
}

class GameTest :
    StringSpec({
        "an easy leap lands on the other pad, for every frog, from anywhere on its pad" {
            checkAll(Arb.enum<FrogKind>(), Arb.float(-1f, 1f, includeNaNs = false)) { kind, raw ->
                val along = raw.coerceIn(-1f, 1f) * (Pond.PAD_HALF - 0.2f)
                val start = Frog(kind, Pond.LEFT.middle + along)
                var f = Jumping.leap(start)
                var n = 0
                while (f.doing == Doing.LEAPING && n++ < 10 * Game.RATE) f =
                    Jumping.move(f, n.toLong())
                f.doing shouldBe Doing.SITTING
                check(Pond.padAt(f.x) == Pond.RIGHT) { "$kind from $along landed at ${f.x}" }
            }
        }

        "a launch is no faster than the frog can manage; bigger frogs leap higher" {
            checkAll(
                Arb.enum<FrogKind>(),
                Arb.float(-50f, 50f, includeNaNs = false),
                Arb.float(-50f, 50f, includeNaNs = false),
            ) { kind, vx, vy ->
                val f =
                    Jumping.launch(
                        Frog(kind, Pond.LEFT.middle),
                        vx.coerceIn(-50f, 50f),
                        vy.coerceIn(-50f, 50f),
                    )
                check(sqrt(f.vx * f.vx + f.vy * f.vy) <= Jumping.mostSpeed(kind) + 0.001f)
                check(f.vy > 0f) { "a launch always goes up" }
            }
            check(
                FrogKind.BULL.jump > FrogKind.TREE.jump && FrogKind.TREE.jump > FrogKind.GOLDEN.jump
            )
        }

        "missing the pads is a splash, then a swim back to the nearest pad, sitting again" {
            val start = Game.start(1, TWO)
            val g = start.step(listOf(Act.Launch(-4f, 8f), null))
            val f = g.frogs[0]
            f.doing shouldBe Doing.LEAPING
            val fell = run(g, 5 * Game.RATE) { it.frogs[0].doing == Doing.SWIMMING }
            fell.splashes[0] shouldBe 1
            check(Pond.padAt(fell.frogs[0].x) == null) { "fell in at ${fell.frogs[0].x}" }
            val back = run(fell, 10 * Game.RATE) { it.frogs[0].doing == Doing.SITTING }
            checkNotNull(Pond.padAt(back.frogs[0].x)) { "climbed out at ${back.frogs[0].x}" }
        }

        "a tongue that touches a bug catches it, once, for its points" {
            // A bullfrog (bugs come close to it) and a slow gnat just beyond its shy distance.
            val start =
                Game.start(
                    1,
                    listOf(Player(FrogKind.BULL, Control.AIM), Player(FrogKind.BLUE, Control.AIM)),
                )
            // Bugs fly no lower than Bug.LOWEST: the frog is raised to meet one there.
            val f = start.frogs[0].let { it.copy(y = Bug.LOWEST - (it.mouthY - it.y)) }
            val bug = Bug(BugKind.GNAT, f.mouthX + 1.2f, f.mouthY, 0f, born = start.tick)
            var g =
                start.copy(
                    frogs = listOf(f, start.frogs[1]),
                    bugs = listOf(bug),
                    nextBug = Long.MAX_VALUE,
                )
            g = g.step(listOf(Act.Lick, null))
            repeat(Frog.LICK_TICKS.toInt()) { g = g.step(listOf(null, null)) }
            g.scores[0] shouldBe BugKind.GNAT.points
            g.catches[0] shouldBe 1
            g.bugs.count { it.flying } shouldBe 0
        }

        "an easy frog licks by itself when a bug is in front of it in the air; an aiming one does not" {
            fun licks(control: Control): Int {
                val players =
                    listOf(Player(FrogKind.TREE, control), Player(FrogKind.BLUE, Control.AIM))
                var g = Game.start(1, players).copy(nextBug = Long.MAX_VALUE)
                g =
                    g.step(
                        listOf(
                            if (control == Control.EASY) Act.Leap else Act.Launch(4.7f, 13.6f),
                            null,
                        )
                    )
                // A bug just in front of her mouth as she rises.
                repeat(10) { g = g.step(listOf(null, null)) }
                val f = g.frogs[0]
                g =
                    g.copy(
                        bugs =
                            listOf(Bug(BugKind.FLY, f.mouthX + 0.8f, f.mouthY, 0f, born = g.tick))
                    )
                repeat(5) { g = g.step(listOf(null, null)) }
                return g.licks[0]
            }
            licks(Control.EASY) shouldBe 1
            licks(Control.AIM) shouldBe 0
        }

        "bugs shy away sooner from bright frogs than from camouflaged ones" {
            fun closest(kind: FrogKind): Float {
                val f = Frog(kind, 8f, y = 4f)
                var b = Bug(BugKind.FLY, 3f, f.mouthY, BugKind.FLY.speed, lane = f.mouthY)
                var least = Float.MAX_VALUE
                for (t in 0L until 6L * Game.RATE) {
                    b = b.step(t, listOf(f), turn = false)
                    least = minOf(least, abs(b.y - f.mouthY) + abs(b.x - f.mouthX))
                }
                return least
            }
            check(closest(FrogKind.GOLDEN) > closest(FrogKind.BULL) + 0.5f) {
                "golden ${closest(FrogKind.GOLDEN)}, bull ${closest(FrogKind.BULL)}"
            }
        }

        "the aiming arc is the flight the frog really takes" {
            checkAll(
                Arb.enum<FrogKind>(),
                Arb.float(-8f, 8f, includeNaNs = false),
                Arb.float(3f, 15f, includeNaNs = false),
            ) { kind, rvx, rvy ->
                val vx = rvx.coerceIn(-8f, 8f)
                val vy = rvy.coerceIn(3f, 15f)
                val f = Frog(kind, Pond.LEFT.middle)
                val path = Jumping.path(f, vx, vy, 30, 4)
                var w = Jumping.launch(f, vx, vy)
                var t = 0L
                for (p in path) {
                    repeat(4) { w = Jumping.move(w, t++) }
                    p shouldBe (w.x to w.y)
                }
            }
        }

        "four leaps in five are plain hops; the rest are tricks, every one coming up; the same game picks the same" {
            fun tricks(seed: Long): List<Trick> {
                var g = Game.start(seed, TWO).copy(nextBug = Long.MAX_VALUE)
                val seen = mutableListOf<Trick>()
                repeat(LEAPS) {
                    g = g.step(listOf(Act.Launch(0f, 8f), null))
                    seen += g.frogs[0].trick
                    val f = g.frogs[0]
                    check(f.leapAt == g.tick - 1 && f.flight > 0)
                    var n = 0
                    while (g.frogs[0].doing != Doing.SITTING && n++ < 5 * Game.RATE) g =
                        g.step(listOf(null, null))
                }
                return seen
            }
            val seen = tricks(3)
            val plain = seen.count { it == Trick.HOP }.toFloat() / seen.size
            check(plain in 0.7f..0.9f) { "plain hops $plain" }
            seen.toSet() shouldBe Trick.entries.toSet()
            seen shouldBe tricks(3)
        }

        "the tongue turns with the frog: out from its mouth, the way its nose points" {
            val f =
                Frog(
                    FrogKind.TREE,
                    5f,
                    y = 4f,
                    doing = Doing.LEAPING,
                    trick = Trick.BACKFLIP,
                    leapAt = 0,
                    flight = 100,
                )
            // At rest the tongue points straight ahead.
            Frog(FrogKind.TREE, 5f).tongueWay(0) shouldBe (1f to 0f)
            // A quarter of the way round a backflip the nose, and the tongue, point up.
            val quarter = (0L..100L).first { t -> f.turn(t).flip >= (Math.PI / 2).toFloat() }
            val (wx, wy) = f.tongueWay(quarter)
            check(wy > 0.95f && kotlin.math.abs(wx) < 0.3f) { "tongue way ($wx, $wy)" }
            val (mx, my) = f.mouth(quarter)
            check(
                my > f.middleY + f.kind.length * 0.4f &&
                    kotlin.math.abs(mx - f.x) < f.kind.length * 0.2f
            ) {
                "mouth ($mx, $my), middle ${f.middleY}"
            }
        }

        "the day lasts three minutes, dawn to dusk; then night, and nothing more happens" {
            val day = Day(1)
            day.phase(0) shouldBe Phase.DAWN
            day.phase(Day.TICKS - 1) shouldBe Phase.DUSK
            Day.TICKS shouldBe 3L * 60 * Game.RATE
            val night = Game.start(1, TWO).copy(tick = Day.TICKS)
            check(night.over)
            val later =
                run(night, 2 * Game.RATE, { listOf(Act.Lick, Act.Launch(3f, 9f)) }) { false }
            later.frogs shouldBe night.frogs
            later.scores shouldBe night.scores
        }

        "one gentle shower each afternoon, and fewer bugs come while it rains" {
            checkAll(50, Arb.long()) { seed ->
                val day = Day(seed)
                check(day.phase(day.rainFrom) == Phase.AFTERNOON) {
                    "rain at ${day.share(day.rainFrom)}"
                }
                check(day.rainTo - day.rainFrom in 10L * Game.RATE..25L * Game.RATE)
            }
            fun sent(ticks: Int, rain: Boolean): Int {
                val seed = (1L..500L).first { Day(it).raining(Day(it).rainFrom) == true }
                val day = Day(seed)
                val at = if (rain) day.rainFrom else day.rainTo + 5 * Game.RATE
                var g = Game.start(seed, TWO).copy(tick = at, nextBug = at)
                val before = g.sent
                repeat(ticks) { g = g.step(listOf(null, null)) }
                return g.sent - before
            }
            check(sent(10 * Game.RATE, rain = true) < sent(10 * Game.RATE, rain = false))
        }

        "the same seed and the same acts always play out the same way" {
            checkAll(10, Arb.long()) { seed ->
                fun play(): Game {
                    var g =
                        Game.start(
                            seed,
                            listOf(
                                Player(FrogKind.TREE, Control.EASY),
                                Player(FrogKind.BULL, Control.AIM, computer = true),
                            ),
                        )
                    repeat(20 * Game.RATE) { t ->
                        g = g.step(listOf(if (t % 90 == 0) Act.Leap else null, null))
                    }
                    return g
                }
                play() shouldBe play()
            }
        }
    })
