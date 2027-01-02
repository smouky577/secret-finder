package com.drbaysinger.onionfinder.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// РЕШЕНИЕ (2027-01-02): никъде няма бутон „← Назад“. Причина: триъгълникът на телефона прави същото. Всеки отворен екран има BackHandler.
/** At the top of every section: what it does, in a few words and one sentence. */
@Composable
fun ScreenTitle(title: String, explain: String?) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, Modifier.semantics { heading() }, color = HeaderColors.text, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
    if (explain != null) Hint(explain)
}

@Composable
fun Hint(text: String, minLines: Int = 1) = Text(text, color = HeaderColors.muted, fontSize = 14.sp, lineHeight = 20.sp, minLines = minLines)

/** The one thing to do on the screen. */
@Composable
fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }

/** Everything else that can be done. Its text is not gray, because then it looks switched off. */
@Composable
fun SideButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = OutlinedButton(
    onClick, modifier.heightIn(min = 40.dp), enabled,
    colors = ButtonDefaults.outlinedButtonColors(contentColor = HeaderColors.accent),
    border = BorderStroke(1.dp, if (enabled) HeaderColors.accent.copy(alpha = 0.5f) else HeaderColors.surface),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
) { Text(text, fontSize = 14.sp, textAlign = TextAlign.Center) }

/** For many buttons in rows, all in sight. [action] is what a tap does. */
@Composable
fun SmallButton(text: String, modifier: Modifier, height: Dp, selected: Boolean = false, enabled: Boolean = true, spoken: String = text, largest: TextUnit = 13.sp, action: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val line = if (selected) HeaderColors.accent else if (enabled) HeaderColors.accent.copy(alpha = 0.5f) else HeaderColors.surface
    Box(
        modifier.heightIn(min = height).clip(shape).background(if (selected) HeaderColors.accent else HeaderColors.background).border(1.dp, line, shape)
            .then(action).semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, Modifier.padding(horizontal = 4.dp).clearAndSetSemantics {},
            color = if (selected) HeaderColors.background else if (enabled) HeaderColors.accent else HeaderColors.muted.copy(alpha = 0.5f),
            letterSpacing = 0.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false,
            // With a large display size of the phone the long words do not fit.
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = largest, stepSize = 0.5.sp),
        )
    }
}

/** Under every field, always in the same place. Without [trim] the spaces around the pasted text stay. */
@Composable
fun PasteAndClear(value: String, bulgarian: Boolean, enabled: Boolean = true, trim: Boolean = true, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        SideButton(if (bulgarian) "Постави" else "Paste", Modifier.weight(1f), enabled) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.let { onChange(if (trim) it.trim() else it) }
        }
        SideButton(if (bulgarian) "Изчисти" else "Clear", Modifier.weight(1f), enabled && value.isNotEmpty()) { onChange("") }
    }
}
