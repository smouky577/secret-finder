package com.drbaysinger.onionfinder.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.drbaysinger.onionfinder.scan.AndroidPictures
import com.drbaysinger.onionfinder.scan.EyePicture
import com.drbaysinger.onionfinder.views.EyeView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** [picture] is null while it is being made. */
class EyeState(val view: EyeView, val picture: EyePicture?, val failed: Boolean = false)

/** The views of one image, the same in "File" and in "Link". */
class EyeViewer(private val scope: CoroutineScope) {
    /** Null when the views are closed. */
    var eye by mutableStateOf<EyeState?>(null)
        private set
    private var data: ByteArray? = null
    private var job: Job? = null

    fun open(image: ByteArray) {
        data = image
        show(EyeView.Original)
    }

    fun show(view: EyeView) {
        val image = data ?: return
        // The old picture stays until the new one is ready.
        eye = EyeState(view, eye?.picture)
        val before = job
        job = scope.launch {
            before?.cancelAndJoin() // two large pictures at once may not fit in memory
            val made = withContext(Dispatchers.Default) { AndroidPictures.eyeView(image, view) { ensureActive() } }
            eye = EyeState(view, made, failed = made == null)
        }
    }

    fun close() {
        job?.cancel()
        data = null
        eye = null
    }
}
