package com.drbaysinger.onionfinder.views

/**
 * How a photo is turned by its EXIF data: first the mirror, then [degrees] clockwise.
 * Only moves the pixels. Drawing a turned bitmap would change the colours under the transparency.
 */
class Turn(private val degrees: Int, private val flipped: Boolean) {
    private val sideways = degrees == 90 || degrees == 270

    /** A part of the turned image. */
    class Part(val left: Int, val top: Int, val width: Int, val height: Int, val pixels: IntArray)

    fun size(width: Int, height: Int) = if (sideways) height to width else width to height

    /** Where the [rows] rows from [y] go. [strip] holds them, and [width] and [height] are of the whole image before the turn. */
    fun strip(strip: IntArray, width: Int, height: Int, y: Int, rows: Int): Part {
        if (degrees == 0 && !flipped) return Part(0, y, width, rows, strip)
        val out = IntArray(width * rows)
        val wide = if (sideways) rows else width
        for (row in 0 until rows) for (column in 0 until width) {
            val x = if (flipped) width - 1 - column else column
            val to = when (degrees) {
                90 -> x * wide + rows - 1 - row
                180 -> (rows - 1 - row) * wide + width - 1 - x
                270 -> (width - 1 - x) * wide + row
                else -> row * wide + x
            }
            out[to] = strip[row * width + column]
        }
        return when (degrees) {
            90 -> Part(height - y - rows, 0, rows, width, out)
            180 -> Part(0, height - y - rows, width, rows, out)
            270 -> Part(y, 0, rows, width, out)
            else -> Part(0, y, width, rows, out)
        }
    }
}
