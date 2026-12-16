package org.odclcslkrpb5k.frogs.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Why a saved best score could not be read. */
enum class BestError {
    WRONG_SIZE,
    NOT_BEST,
    UNKNOWN_VERSION,
    OUT_OF_RANGE,
}

/** What the game keeps between games: the best score, and how far each hint has been learned. */
data class Saved(val best: Int = 0, val learned: List<Int> = List(BestCodec.HINTS) { 0 })

/**
 * The saved form of [Saved]. Little-endian:
 *
 *     magic "FROG" | version u16 | best u32 | learned u8 x HINTS
 *
 * Anything else read back is an error value, never an exception (BD-1): the game then starts afresh
 * rather than crash.
 */
object BestCodec {
    const val VERSION: Int = 1
    const val MAX: Int = 999_999

    /** Hints kept: tap to leap, drag to aim, tap to lick. */
    const val HINTS: Int = 3
    private const val MAGIC = 0x474F5246 // "FROG" read little-endian
    private const val SIZE = 4 + 2 + 4 + HINTS
    private const val U16 = 0xFFFF
    private const val U8 = 0xFF

    fun encode(saved: Saved): ByteArray {
        require(saved.best in 0..MAX) { "best" }
        return ByteBuffer.allocate(SIZE)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(MAGIC)
            .putShort(VERSION.toShort())
            .putInt(saved.best)
            .apply {
                for (i in 0 until HINTS) put(
                    saved.learned.getOrElse(i) { 0 }.coerceIn(0, U8).toByte()
                )
            }
            .array()
    }

    fun decode(bytes: ByteArray): Outcome<Saved, BestError> {
        if (bytes.size < SIZE - HINTS) return Outcome.Err(BestError.WRONG_SIZE)
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (b.int != MAGIC) return Outcome.Err(BestError.NOT_BEST)
        if ((b.short.toInt() and U16) != VERSION) return Outcome.Err(BestError.UNKNOWN_VERSION)
        if (bytes.size != SIZE) return Outcome.Err(BestError.WRONG_SIZE)
        val best = b.int
        if (best !in 0..MAX) return Outcome.Err(BestError.OUT_OF_RANGE)
        return Outcome.Ok(Saved(best, List(HINTS) { b.get().toInt() and U8 }))
    }
}
