package com.drbaysinger.onionfinder.views

/** One way of looking at the pixels. All results but [Original] are opaque. */
sealed interface EyeView {
    /** As the image is, to compare the others with. */
    data object Original : EyeView

    /** Everything nearly black becomes visible: 0..15 is stretched to 0..240. The other places are gray, so that they do not distract. */
    data object Dark : EyeView

    /** [shift] is where the channel stands in ARGB: 16 red, 8 green, 0 blue, 24 transparency. [bit] is 0..7, or null for the whole channel. */
    data class Channel(val shift: Int, val bit: Int?) : EyeView
}

/** Changes [pixels] in place. */
fun EyeView.apply(pixels: IntArray) {
    when (this) {
        EyeView.Original -> Unit
        EyeView.Dark -> for (i in pixels.indices) {
            val colour = pixels[i] and 0xFFFFFF
            // Nearly black only when all three channels are under 16. Then times 16 stays inside each channel.
            pixels[i] = OPAQUE or if (colour and 0xF0F0F0 == 0) colour shl 4 else NOT_DARK
        }
        is EyeView.Channel -> for (i in pixels.indices) {
            val value = pixels[i] ushr shift and 0xFF
            val shown = if (bit == null) value else if (value shr bit and 1 != 0) 255 else 0
            pixels[i] = OPAQUE or (shown * 0x010101)
        }
    }
}

private const val OPAQUE = 0xFF shl 24
private const val NOT_DARK = 0x606060
