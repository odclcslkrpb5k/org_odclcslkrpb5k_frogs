package org.odclcslkrpb5k.frogs.core

import kotlin.math.PI
import kotlin.math.sin

/** A game sound, as 16-bit mono samples at [Tones.RATE]. */
class Tone(val name: String, val samples: ShortArray)

/** What a note sounds like. */
enum class Wave {
    /** A pure tone. */
    SINE,

    /** A buzz: odd harmonics, square-ish but soft-edged, so it never clicks. */
    BUZZ,

    /** A hiss or a crunch: noise smoothed below the note's pitch (higher pitch, brighter). */
    NOISE,

    /** An engine's roar: a buzz with rumbling noise under it. */
    ROAR,
}

/**
 * The game's sounds, made from waves when the game starts: no recordings, so they are original,
 * tiny, and the same on every device. Each note fades in and out over a few milliseconds and stays
 * well below full scale. A note can slide from one pitch to another and wobble around it.
 */
object Tones {
    const val RATE: Int = 22_050

    /** Loudest sample, as a share of full scale. */
    const val PEAK: Double = 0.35

    /** A leap: a springy boing up. */
    val LEAP: Tone = Tone("leap", notes(listOf(Note(220.0, 0.16, to = 520.0, wobble = 25.0))))

    /** A tongue flicking out: a quick thwip. */
    val LICK: Tone = Tone("lick", notes(listOf(Note(1700.0, 0.06, to = 900.0, wave = Wave.NOISE))))

    /** A bug caught: a gulp. */
    val GULP: Tone =
        Tone("gulp", notes(listOf(Note(420.0, 0.06, to = 200.0), Note(160.0, 0.1, to = 110.0))))

    /** A frog falling in: a splash. */
    val SPLASH: Tone =
        Tone("splash", notes(listOf(Note(1200.0, 0.4, to = 300.0, wave = Wave.NOISE))))

    /** Each frog's croak: bigger frogs deeper. */
    private val CROAKS: Map<FrogKind, Tone> =
        mapOf(
            FrogKind.TREE to croakAt("croak tree", 300.0),
            FrogKind.BULL to croakAt("croak bull", 110.0),
            FrogKind.BLUE to croakAt("croak blue", 520.0),
            FrogKind.GOLDEN to croakAt("croak golden", 640.0),
            FrogKind.TOMATO to croakAt("croak tomato", 380.0),
        )

    fun croak(kind: FrogKind): Tone = CROAKS.getValue(kind)

    /** A bird at dawn: two quick rising chirps. */
    val BIRD: Tone =
        Tone(
            "bird",
            notes(
                listOf(
                    Note(2400.0, 0.07, to = 3100.0, gain = AMBIENT),
                    Note(0.0, 0.05),
                    Note(2600.0, 0.09, to = 3400.0, gain = AMBIENT),
                )
            ),
        )

    /** A cricket: a trill. */
    val CRICKET: Tone =
        Tone(
            "cricket",
            notes(
                List(6) { i ->
                    if (i % 2 == 0) Note(4200.0, 0.03, gain = AMBIENT) else Note(0.0, 0.03)
                }
            ),
        )

    /** A spring peeper: a high rising peep. */
    val PEEPER: Tone =
        Tone("peeper", notes(listOf(Note(2600.0, 0.12, to = 3000.0, gain = AMBIENT))))

    /** A far bullfrog: a deep jug-o-rum. */
    val BULLFROG: Tone =
        Tone(
            "bullfrog",
            notes(
                listOf(
                    Note(95.0, 0.18, wave = Wave.BUZZ, gain = AMBIENT),
                    Note(80.0, 0.3, to = 70.0, wave = Wave.BUZZ, gain = AMBIENT),
                )
            ),
        )

    /** A cicada in the heat of the day: a long buzzing whine. */
    val CICADA: Tone =
        Tone(
            "cicada",
            notes(listOf(Note(3800.0, 1.6, wave = Wave.BUZZ, wobble = 60.0, gain = AMBIENT))),
        )

    /** Rain: a patter. */
    val RAIN: Tone =
        Tone("rain", notes(listOf(Note(1500.0, 0.8, wave = Wave.NOISE, gain = AMBIENT))))

    /** Thunder, far off and soft. */
    val THUNDER: Tone =
        Tone("thunder", notes(listOf(Note(90.0, 2.0, to = 40.0, wave = Wave.ROAR, gain = AMBIENT))))

    /** A choice on the setup screen: a soft blip. */
    val PICK: Tone = Tone("pick", notes(listOf(Note(1047.0, 0.07), Note(1319.0, 0.12))))

    /** The game beginning: a run up. */
    val BEGIN: Tone =
        Tone(
            "begin",
            notes(listOf(Note(523.0, 0.1), Note(659.0, 0.1), Note(784.0, 0.1), Note(1047.0, 0.25))),
        )

    val ALL: List<Tone> =
        listOf(LEAP, LICK, GULP, SPLASH) +
            CROAKS.values +
            listOf(BIRD, CRICKET, PEEPER, BULLFROG, CICADA, RAIN, THUNDER, PICK, BEGIN)

    /** A croak at [hertz]: two buzzing ribbits, falling. */
    private fun croakNotes(hertz: Double): List<Note> =
        listOf(
            Note(hertz, RIBBIT, to = hertz * FALL, wave = Wave.BUZZ),
            Note(0.0, RIBBIT_GAP),
            Note(hertz * SECOND, RIBBIT_LONG, to = hertz * SECOND * FALL, wave = Wave.BUZZ),
        )

    private fun croakAt(name: String, hertz: Double): Tone = Tone(name, notes(croakNotes(hertz)))

    /**
     * How many of [tone] may sound at once. A sound is never cut short (stopping a wave mid-cycle
     * clicks); one asked for while all its copies sound is skipped. Peepers, crickets and licks
     * come close together, so they have three; the rest two.
     */
    fun voices(tone: Tone): Int = if (tone == PEEPER || tone == CRICKET || tone == LICK) BUSY else 2

    /**
     * A note of [seconds], sliding from [hertz] to [to], [wobble] hertz up and down around that
     * [WOBBLE_HERTZ] times a second; [hertz] 0 with a sine is a rest.
     */
    private class Note(
        val hertz: Double,
        val seconds: Double,
        val to: Double = hertz,
        val wave: Wave = Wave.SINE,
        val wobble: Double = 0.0,
        /** How loud, as a share of [PEAK]: the swamp's calls are background. */
        val gain: Double = 1.0,
    )

    private fun notes(notes: List<Note>): ShortArray {
        val out = ShortArray(notes.sumOf { (it.seconds * RATE).toInt() })
        var at = 0
        for (note in notes) {
            val n = (note.seconds * RATE).toInt()
            val fade = minOf((FADE_SECONDS * RATE).toInt(), n / 2)
            var phase = 0.0
            val noise = Noise(at.toLong())
            for (i in 0 until n) {
                val envelope = minOf(1.0, i.toDouble() / fade, (n - 1 - i).toDouble() / fade)
                val t = i.toDouble() / RATE
                val hertz =
                    note.hertz +
                        (note.to - note.hertz) * i / n +
                        note.wobble * sin(2 * PI * WOBBLE_HERTZ * t)
                phase += 2 * PI * hertz / RATE
                val value =
                    when (note.wave) {
                        Wave.SINE -> sin(phase)
                        Wave.BUZZ -> buzz(phase, hertz)
                        Wave.NOISE -> noise.next(hertz)
                        Wave.ROAR ->
                            buzz(phase, hertz) * ROAR_BUZZ + noise.next(hertz * RUMBLE) * ROAR_NOISE
                    }
                out[at + i] =
                    (value * envelope * note.gain * PEAK * Short.MAX_VALUE).toInt().toShort()
            }
            at += n
        }
        return out
    }

    /**
     * Odd harmonics to the seventh, each weaker, scaled to stay within -1..1; none above [BUZZ_TOP]
     * hertz, so a high buzz stays smooth.
     */
    private fun buzz(phase: Double, hertz: Double): Double {
        var sum = 0.0
        for (k in 1..BUZZ_LAST step 2) if (k == 1 || k * hertz < BUZZ_TOP) sum += sin(k * phase) / k
        return sum / BUZZ_SCALE
    }

    /**
     * Noise, the same every time from [seed], smoothed twice below a pitch (so it never clicks) and
     * scaled back up to about -1..1.
     */
    private class Noise(seed: Long) {
        private var state = seed * NOISE_MIX + 1
        private var once = 0.0
        private var twice = 0.0

        fun next(hertz: Double): Double {
            state = state * NOISE_A + NOISE_C
            val white = ((state ushr NOISE_SHIFT) and NOISE_MASK).toDouble() / NOISE_MASK * 2 - 1
            val k = 1 - kotlin.math.exp(-2 * PI * minOf(hertz, NOISE_TOP) / RATE)
            once += (white - once) * k
            twice += (once - twice) * k
            return (twice * NOISE_GAIN).coerceIn(-1.0, 1.0)
        }
    }

    private const val NOISE_MIX = 6_364_136_223_846_793_005L
    private const val NOISE_A = 2_862_933_555_777_941_757L
    private const val NOISE_C = 3_037_000_493L
    private const val NOISE_SHIFT = 33
    private const val NOISE_MASK = 0xFFFFFFL
    private const val NOISE_TOP = 1_500.0
    private const val NOISE_GAIN = 2.5
    private const val AMBIENT = 0.45
    private const val RIBBIT = 0.09
    private const val RIBBIT_GAP = 0.05
    private const val RIBBIT_LONG = 0.12
    private const val FALL = 0.85
    private const val SECOND = 0.8
    private const val ROAR_BUZZ = 0.6
    private const val ROAR_NOISE = 0.5
    private const val RUMBLE = 4.0
    private const val FADE_SECONDS = 0.006
    private const val BUSY = 3
    private const val WOBBLE_HERTZ = 12.0
    private const val BUZZ_SCALE = 1.2
    private const val BUZZ_TOP = 2_000.0
    private const val BUZZ_LAST = 7
}
