package com.drbaysinger.onionfinder.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drbaysinger.onionfinder.scan.Decoded
import com.drbaysinger.onionfinder.scan.PastedReport
import com.drbaysinger.onionfinder.scan.PastedText
import com.drbaysinger.onionfinder.scan.Way
import com.drbaysinger.onionfinder.scan.Ways
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A step taken by hand and what came out of it. */
class Taken(val way: Way, val shift: Int, val text: String)

class Refused(val way: Way, val why: Decoded)

/** The text stays only in memory. Nothing is run and nothing is sent. */
class TextViewModel : ViewModel() {
    var input by mutableStateOf("")
        private set

    /** The pasted text was longer, and only its beginning was taken. */
    var cut by mutableStateOf(false)
        private set
    var working by mutableStateOf(false)
        private set
    var report by mutableStateOf<PastedReport?>(null)
        private set

    /** A button was tapped with nothing in the field. */
    var missing by mutableStateOf(false)
        private set

    /** The report is new, so the screen has to move to it. */
    var fresh = false

    /** Decoding by hand is open. */
    var trying by mutableStateOf(false)
        private set
    var steps by mutableStateOf<List<Taken>>(emptyList())
        private set
    var refused by mutableStateOf<Refused?>(null)
        private set

    /** Where the text was found, so that Back returns there. */
    private var from: Section? = null
    private var job: Job? = null

    fun type(text: String) {
        job?.cancel()
        working = false
        input = text.take(PastedText.MAX_LENGTH)
        cut = text.length > PastedText.MAX_LENGTH
        report = null
        missing = false
        steps = emptyList()
        refused = null
    }

    fun decode() {
        if (isMissing()) return
        job?.cancel()
        report = null
        working = true
        val text = input
        job = viewModelScope.launch {
            val found = withContext(Dispatchers.Default) { PastedText.search(text) { coroutineContext.ensureActive() } }
            fresh = true
            report = found
            working = false
        }
    }

    fun startTrying() {
        if (isMissing()) return
        from = null
        trying = true
    }

    /** For a text found in a file or a link. */
    fun tryFound(text: String, section: Section) {
        type(text)
        from = section
        trying = true
    }

    /** Returns the section to go back to, or null to stay here. */
    fun stopTrying(): Section? {
        trying = false
        refused = null
        return from.also { from = null }
    }

    /** Another section was chosen by hand, so Back does not lead to the old one any more. */
    fun forgetFrom() { from = null }

    fun take(way: Way) {
        val before = steps.lastOrNull()?.text ?: input
        val shift = if (way == Way.CAESAR) Ways.suggestShift(before) else 0
        when (val decoded = Ways.decode(way, before, shift)) {
            is Decoded.Text -> {
                steps = steps + Taken(way, shift, decoded.text)
                refused = null
            }
            else -> refused = Refused(way, decoded)
        }
    }

    /** Only the last step can be changed, because the next ones stand on it. */
    fun shiftLast(by: Int) {
        val last = steps.lastOrNull()?.takeIf { it.way == Way.CAESAR } ?: return
        val before = steps.getOrNull(steps.size - 2)?.text ?: input
        val shift = (last.shift - 1 + by + 25) % 25 + 1
        val decoded = Ways.decode(Way.CAESAR, before, shift) as? Decoded.Text ?: return
        steps = steps.dropLast(1) + Taken(Way.CAESAR, shift, decoded.text)
    }

    fun removeLast() {
        steps = steps.dropLast(1)
        refused = null
    }

    private fun isMissing() = input.isBlank().also { missing = it }
}
