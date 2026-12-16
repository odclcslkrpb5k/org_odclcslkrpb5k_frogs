package org.odclcslkrpb5k.frogs.core

/** What a hint shows a player: tap to leap (Easy), drag back to aim, tap in the air to lick. */
enum class Hint {
    TAP,
    DRAG,
    LICK,
}

/** The screens: choosing frogs, playing (through the fade to night), and the scores. */
sealed interface Screen {
    data object Setup : Screen

    data class Playing(val game: Game) : Screen

    /** The game is over and the night has fallen: the scores, and a New Game button. */
    data class Ended(val game: Game) : Screen
}

/**
 * What the players chose: one player (the other frog the computer's) or [two]; each player's frog
 * ([kinds]: never the same twice) and how they play ([controls]).
 */
data class Setup(
    val two: Boolean = false,
    val kinds: List<FrogKind> = listOf(FrogKind.TREE, FrogKind.BLUE),
    val controls: List<Control> = listOf(Control.EASY, Control.EASY),
) {
    /** Player [p] takes [kind]; if the other has it, the other gets a frog nobody has. */
    fun choose(p: Int, kind: FrogKind): Setup {
        val other = 1 - p
        val now = kinds.toMutableList().also { it[p] = kind }
        if (now[other] == kind) now[other] = FrogKind.entries.first { it != kind && it != kinds[p] }
        return copy(kinds = now)
    }

    fun control(p: Int, c: Control): Setup =
        copy(controls = controls.toMutableList().also { it[p] = c })

    /** The players of a game with these choices. */
    val players: List<Player>
        get() =
            listOf(
                Player(kinds[0], controls[0]),
                Player(kinds[1], if (two) controls[1] else Control.AIM, computer = !two),
            )
}

/**
 * The game as the screen runs it: what the players chose ([setup]), the screen, and (from it) the
 * sounds. Everything lives here: the screen only reads it and steps it.
 */
class Session(private val seed: Long) {
    var setup: Setup = Setup()
        private set

    var screen: Screen = Screen.Setup
        private set

    var tick: Long = 0
        private set

    private var games = 0L

    /** How many times each [Hint]'s thing has been done (kept between games). */
    val learned: IntArray = IntArray(BestCodec.HINTS)

    /**
     * The hint for player [p] now, if any, while they are still learning it: sitting, how to leap
     * (a tap, or a drag back to aim); in the air, aiming, how to lick.
     */
    fun hint(p: Int): Hint? {
        val g = (screen as? Screen.Playing)?.game ?: return null
        val player = g.players.getOrNull(p) ?: return null
        if (player.computer || g.over) return null
        val f = g.frogs[p]
        val h =
            when {
                f.doing == Doing.SITTING && player.control == Control.EASY -> Hint.TAP
                f.doing == Doing.SITTING -> Hint.DRAG
                f.doing == Doing.LEAPING && player.control == Control.AIM -> Hint.LICK
                else -> return null
            }
        return h.takeIf { learned[it.ordinal] < LEARNED }
    }

    fun choose(p: Int, kind: FrogKind) {
        if (screen == Screen.Setup) setup = setup.choose(p, kind)
    }

    fun control(p: Int, c: Control) {
        if (screen == Screen.Setup) setup = setup.control(p, c)
    }

    fun players(two: Boolean) {
        if (screen == Screen.Setup) setup = setup.copy(two = two)
    }

    /** From the setup: a new game, its swamp and weather its own. */
    fun start() {
        if (screen != Screen.Setup) return
        games++
        screen = Screen.Playing(Game.start(seed + games * GAME_MIX, setup.players))
    }

    /** From the scores: back to choosing (the same choices). */
    fun again() {
        if (screen is Screen.Ended) screen = Screen.Setup
    }

    /** One tick: the game, if one is on, with the players' [acts]; [heard] gets its sounds. */
    fun step(acts: List<Act?>, heard: (Tone) -> Unit = {}) {
        tick++
        val s = screen
        if (s !is Screen.Playing) return
        val before = s.game
        val after = before.step(acts)
        Sounds.of(before, after, heard)
        for (p in after.players.indices) {
            val control = after.players[p].control
            if (after.players[p].computer) continue
            if (after.leaps[p] > before.leaps[p])
                learned[(if (control == Control.EASY) Hint.TAP else Hint.DRAG).ordinal]++
            if (control == Control.AIM && after.licks[p] > before.licks[p])
                learned[Hint.LICK.ordinal]++
        }
        screen =
            if (after.tick >= Day.TICKS + FADE_TICKS) Screen.Ended(after) else Screen.Playing(after)
    }

    companion object {
        /** How long the fade to night lasts after the day ends. */
        const val FADE_TICKS: Long = 5L * Game.RATE

        /** Times a hint's thing is done before its hint stops showing. */
        const val LEARNED: Int = 3
        private const val GAME_MIX = 1_000_003L
    }
}
