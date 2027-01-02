package com.drbaysinger.onionfinder.ui

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drbaysinger.onionfinder.R

// РЕШЕНИЕ (2027-01-01): избрано „Файл“ вместо „Картинка“. Причина: там се избират и текст, и HTML страница.
enum class Section(@DrawableRes val icon: Int, private val bg: String, private val en: String) {
    CHECK(R.drawable.ic_check, "Провери", "Check"),
    TEXT(R.drawable.ic_text, "Текст", "Text"),
    FILE(R.drawable.ic_file, "Файл", "File"),
    LINK(R.drawable.ic_link, "Линк", "Link"),
    HIDE(R.drawable.ic_hide, "Скрий", "Hide");

    fun title(bulgarian: Boolean) = if (bulgarian) bg else en
}

@Composable
fun isLandscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/** The keyboard takes half of the screen, so then the place is for the field. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun isTyping() = WindowInsets.isImeVisible

// РЕШЕНИЕ (2027-01-01): разделите са долу с икони, а не горе под името. Причина: горе дразнеха и не ставаше ясно какво се прави.
@Composable
fun SectionsBelow(current: Section, bulgarian: Boolean, onChoose: (Section) -> Unit) = Column {
    HorizontalDivider(color = HeaderColors.surface)
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        for (section in Section.entries) SectionButton(section, section == current, bulgarian, Modifier.weight(1f)) { onChoose(section) }
    }
}

/** In landscape the height is little, so the sections are on the left. With a large text size of the phone they stand closer and the icons are smaller, so that all are seen. */
@Composable
fun SectionsAside(current: Section, bulgarian: Boolean, onChoose: (Section) -> Unit) =
    BoxWithConstraints(Modifier.width(88.dp).fillMaxHeight()) {
        // For the icon and the space. 6 dp are around the icon and under it.
        val free = maxHeight / Section.entries.size - with(LocalDensity.current) { titleHeight.toDp() } - 6.dp
        val icon = free.coerceIn(16.dp, usualIcon)
        val space = ((free - icon) / 2).coerceIn(0.dp, usualSpace)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).selectableGroup(), Arrangement.Center) {
            for (section in Section.entries) SectionButton(section, section == current, bulgarian, Modifier.fillMaxWidth(), space, icon) { onChoose(section) }
        }
    }

private val usualSpace = 7.dp
private val usualIcon = 24.dp
private val titleHeight = 16.sp

@Composable
private fun SectionButton(section: Section, selected: Boolean, bulgarian: Boolean, modifier: Modifier, space: Dp = usualSpace, icon: Dp = usualIcon, onClick: () -> Unit) {
    val color = if (selected) HeaderColors.accent else HeaderColors.muted
    Column(
        modifier.selectable(selected, role = Role.Tab, onClick = onClick).padding(vertical = space),
        Arrangement.spacedBy(2.dp),
        Alignment.CenterHorizontally,
    ) {
        Box(Modifier.background(if (selected) HeaderColors.surface else HeaderColors.background, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 2.dp)) {
            Icon(painterResource(section.icon), null, Modifier.size(icon), color)
        }
        Text(section.title(bulgarian), color = color, fontSize = 12.sp, lineHeight = titleHeight, letterSpacing = 0.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false)
    }
}
