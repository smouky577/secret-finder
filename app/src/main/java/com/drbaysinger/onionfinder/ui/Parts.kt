package com.drbaysinger.onionfinder.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** At the top of every section: what it does, in a few words and one sentence. */
@Composable
fun ScreenTitle(title: String, explain: String) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, Modifier.semantics { heading() }, color = HeaderColors.text, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
    Hint(explain)
}

@Composable
fun Hint(text: String) = Text(text, color = HeaderColors.muted, fontSize = 14.sp, lineHeight = 20.sp)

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

/** In line with the title under it. */
@Composable
fun BackButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    TextButton(onClick, enabled = enabled, contentPadding = PaddingValues(vertical = 8.dp)) { Text(text) }

fun backText(bulgarian: Boolean) = if (bulgarian) "← Назад" else "← Back"

/** Under every field, always in the same place. */
@Composable
fun PasteAndClear(value: String, bulgarian: Boolean, enabled: Boolean = true, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        SideButton(if (bulgarian) "Постави" else "Paste", Modifier.weight(1f), enabled) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { onChange(it.toString().trim()) }
        }
        SideButton(if (bulgarian) "Изчисти" else "Clear", Modifier.weight(1f), enabled && value.isNotEmpty()) { onChange("") }
    }
}
