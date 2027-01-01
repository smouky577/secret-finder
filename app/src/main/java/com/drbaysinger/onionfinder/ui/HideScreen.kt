package com.drbaysinger.onionfinder.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drbaysinger.onionfinder.hide.Hidden
import com.drbaysinger.onionfinder.hide.HideMethod
import com.drbaysinger.onionfinder.hide.HidePage
import com.drbaysinger.onionfinder.hide.PageElement
import com.drbaysinger.onionfinder.hide.PageImage
import com.drbaysinger.onionfinder.hide.Secret
import com.drbaysinger.onionfinder.hide.Verdict
import com.drbaysinger.onionfinder.onion.OnionCheck

/** Three steps and one button that is always in sight. Then what is added, and only then a new file. */
@Composable
fun HideScreen(bulgarian: Boolean, model: HideViewModel = viewModel()) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    fun toast(bg: String, en: String) = Toast.makeText(context, if (bulgarian) bg else en, Toast.LENGTH_SHORT).show()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) model.open(uri) }
    val newName = model.newName()
    val type = if (newName.endsWith(".html") || newName.endsWith(".htm")) "text/html" else if (newName.endsWith(".txt")) "text/plain" else "application/octet-stream"
    val saver = rememberLauncherForActivityResult(remember(type) { ActivityResultContracts.CreateDocument(type) }) { uri -> if (uri != null) model.save(uri) }

    // Outside the lists, so that closing a choice returns to the same place.
    val list = rememberLazyListState()
    val page = model.page
    val zoneImage = model.zoneImage
    when (model.choosing) {
        Choosing.ELEMENT -> if (page != null) {
            ElementList(
                if (bulgarian) "Докосни елемент" else "Tap an element",
                if (bulgarian) "В него ще е скритото. Така е написан в кода на страницата." else "The secret will be in it. This is how it is written in the code of the page.",
                page.elements, bulgarian, { model.method == HideMethod.ONCLICK && it.hasClick }, model::take,
            ) { model.choose(null) }
            return
        }
        Choosing.IMAGE -> if (page != null) {
            ElementList(
                if (bulgarian) "Докосни картинка" else "Tap an image",
                if (bulgarian) "После ще начертаеш зоната върху нея." else "Then you will draw the zone on it.",
                page.images, bulgarian, { it.hasZones || model.work != null }, { model.take(it) },
            ) { model.stop(); model.choose(null) }
            return
        }
        Choosing.ZONE -> if (zoneImage != null) {
            ZoneScreen(zoneImage, model.zone, bulgarian, model::resize, model::mark) { model.choose(null) }
            return
        }
        null -> Unit
    }
    val hidden = model.hidden
    if (hidden != null && page != null) {
        Result(hidden, page.isHtml, model, bulgarian) {
            try { saver.launch(newName) } catch (_: ActivityNotFoundException) { toast("Няма приложение за запис на файл", "There is no app for saving a file") }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                ScreenTitle(
                    if (bulgarian) "Скрий текст или адрес" else "Hide a text or an address",
                    if (bulgarian) "Получаваш нов файл с текста вътре. Сайтът и оригиналът не се променят." else "You get a new file with the text inside. The site and the original do not change.",
                )
            }
            item { WhatStep(model, bulgarian) }
            item {
                WhereStep(model, bulgarian, onDownload = { focus.clearFocus(); model.download() }) {
                    focus.clearFocus()
                    model.fromLink(false)
                    try { picker.launch(arrayOf("text/*", "application/xhtml+xml", "application/xml", "application/octet-stream")) }
                    catch (_: ActivityNotFoundException) { toast("Няма приложение за избор на файл", "There is no app for choosing a file") }
                }
            }
            if (page != null) item { HowStep(model, page, bulgarian) }
        }
        // In landscape the keyboard and the button together would cover the field.
        if (!isLandscape() || !isTyping()) Below {
            val problem = model.hideError?.let { describe(it, bulgarian) } ?: model.sourceError?.let { describe(it, bulgarian) } ?: if (model.noMemory) describe(ImageError.NO_MEMORY, bulgarian) else null
            val missing = model.missing
            if (model.work != null) Working(model, bulgarian)
            else {
                if (problem != null) Text(problem, color = StatusColors.wrong, fontSize = 15.sp)
                else if (missing != null) Text(describe(missing, bulgarian), color = HeaderColors.text, fontSize = 15.sp)
                MainButton(if (bulgarian) "Скрий" else "Hide", missing == null) { focus.clearFocus(); model.preview() }
            }
        }
    }
}

/** Always in sight under the list. */
@Composable
private fun Below(content: @Composable () -> Unit) = Column {
    HorizontalDivider(color = HeaderColors.surface)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Working(model: HideViewModel, bulgarian: Boolean) {
    val work = model.work ?: return
    Text(describe(work, model.percent, bulgarian), color = HeaderColors.text, fontSize = 15.sp)
    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), trackColor = HeaderColors.surface)
    if (work != HideWork.SAVING) SideButton(if (bulgarian) "Спри" else "Stop", Modifier.fillMaxWidth(), onClick = model::stop)
}

@Composable
private fun StepTitle(number: Int, text: String) = Text("$number. $text", Modifier.semantics { heading() }, color = HeaderColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)

@Composable
private fun WhatStep(model: HideViewModel, bulgarian: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val idle = model.work == null
    StepTitle(1, if (bulgarian) "Какво да скрия" else "What to hide")
    OutlinedTextField(
        value = model.input,
        onValueChange = model::type,
        modifier = Modifier.fillMaxWidth(),
        enabled = idle,
        label = { Text(if (bulgarian) "Текст или адрес" else "Text or address") },
        maxLines = 5,
        // Other keyboards correct words and put a space after a dot, which breaks an address.
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
    )
    SecretStatus(model.secret, bulgarian)
    PasteAndClear(model.input, bulgarian, idle, model::type)
}

@Composable
private fun WhereStep(model: HideViewModel, bulgarian: Boolean, onDownload: () -> Unit, onPick: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val idle = model.work == null
    val page = model.page
    StepTitle(2, if (bulgarian) "Къде да го скрия" else "Where to hide it")
    if (page != null) {
        val kind = if (page.isHtml) (if (bulgarian) "HTML страница" else "HTML page") else if (bulgarian) "текстов файл" else "text file"
        Chosen(
            model.name.ifEmpty { kind }, "$kind · ${formatSize(page.size, bulgarian)}", StatusColors.good,
            if (bulgarian) "Смени" else "Change", idle, model::forgetPage,
        )
        return@Column
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        SideButton(if (bulgarian) "От телефона" else "From the phone", Modifier.weight(1f), idle, onPick)
        SideButton(if (bulgarian) "От линк" else "From a link", Modifier.weight(1f), idle) { model.fromLink(!model.byLink) }
    }
    if (model.byLink) {
        OutlinedTextField(
            value = model.link,
            onValueChange = model::typeLink,
            modifier = Modifier.fillMaxWidth(),
            enabled = idle,
            label = { Text(if (bulgarian) "https:// линк към страницата" else "https:// link to the page") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (model.link.isNotBlank()) onDownload() }),
        )
        PasteAndClear(model.link, bulgarian, idle, model::typeLink)
        SideButton(if (bulgarian) "Свали копие на страницата" else "Download a copy of the page", Modifier.fillMaxWidth(), idle && model.link.isNotBlank(), onDownload)
        Hint(if (bulgarian) "Сайтът ще види IP адреса на телефона." else "The site will see the IP address of the phone.")
    } else Hint(if (bulgarian) "В HTML страница или текстов файл." else "In an HTML page or a text file.")
}

@Composable
private fun HowStep(model: HideViewModel, page: HidePage, bulgarian: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val idle = model.work == null
    // Closed again for every new page.
    var all by rememberSaveable(page) { mutableStateOf(false) }
    StepTitle(3, if (bulgarian) "Как да го скрия" else "How to hide it")
    if (!all) Chosen(
        title(model.method, bulgarian), explain(model.method, bulgarian), HeaderColors.text,
        // Only spaces and tabs can be hidden in a text file.
        if (!page.isHtml) null else if (bulgarian) "Друг начин" else "Another way", idle,
    ) { all = true }
    else {
        val (always, forAddress) = HideMethod.entries.partition { !it.onlyAddress }
        val address = model.secret.link != null
        val choose = { method: HideMethod -> model.use(method); all = false }
        Column(Modifier.selectableGroup()) {
            for (method in always) MethodRow(method, model.method == method, idle, bulgarian) { choose(method) }
            if (!address) Text(
                if (bulgarian) "Само когато скриваш адрес (.onion, http:// или https://):" else "Only when you hide an address (.onion, http:// or https://):",
                Modifier.padding(top = 8.dp), color = StatusColors.warning, fontSize = 14.sp,
            )
            for (method in forAddress) MethodRow(method, model.method == method, idle && address, bulgarian) { choose(method) }
        }
        return@Column
    }
    if (model.method == HideMethod.DATA || model.method == HideMethod.ONCLICK) Choice(model.element, idle, if (bulgarian) "Избери елемент" else "Choose an element", bulgarian) { model.choose(Choosing.ELEMENT) }
    if (model.method == HideMethod.AREA) {
        val image = model.zoneImage
        if (page.images.isEmpty()) Text(if (bulgarian) "В страницата няма картинки. Избери друг начин." else "There are no images in the page. Choose another way.", color = StatusColors.warning, fontSize = 15.sp)
        else Choice(image?.image, idle, if (bulgarian) "Избери картинка" else "Choose an image", bulgarian) { model.choose(Choosing.IMAGE) }
        if (image != null) {
            model.zone?.let { Hint((if (bulgarian) "Зона: " else "Zone: ") + "${it.left}, ${it.top} – ${it.right}, ${it.bottom}") }
            SideButton(if (model.zone == null) (if (bulgarian) "Посочи зоната" else "Mark the zone") else if (bulgarian) "Промени зоната" else "Change the zone", Modifier.fillMaxWidth(), idle) { model.choose(Choosing.ZONE) }
        }
    }
    if (page.canAddBase) Row(Modifier.fillMaxWidth().toggleable(model.addBase, idle, Role.Checkbox, onValueChange = model::useBase).padding(vertical = 4.dp), Arrangement.spacedBy(12.dp)) {
        Checkbox(checked = model.addBase, onCheckedChange = null, enabled = idle)
        Column {
            Text(if (bulgarian) "Картинките и стиловете да идват от сайта" else "Take the images and the styles from the site", color = HeaderColors.text, fontSize = 15.sp)
            Hint(
                if (bulgarian) "Те не са в копието. Добавя се и един ред <base>, а сайтът вижда кой отваря копието."
                else "They are not in the copy. One <base> line is added too, and the site sees who opens the copy.",
            )
        }
    }
}

/** What is chosen in a step, with the button that changes it. */
@Composable
private fun Chosen(title: String, explain: String, color: Color, button: String?, enabled: Boolean, onChange: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(HeaderColors.surface, RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(title, color = color, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Hint(explain)
    }
    if (button != null) TextButton(onChange, enabled = enabled) { Text(button) }
}

/** What exactly is added, before anything is written. After the file is saved: what came out of the check. */
@Composable
private fun Result(hidden: Hidden, isHtml: Boolean, model: HideViewModel, bulgarian: Boolean, onSave: () -> Unit) {
    val saving = model.work == HideWork.SAVING
    BackHandler { if (!saving) model.back() }
    val verdict = model.verdict
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column {
                    BackButton(backText(bulgarian), !saving, model::back)
                    val size = formatSize(hidden.additions.sumOf { it.bytes.size }, bulgarian)
                    ScreenTitle(
                        if (bulgarian) "Ето какво се добавя" else "This is what is added",
                        (if (bulgarian) "Общо $size. Всичко останало е същото." else "$size in total. Everything else is the same.") + if (model.method == HideMethod.WHITESPACE) (if (bulgarian) " · е интервал, → е таб." else " · is a space, → is a tab.") else "",
                    )
                }
            }
            items(hidden.additions) { added ->
                Column(Modifier.fillMaxWidth().background(HeaderColors.surface, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Hint((if (bulgarian) "Ред " else "Line ") + added.line)
                    // The added <base> is code, also when the rest is spaces.
                    val shown = if (added.text.isBlank()) visible(added.text, HideMethod.WHITESPACE) else visible(added.text, HideMethod.COMMENT)
                    Text(shown, color = HeaderColors.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
        Below {
            if (model.work != null) Working(model, bulgarian)
            else if (verdict != null) {
                Text(describe(verdict, bulgarian), color = if (verdict == Verdict.SAME) StatusColors.good else StatusColors.warning, fontSize = 16.sp)
                Hint(
                    if (bulgarian) "Новият файл е „${model.savedName}“. За да видиш скритото, избери го в раздел „Файл“."
                    else "The new file is \"${model.savedName}\". To see what is hidden, choose it in the section \"File\".",
                )
                MainButton(if (bulgarian) "Скрий нещо друго" else "Hide something else", onClick = model::restart)
            } else {
                model.saveError?.let { Text(describe(it, bulgarian), color = StatusColors.wrong, fontSize = 15.sp) }
                if (model.noMemory) Text(describe(ImageError.NO_MEMORY, bulgarian), color = StatusColors.wrong, fontSize = 15.sp)
                // РЕШЕНИЕ (2026-12-26): надписът е само на екрана, точно над „Запази“, а не в самия файл. Причина: да се прочете преди записа.
                if (isHtml) Text(
                    if (bulgarian) "Това е скриване, не защита. Всеки, който погледне кода, може да го намери."
                    else "This is hiding, not protection. Anyone who looks at the code can find it.",
                    color = StatusColors.warning, fontSize = 14.sp,
                )
                MainButton(if (bulgarian) "Запази новия файл" else "Save the new file", onClick = onSave)
            }
        }
    }
}

@Composable
private fun SecretStatus(secret: Secret, bulgarian: Boolean) {
    val wrong = secret.wrong
    when {
        secret.text.isEmpty() -> Unit
        wrong != null -> Text(describe(wrong, bulgarian), color = StatusColors.wrong, fontSize = 15.sp)
        secret.hasOnion -> Text(describe(OnionCheck.Valid, bulgarian), color = StatusColors.good, fontSize = 15.sp)
        secret.text.length < Secret.SHORT -> Text(
            if (bulgarian) "Текст под ${Secret.SHORT} знака може да не се намери после." else "A text under ${Secret.SHORT} characters may not be found later.",
            color = StatusColors.warning, fontSize = 15.sp,
        )
    }
}

@Composable
private fun MethodRow(method: HideMethod, selected: Boolean, enabled: Boolean, bulgarian: Boolean, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().selectable(selected, enabled, Role.RadioButton, onClick = onClick).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column {
            Text(title(method, bulgarian), color = if (enabled) HeaderColors.text else HeaderColors.muted, fontSize = 15.sp)
            Hint(explain(method, bulgarian))
        }
    }

@Composable
private fun Choice(chosen: PageElement?, enabled: Boolean, button: String, bulgarian: Boolean, onChoose: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (chosen != null) Text((if (bulgarian) "Ред ${chosen.line}: " else "Line ${chosen.line}: ") + chosen.label, color = HeaderColors.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
    SideButton(button, Modifier.fillMaxWidth(), enabled, onChoose)
}

/** What can be chosen in the page, as it is written in the code. */
@Composable
private fun <T : PageElement> ElementList(title: String, explain: String, all: List<T>, bulgarian: Boolean, taken: (T) -> Boolean, onChoose: (T) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var filter by rememberSaveable { mutableStateOf("") }
    val shown = remember(all, filter) { if (filter.isBlank()) all else all.filter { it.label.contains(filter.trim(), ignoreCase = true) } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Column {
                BackButton(backText(bulgarian), onClick = onClose)
                ScreenTitle(title, explain)
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(if (bulgarian) "Търси по текст или таг" else "Search by text or tag") },
                )
                if (shown.isEmpty()) Hint(if (bulgarian) "Няма такъв елемент." else "There is no such element.")
            }
        }
        items(shown) { element ->
            val free = !taken(element)
            Column(Modifier.fillMaxWidth().clickable(free) { onChoose(element) }.padding(vertical = 10.dp)) {
                Hint((if (bulgarian) "Ред " else "Line ") + element.line + if (element is PageImage && element.width > 0 && element.height > 0) " · ${element.width}×${element.height}" else "")
                Text(element.label, color = if (free) HeaderColors.text else HeaderColors.muted, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
