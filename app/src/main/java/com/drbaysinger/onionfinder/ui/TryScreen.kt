package com.drbaysinger.onionfinder.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drbaysinger.onionfinder.scan.Decoded
import com.drbaysinger.onionfinder.scan.Way

// РЕШЕНИЕ (2027-01-02): стъпките са горе, а всички начини са долу и се виждат наведнъж. Причина: одобрено по макет, както при „Изгледи за окото“.
/** Decoding by hand, step by step. In landscape the buttons are on the right. */
@Composable
fun TryScreen(model: TextViewModel, bulgarian: Boolean, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val title = if (bulgarian) "Опитай сам" else "Try it yourself"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) Row {
            Steps(model, bulgarian, null, Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.width(262.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.SpaceBetween) {
                ScreenTitle(title, null)
                WayButtons(model, bulgarian, false)
            }
        } else Column {
            Steps(model, bulgarian, title, Modifier.weight(1f).fillMaxWidth())
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { WayButtons(model, bulgarian, true) }
        }
    }
}

@Composable
private fun Steps(model: TextViewModel, bulgarian: Boolean, title: String?, modifier: Modifier) {
    val list = rememberLazyListState()
    val steps = model.steps
    val first = if (title == null) 1 else 2
    LaunchedEffect(steps.size) { if (steps.isNotEmpty()) list.animateScrollToItem(first + steps.size - 1) }
    LazyColumn(modifier, list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title != null) item {
            ScreenTitle(title, if (bulgarian) "Всяка стъпка работи върху резултата от предишната." else "Every step works on the result of the one before.")
        }
        item {
            Card {
                StepName(if (bulgarian) "Твоят текст" else "Your text")
                // Before the first step this is the thing to look at.
                if (steps.isEmpty()) Result(model.input) else Passed(model.input)
                if (model.cut) Column(Modifier.padding(bottom = 8.dp)) { CutNote(bulgarian) }
            }
        }
        itemsIndexed(steps) { index, step ->
            val last = index == steps.lastIndex
            val name = "${index + 1}. ${name(step.way, bulgarian)}"
            Card {
                if (step.way == Way.CAESAR && last) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StepName(name)
                    Shift("−", if (bulgarian) "По-малко" else "Less") { model.shiftLast(-1) }
                    Text("${step.shift}", color = HeaderColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Shift("+", if (bulgarian) "Повече" else "More") { model.shiftLast(1) }
                } else StepName(if (step.way == Way.CAESAR) "$name ${step.shift}" else name)
                if (!last) Passed(step.text)
                else {
                    Result(step.text)
                    // With a large text size of the phone the second button goes on a new line.
                    FlowRow(Modifier.fillMaxWidth(), Arrangement.End) {
                        TextButton(model::removeLast) { Text(if (bulgarian) "Махни стъпката" else "Remove the step") }
                        CopyButton(step.text, bulgarian)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepName(text: String) = Text(text, color = HeaderColors.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)

@Composable
private fun Result(text: String) =
    Text(onScreen(text), Modifier.padding(bottom = 8.dp), color = HeaderColors.text, fontSize = 15.sp, fontFamily = FontFamily.Monospace)

@Composable
private fun Passed(text: String) =
    Text(onScreen(text), Modifier.padding(bottom = 8.dp), color = HeaderColors.muted, fontSize = 14.sp, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)

@Composable
private fun Shift(sign: String, spoken: String, onClick: () -> Unit) =
    SmallButton(sign, Modifier.width(44.dp), 40.dp, spoken = spoken, largest = 22.sp, action = Modifier.clickable(role = Role.Button, onClick = onClick))

/** All of them are in sight. In landscape the rows are lower. */
@Composable
private fun WayButtons(model: TextViewModel, bulgarian: Boolean, portrait: Boolean) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(if (portrait) 6.dp else 4.dp)) {
    val refused = model.refused
    Text(
        if (refused != null) describe(refused, bulgarian) else if (bulgarian) "Избери от какво да се разкодира:" else "Choose what to decode from:",
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (refused != null) StatusColors.warning else HeaderColors.muted, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.sp,
        // The buttons must not jump under the finger when the message is longer.
        minLines = 2, maxLines = 2,
    )
    for (row in Way.entries.chunked(if (portrait) 4 else 3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        for (way in row) SmallButton(name(way, bulgarian), Modifier.weight(1f).heightIn(max = 48.dp), if (portrait) 40.dp else 34.dp, action = Modifier.clickable(role = Role.Button) { model.take(way) })
    }
}

fun name(way: Way, bulgarian: Boolean): String = when (way) {
    Way.BASE64 -> "Base64"
    Way.BASE32 -> "Base32"
    Way.HEX -> "Hex"
    Way.BINARY -> if (bulgarian) "Двоично" else "Binary"
    Way.DECIMAL -> if (bulgarian) "Десетично" else "Decimal"
    Way.URL -> "URL"
    Way.HTML -> "HTML"
    Way.MORSE -> if (bulgarian) "Морз" else "Morse"
    Way.CAESAR -> if (bulgarian) "Цезар" else "Caesar"
    Way.ROT47 -> "ROT47"
    Way.ATBASH -> if (bulgarian) "Атбаш" else "Atbash"
    Way.REVERSE -> if (bulgarian) "Наобратно" else "Reversed"
}

fun describe(refused: Refused, bulgarian: Boolean): String {
    if (refused.why == Decoded.NotText) return if (bulgarian) "${name(refused.way, true)}: разкодира се, но не излиза текст." else "${name(refused.way, false)}: it can be decoded, but the result is not a text."
    return when (refused.way) {
        Way.CAESAR, Way.ROT47, Way.ATBASH -> if (bulgarian) "${name(refused.way, true)}: тук няма латински букви." else "${name(refused.way, false)}: there are no Latin letters here."
        Way.BINARY -> if (bulgarian) "Този текст не прилича на двоичен код." else "This text does not look like binary code."
        Way.DECIMAL -> if (bulgarian) "Този текст не прилича на десетични кодове." else "This text does not look like decimal codes."
        Way.URL -> if (bulgarian) "В този текст няма URL кодове като %41." else "There are no URL codes like %41 in this text."
        Way.HTML -> if (bulgarian) "В този текст няма HTML кодове като &#65;." else "There are no HTML codes like &#65; in this text."
        else -> if (bulgarian) "Този текст не прилича на ${name(refused.way, true)}." else "This text does not look like ${name(refused.way, false)}."
    }
}
