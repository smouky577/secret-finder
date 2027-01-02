package com.drbaysinger.onionfinder.scan

/**
 * A message locked with a password looks like noise, but its length may be written openly.
 * The lowest bits of the first pixels (R, G, B, by rows) hold 16 random bytes and then the length in 4 bytes, the highest first.
 * About 1 of 150 places in ordinary photos looks like this by chance,
 * so this is never more than "possible".
 */
object LockedMessage {
    private const val RANDOM_BITS = 128
    private const val HEADER_BITS = RANDOM_BITS + 32

    /** The locked part starts with 12 random bytes and ends with 16 for the check. */
    private const val OWN_BYTES = 28

    /** How many bytes are probably hidden in the [png], or null. Only for PNG with 8 bits per colour, without interlacing. */
    fun size(png: ByteArray, planes: BitPlanes): Int? {
        val eightBits = png[24].toInt() == 8
        val interlaced = png[28].toInt() != 0
        val rgb = listOf('R', 'G', 'B').map { planes.channels.indexOf(it) }
        val bits = planes.width.toLong() * planes.height * 3
        if (!eightBits || interlaced || -1 in rgb || bits < HEADER_BITS) return null

        fun bit(i: Int) = planes.planes[rgb[i % 3]][i / 3 shr 3].toInt() shr (7 - (i / 3 and 7)) and 1
        if (!looksRandom(IntArray(RANDOM_BITS) { bit(it) })) return null
        val length = (RANDOM_BITS until HEADER_BITS).fold(0L) { sum, i -> sum * 2 + bit(i) }
        return if (length > OWN_BYTES && length <= (bits - HEADER_BITS) / 8) (length - OWN_BYTES).toInt() else null
    }

    /** Even colours and patterns are not. The limits are wide: about 1 of 5000 really random ones is left out. */
    private fun looksRandom(bits: IntArray): Boolean {
        val changes = (1 until bits.size).count { bits[it] != bits[it - 1] }
        return bits.sum() in 40..88 && changes in 40..87 && (0 until 3).all { channel -> (channel until bits.size step 3).sumOf { bits[it] } in 8..35 }
    }
}
