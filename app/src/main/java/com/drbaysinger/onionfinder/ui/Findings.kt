package com.drbaysinger.onionfinder.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drbaysinger.onionfinder.R
import com.drbaysinger.onionfinder.net.Fetcher
import com.drbaysinger.onionfinder.onion.OnionCheck
import com.drbaysinger.onionfinder.scan.Certainty
import com.drbaysinger.onionfinder.scan.FileType
import com.drbaysinger.onionfinder.scan.Finding
import com.drbaysinger.onionfinder.scan.FoundBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_ON_SCREEN = 600
private const val MAX_POSSIBLE = 200
private const val FIRST_PROBABLE = 5

/** Which long lists are open. The same for "File" and "Link". */
class Folds(probable: Boolean = false, possible: Boolean = false, links: Boolean = false) {
    var probable by mutableStateOf(probable)
    var possible by mutableStateOf(possible)
    var links by mutableStateOf(links)

    fun close() {
        probable = false
        possible = false
        links = false
    }
}

@Composable
fun rememberFolds() = rememberSaveable(saver = listSaver({ listOf(it.probable, it.possible, it.links) }, { Folds(it[0], it[1], it[2]) })) { Folds() }

/**
 * The same list in "Text", "File" and "Link": the sure first, then some of the probable, and the possible are folded.
 * An ordinary page has many probable texts from its menus, and they must not push everything else far down.
 * [onTry] opens a found text for decoding by hand. Without [where] the place is not written: there is only one.
 */
fun LazyListScope.findings(all: List<Finding>, bulgarian: Boolean, folds: Folds, onSave: (Finding) -> Unit, onSearch: (String) -> Unit, onTry: ((String) -> Unit)?, where: Boolean = true) {
    val groups = all.groupBy { it.certainty }
    groups[Certainty.SURE]?.let { sure ->
        item { GroupTitle(title(Certainty.SURE, bulgarian), sure.size, color(Certainty.SURE)) }
        items(sure) { FindingCard(it, bulgarian, onSave, onSearch, onTry, where) }
    }
    groups[Certainty.PROBABLE]?.let { probable ->
        item { GroupTitle(title(Certainty.PROBABLE, bulgarian), probable.size, color(Certainty.PROBABLE)) }
        items(if (folds.probable) probable else probable.take(FIRST_PROBABLE)) { FindingCard(it, bulgarian, onSave, onSearch, onTry, where) }
        if (probable.size > FIRST_PROBABLE) item {
            val rest = probable.size - FIRST_PROBABLE
            SideButton(if (folds.probable) (if (bulgarian) "Покажи само първите $FIRST_PROBABLE" else "Show only the first $FIRST_PROBABLE") else if (bulgarian) "Покажи още $rest" else "Show $rest more", Modifier.fillMaxWidth()) { folds.probable = !folds.probable }
        }
    }
    // Never folded: otherwise it looks as if nothing was found.
    val (locked, possible) = groups[Certainty.POSSIBLE].orEmpty().partition { it.locked != null }
    if (locked.isNotEmpty()) {
        item { GroupTitle(if (bulgarian) "Може би заключено с парола" else "Maybe locked with a password", locked.size, StatusColors.warning) }
        items(locked) { LockedCard(it, bulgarian) }
    }
    if (possible.isNotEmpty()) {
        item { GroupTitle(title(Certainty.POSSIBLE, bulgarian), possible.size, color(Certainty.POSSIBLE), folds.possible, bulgarian) { folds.possible = !folds.possible } }
        if (folds.possible) {
            items(possible.take(MAX_POSSIBLE)) { FindingCard(it, bulgarian, onSave, onSearch, onTry, where) }
            if (possible.size > MAX_POSSIBLE) item { Hint(if (bulgarian) "Показани са първите $MAX_POSSIBLE." else "The first $MAX_POSSIBLE are shown.") }
        }
    }
}

fun LazyListScope.ordinaryLinks(links: List<String>, bulgarian: Boolean, folds: Folds, onSearch: (String) -> Unit) {
    if (links.isEmpty()) return
    item { GroupTitle(if (bulgarian) "Обикновени линкове" else "Ordinary links", links.size, HeaderColors.text, folds.links, bulgarian) { folds.links = !folds.links } }
    if (folds.links) items(links) { link ->
        Card {
            Text(link.take(MAX_ON_SCREEN), color = HeaderColors.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            Row(Modifier.fillMaxWidth(), Arrangement.End) {
                SearchButton(link, bulgarian, onSearch)
                CopyButton(link, bulgarian)
            }
        }
    }
}

@Composable
fun Summary(findings: List<Finding>, bulgarian: Boolean) = Text(summary(findings, bulgarian), color = HeaderColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)

/** With [onToggle] the group can be opened and closed. */
@Composable
fun GroupTitle(text: String, count: Int, color: Color, open: Boolean = true, bulgarian: Boolean = true, onToggle: (() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$text ($count)", Modifier.weight(1f).semantics { heading() }, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (onToggle != null) SideButton(if (open) (if (bulgarian) "Свий" else "Fold") else if (bulgarian) "Покажи" else "Show", onClick = onToggle)
    }

private fun color(certainty: Certainty) = when (certainty) {
    Certainty.SURE -> StatusColors.good
    Certainty.PROBABLE -> StatusColors.warning
    Certainty.POSSIBLE -> HeaderColors.muted
}

@Composable
fun Card(content: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().background(HeaderColors.surface, RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) { content() }

/** Does not say which program hid it: that cannot be known. */
@Composable
private fun LockedCard(finding: Finding, bulgarian: Boolean) = Card {
    val size = formatSize(finding.locked ?: 0, bulgarian)
    Text(if (bulgarian) "Прилича на скрито съобщение, около $size" else "Looks like a hidden message, about $size", color = HeaderColors.text, fontSize = 15.sp)
    Hint(if (bulgarian) "Не се чете без паролата. Понякога и обикновена снимка изглежда така." else "It cannot be read without the password. Sometimes an ordinary photo looks like this too.")
    Column(Modifier.padding(bottom = 8.dp)) { Hint((if (bulgarian) "Къде: " else "Where: ") + describe(finding.place, bulgarian)) }
}

/** Everything found is plain text: links do not open by a tap on them, files can only be saved. */
@Composable
private fun FindingCard(finding: Finding, bulgarian: Boolean, onSave: (Finding) -> Unit, onSearch: (String) -> Unit, onTry: ((String) -> Unit)?, where: Boolean) = Card {
    val bytes = finding.bytes
    val value = if (bytes != null) describe(bytes, bulgarian) else onScreen(finding.value)
    Text(value, color = HeaderColors.text, fontSize = 15.sp, fontFamily = if (finding.onion != null || finding.isLink) FontFamily.Monospace else FontFamily.Default)
    if (finding.onion != null && finding.onion != OnionCheck.Valid) Text(describe(finding.onion, bulgarian), color = StatusColors.warning, fontSize = 14.sp)
    if ((bytes?.type == FileType.JPEG || bytes?.type == FileType.MP4) && finding.steps.isEmpty()) {
        Hint(if (bulgarian) "Някои телефони сами добавят такива данни, например видео към снимката." else "Some phones add such data by themselves, for example a video to the photo.")
    }
    val link = finding.value.takeIf { bytes == null && (finding.isLink || finding.onion == OnionCheck.Valid) && Fetcher.parse(it) != null }
    val tried = onTry.takeIf { bytes == null && finding.onion == null && !finding.isLink }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
            if (where) Hint((if (bulgarian) "Къде: " else "Where: ") + describe(finding.place, bulgarian))
            Hint((if (bulgarian) "Как: " else "How: ") + describe(finding.steps, bulgarian))
        }
        // One button fits next to the text, two do not.
        if (bytes != null) TextButton(onClick = { onSave(finding) }) { Text(if (bulgarian) "Запази" else "Save") }
        else if (link == null && tried == null) CopyButton(finding.value, bulgarian)
    }
    if (link != null) Row(Modifier.fillMaxWidth(), Arrangement.End) {
        SearchButton(link, bulgarian, onSearch)
        CopyButton(finding.value, bulgarian)
    }
    if (tried != null) Row(Modifier.fillMaxWidth(), Arrangement.End) {
        TextButton(onClick = { tried(finding.value) }) { Text(if (bulgarian) "Опитай сам" else "Try it yourself") }
        CopyButton(finding.value, bulgarian)
    }
}

fun onScreen(text: String) = if (text.length > MAX_ON_SCREEN) text.take(MAX_ON_SCREEN) + "…" else text

@Composable
private fun SearchButton(link: String, bulgarian: Boolean, onSearch: (String) -> Unit) =
    TextButton(onClick = { onSearch(link) }) { Text(if (bulgarian) "Търси и в него" else "Search in it too") }

@Composable
fun CopyButton(text: String, bulgarian: Boolean) {
    val context = LocalContext.current
    TextButton(onClick = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
        Toast.makeText(context, if (bulgarian) "Копирано" else "Copied", Toast.LENGTH_SHORT).show()
    }) { Text(if (bulgarian) "Копирай" else "Copy") }
}

/** Saves a found file where the user chooses. The second argument is the name of the file in which it was found. */
@Composable
fun rememberFoundSaver(bulgarian: Boolean): (Finding, String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(bg: String, en: String) = Toast.makeText(context, if (bulgarian) bg else en, Toast.LENGTH_SHORT).show()
    var saving by remember { mutableStateOf<FoundBytes?>(null) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val found = saving
        saving = null
        if (uri != null && found != null) scope.launch { if (write(context, found, uri)) toast("Записано", "Saved") else toast("Не се записа", "Not saved") }
        else if (uri != null) toast("Не се записа, опитай пак", "Not saved, try again")
    }
    return { finding, name ->
        finding.bytes?.let { found ->
            saving = found
            val extension = found.type?.extensions?.first() ?: "bin"
            try { saver.launch("${name.substringBeforeLast('.').ifEmpty { "image" }}-found.$extension") }
            catch (_: ActivityNotFoundException) { toast("Няма приложение за запис на файл", "There is no app for saving a file") }
        }
    }
}

private suspend fun write(context: Context, found: FoundBytes, uri: Uri) = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openOutputStream(uri)!!.use { it.write(found.source, found.start, found.size) }
        true
    } catch (_: Exception) {
        false
    }
}
