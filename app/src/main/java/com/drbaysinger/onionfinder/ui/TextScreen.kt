package com.drbaysinger.onionfinder.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drbaysinger.onionfinder.scan.PastedText

@Composable
fun CutNote(bulgarian: Boolean) = Text(
    if (bulgarian) "Текстът е дълъг. Взети са първите ${PastedText.MAX_LENGTH} знака." else "The text is long. The first ${PastedText.MAX_LENGTH} characters were taken.",
    color = StatusColors.warning, fontSize = 14.sp,
)

// РЕШЕНИЕ (2027-01-02): „Текст“ е отделен раздел, а не част от „Линк“. Причина: „Линк“ излиза в интернет, а „Текст“ не трябва.
/** [onBack] gets the section where the text was found, when it did not come from here. */
@Composable
fun TextScreen(bulgarian: Boolean, model: TextViewModel, onSearch: (String) -> Unit, onBack: (Section) -> Unit) {
    val focus = LocalFocusManager.current
    val save = rememberFoundSaver(bulgarian)
    val folds = rememberFolds()
    // Outside the list, so that Back returns to the same place.
    val list = rememberLazyListState()
    if (model.trying) {
        TryScreen(model, bulgarian) { model.stopTrying()?.let(onBack) }
        return
    }
    val landscape = isLandscape()
    val report = model.report

    // In landscape and with long texts the results are below the edge, and it looks as if nothing happened.
    LaunchedEffect(report) {
        if (report == null || !model.fresh) return@LaunchedEffect
        model.fresh = false
        repeat(2) { withFrameNanos {} }
        val layout = list.layoutInfo
        val inSight = layout.visibleItemsInfo.any { it.index == 1 && it.offset < layout.viewportEndOffset * 0.8f }
        if (landscape || !inSight) list.animateScrollToItem(1)
    }

    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenTitle(
                    if (bulgarian) "Какво пише тук?" else "What does it say?",
                    if (bulgarian) "Разкодира странен текст. Нищо не се пуска и не се праща." else "Decodes a strange text. Nothing is run or sent.",
                )
                OutlinedTextField(
                    value = model.input,
                    onValueChange = model::type,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (bulgarian) "Текст или код" else "Text or code") },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp),
                    minLines = if (landscape) 1 else 3,
                    maxLines = if (landscape) 2 else 5,
                    // Other keyboards correct words and put a space after a dot, which breaks a code.
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                )
                if (model.cut) CutNote(bulgarian)
                // Spaces and tabs at the ends may be the hidden part.
                PasteAndClear(model.input, bulgarian, trim = false, onChange = model::type)
                MainButton(if (model.working) (if (bulgarian) "Търся…" else "Searching…") else if (bulgarian) "Разкодирай" else "Decode", !model.working) {
                    focus.clearFocus()
                    folds.close()
                    model.decode()
                }
                if (model.missing) Text(if (bulgarian) "Първо постави или напиши текст." else "First paste or write a text.", color = StatusColors.warning, fontSize = 14.sp)
                SideButton(if (bulgarian) "Опитай сам, стъпка по стъпка" else "Try it yourself, step by step", Modifier.fillMaxWidth()) {
                    focus.clearFocus()
                    model.startTrying()
                }
            }
        }
        if (report == null) return@LazyColumn
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Summary(report.findings, bulgarian)
                if (report.limited) Text(tooMuch(bulgarian), color = StatusColors.warning, fontSize = 14.sp)
            }
        }
        findings(report.findings, bulgarian, folds, { save(it, "text") }, onSearch, onTry = null, where = false)
    }
}
