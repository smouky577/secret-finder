package com.drbaysinger.onionfinder.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

/** [onSearch] opens a found link in the "Link" section. */
@Composable
fun ImageScreen(bulgarian: Boolean, onSearch: (String) -> Unit, onTry: (String) -> Unit, model: ImageViewModel = viewModel()) {
    val context = LocalContext.current
    fun toast(bg: String, en: String) = Toast.makeText(context, if (bulgarian) bg else en, Toast.LENGTH_SHORT).show()

    // OpenDocument gives the original bytes. The photo picker may remove data from the photo.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) model.open(uri) }
    val save = rememberFoundSaver(bulgarian)
    val state = model.state
    val folds = rememberFolds()
    // Outside the list, so that closing the views returns to the same image.
    val list = rememberLazyListState()
    model.eyes.eye?.let { eye ->
        EyeScreen(eye, bulgarian, model.eyes::show, model.eyes::close)
        return
    }

    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenTitle(
                    if (bulgarian) "Търси скрито във файл" else "Search a file for hidden things",
                    if (bulgarian) "Картинка, запазена HTML страница или текст. Файлът не се качва никъде." else "An image, a saved HTML page or a text. The file is not uploaded anywhere.",
                )
                if (state is ImageState.Running) {
                    Text(if (bulgarian) "Търся… ${state.percent} %" else "Searching… ${state.percent} %", color = HeaderColors.text, fontSize = 15.sp)
                    LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth(), trackColor = HeaderColors.surface)
                    SideButton(if (bulgarian) "Спри" else "Stop", Modifier.fillMaxWidth(), onClick = model::stop)
                } else {
                    val another = state is ImageState.Done || state is ImageState.PageDone
                    MainButton(if (another) (if (bulgarian) "Избери друг файл" else "Choose another file") else if (bulgarian) "Избери файл" else "Choose a file") {
                        folds.close()
                        // Any file: an image may have a wrong name on purpose.
                        try { picker.launch(arrayOf("image/*", "application/octet-stream", "text/*", "application/xhtml+xml", "application/xml", "application/javascript")) }
                        catch (_: ActivityNotFoundException) { toast("Няма приложение за избор на файл", "There is no app for choosing a file") }
                    }
                }
            }
        }
        when (state) {
            ImageState.Idle -> item {
                Hint(
                    if (bulgarian) "Търси адреси, линкове, текст и файлове: в самия файл, в пикселите и в QR и баркодове."
                    else "Searches for addresses, links, texts and files: in the file itself, in the pixels, and in QR codes and barcodes.",
                )
            }
            is ImageState.Running -> Unit
            is ImageState.Failed -> item { Text(describe(state.error, bulgarian), color = StatusColors.wrong, fontSize = 16.sp) }
            is ImageState.PageDone -> {
                val report = state.report
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Hint(listOf(state.name, kindOf(report, bulgarian), formatSize(state.size, bulgarian)).filter { it.isNotEmpty() }.joinToString(" · "))
                        if (report.limited) Text(tooMuch(bulgarian), color = StatusColors.warning, fontSize = 14.sp)
                        Summary(report.findings, bulgarian)
                    }
                }
                findings(report.findings, bulgarian, folds, { save(it, state.name) }, onSearch, onTry)
                if (report.embedded.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImagesTitle(report.embedded.size, bulgarian)
                            DrawnTextNote(bulgarian)
                        }
                    }
                    embeddedImages(report.embedded, report.findings, bulgarian, true, model.eyes)
                }
                ordinaryLinks(report.links, bulgarian, folds, onSearch)
            }
            is ImageState.Done -> {
                val report = state.report
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Hint(listOf(state.name, report.type?.title.orEmpty(), formatSize(state.data.size, bulgarian)).filter { it.isNotEmpty() }.joinToString(" · "))
                        warnings(report, bulgarian).forEach { Text(it, color = StatusColors.warning, fontSize = 14.sp) }
                        Summary(report.findings, bulgarian)
                        notChecked(report, bulgarian)?.let { Hint(it) }
                        if (report.codesChecked) {
                            EyeButton(bulgarian) { model.eyes.open(state.data) }
                        }
                    }
                }
                findings(report.findings, bulgarian, folds, { save(it, state.name) }, onSearch, onTry)
            }
        }
    }
}
