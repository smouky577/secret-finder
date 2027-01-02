package com.drbaysinger.onionfinder.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drbaysinger.onionfinder.views.EyeView

private const val MAX_ZOOM = 40f

@Composable
fun EyeButton(bulgarian: Boolean, enabled: Boolean = true, onClick: () -> Unit) =
    SideButton(if (bulgarian) "Изгледи за окото" else "Views for the eye", enabled = enabled, onClick = onClick)

// РЕШЕНИЕ (2027-01-02): бутоните са под картинката, а не над нея. Причина: горе е неудобно.
// РЕШЕНИЕ (2027-01-02): няма бутон „Към резултатите“. Причина: триъгълникът на телефона прави същото.
/** In landscape the height is little, so the buttons are on the right, down to the edge, and the picture stays large. */
@Composable
fun EyeScreen(eye: EyeState, bulgarian: Boolean, onView: (EyeView) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val title = if (bulgarian) "Изгледи за окото" else "Views for the eye"
    val times = eye.picture?.reduced ?: 1
    val smaller = if (times <= 1) null else if (bulgarian) "Картинката е показана $times пъти по-малка." else "The image is shown $times times smaller."
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) Row {
            Picture(eye, bulgarian, Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.width(262.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.SpaceBetween) {
                ScreenTitle(title, null)
                Choices(eye, bulgarian, false, onView)
            }
        } else Column {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
                ScreenTitle(title, smaller ?: if (bulgarian) "Потърси сам бледи букви и знаци." else "Look for faint letters and signs yourself.")
            }
            Picture(eye, bulgarian, Modifier.weight(1f).fillMaxWidth())
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { Choices(eye, bulgarian, true, onView) }
        }
    }
}

/**
 * All of them are in sight. Nothing appears or goes when the view changes, so that the picture stays in its place.
 * In landscape there are about 275 dp for everything, so the rows are lower and the explanation is at most two lines.
 */
@Composable
private fun Choices(eye: EyeState, bulgarian: Boolean, portrait: Boolean, onView: (EyeView) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(if (portrait) 6.dp else 4.dp)) {
    val current = eye.view as? EyeView.Channel
    fun channel(shift: Int) = EyeView.Channel(shift, current?.bit)
    if (portrait) Hint(explain(eye.view, bulgarian), minLines = 2)
    else Text(explainShort(eye.view, eye.picture?.reduced ?: 1, bulgarian), color = HeaderColors.muted, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.sp)

    val general = listOfNotNull(
        (if (bulgarian) "Оригинал" else "Original") to EyeView.Original,
        (if (bulgarian) "Тъмни места" else "Dark places") to EyeView.Dark,
        if (eye.picture?.transparency == true) (if (bulgarian) "Прозрачност" else "Transparency") to channel(24) else null,
    )
    val colours = listOf((if (bulgarian) "Червено" else "Red") to channel(16), (if (bulgarian) "Зелено" else "Green") to channel(8), (if (bulgarian) "Синьо" else "Blue") to channel(0))
    // Three long words do not fit in a row in landscape.
    for (row in if (portrait || general.size < 3) listOf(general, colours) else (general + colours).chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        for ((text, view) in row) Choice(text, eye.view == view, Modifier.weight(1f), if (portrait) 40.dp else 32.dp) { onView(view) }
    }

    Text(if (bulgarian) "Битове" else "Bits", color = HeaderColors.muted, fontSize = 12.sp, lineHeight = 14.sp)
    @Composable
    fun RowScope.Bit(bit: Int?, width: Float) = Choice(
        if (bit != null) "$bit" else if (bulgarian) "Всички" else "All",
        current != null && current.bit == bit, Modifier.weight(width), if (portrait) 40.dp else 28.dp,
        enabled = current != null,
        spoken = if (bit != null) (if (bulgarian) "Бит $bit" else "Bit $bit") else if (bulgarian) "Всички битове" else "All bits",
    ) { if (current != null) onView(current.copy(bit = bit)) }
    if (portrait) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Bit(null, 2.3f)
        for (bit in 0..7) Bit(bit, 1f)
    } else {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            Bit(null, 2f)
            for (bit in 0..2) Bit(bit, 1f)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for (bit in 3..7) Bit(bit, 1f) }
    }
}

/** For landscape. Only the original tells that the image is shown smaller, because there is no place for it under the title. */
private fun explainShort(view: EyeView, reduced: Int, bulgarian: Boolean): String = when {
    view == EyeView.Original && reduced > 1 -> if (bulgarian) "Показана е $reduced пъти по-малка. Увеличи с два пръста." else "Shown $reduced times smaller. Zoom with two fingers."
    view == EyeView.Original -> if (bulgarian) "Увеличи с два пръста, върни с две докосвания." else "Zoom with two fingers, double tap to return."
    view is EyeView.Channel && view.bit == 0 -> if (bulgarian) "Най-младшият бит. В обикновена снимка е като шум." else "The lowest bit. Like noise in an ordinary photo."
    else -> explain(view, bulgarian)
}

private fun explain(view: EyeView, bulgarian: Boolean): String = when (view) {
    EyeView.Original -> if (bulgarian) "Картинката, както е. Увеличи с два пръста, върни с две докосвания." else "The image as it is. Zoom with two fingers, double tap to return."
    EyeView.Dark -> if (bulgarian) "Почти черното е силно осветено. Останалото е сиво." else "Nearly black places are much brighter. The rest is gray."
    is EyeView.Channel -> {
        val bit = view.bit
        // Empty for the transparency. The Bulgarian words get their endings below.
        val (bg, en) = when (view.shift) {
            16 -> "червен" to "red"
            8 -> "зелен" to "green"
            0 -> "син" to "blue"
            else -> "" to ""
        }
        when {
            bit == 0 -> if (bulgarian) "Най-младшият бит. При обикновена снимка прилича на шум." else "The lowest bit. In an ordinary photo it looks like noise."
            bit != null -> if (bulgarian) "Само бит $bit от ${if (bg.isEmpty()) "прозрачността" else "${bg}ия цвят"}. Бяло е 1, черно е 0." else "Only bit $bit of ${en.ifEmpty { "the transparency" }}. White is 1, black is 0."
            bg.isEmpty() -> if (bulgarian) "Бялото е плътно, черното е прозрачно." else "White is solid, black is transparent."
            else -> if (bulgarian) "Само ${bg}ият цвят. По-светло значи повече от него." else "Only $en. Lighter means more of it."
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, modifier: Modifier, height: Dp, enabled: Boolean = true, spoken: String = text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val line = if (selected) HeaderColors.accent else if (enabled) HeaderColors.accent.copy(alpha = 0.5f) else HeaderColors.surface
    Box(
        modifier.heightIn(min = height).clip(shape).background(if (selected) HeaderColors.accent else HeaderColors.background).border(1.dp, line, shape)
            .selectable(selected, enabled, Role.RadioButton, onClick = onClick).semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, Modifier.padding(horizontal = 4.dp).clearAndSetSemantics {},
            color = if (selected) HeaderColors.background else if (enabled) HeaderColors.accent else HeaderColors.muted.copy(alpha = 0.5f),
            letterSpacing = 0.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false,
            // With a large display size of the phone the long words do not fit.
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
        )
    }
}

/** Two fingers zoom and move, a double tap returns to the whole picture. The zoom stays when the view changes. */
@Composable
private fun Picture(eye: EyeState, bulgarian: Boolean, modifier: Modifier) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var move by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier.clipToBounds().background(HeaderColors.surface)
            .pointerInput(Unit) {
                detectTransformGestures { center, pan, change, _ ->
                    val next = (zoom * change).coerceIn(1f, MAX_ZOOM)
                    val fromMiddle = center - Offset(size.width / 2f, size.height / 2f)
                    val moved = (move - fromMiddle) * (next / zoom) + fromMiddle + pan
                    val limitX = size.width * (next - 1) / 2
                    val limitY = size.height * (next - 1) / 2
                    move = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
                    zoom = next
                }
            }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = 1f; move = Offset.Zero }) },
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = eye.picture?.bitmap
        if (eye.failed) Text(if (bulgarian) "Изгледът не може да се направи." else "The view cannot be made.", color = StatusColors.wrong)
        else if (bitmap == null) CircularProgressIndicator()
        else Image(
            remember(bitmap) { bitmap.asImageBitmap() },
            contentDescription = if (bulgarian) "Изглед на картинката" else "View of the image",
            // Zoomed pixels stay sharp squares.
            filterQuality = if (zoom > 2f) FilterQuality.None else FilterQuality.Low,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = move.x; translationY = move.y },
        )
    }
}
