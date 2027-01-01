package com.drbaysinger.onionfinder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drbaysinger.onionfinder.R

private val colors = darkColorScheme(
    primary = HeaderColors.accent,
    onPrimary = HeaderColors.background,
    background = HeaderColors.background,
    onBackground = HeaderColors.text,
    surface = HeaderColors.background,
    onSurface = HeaderColors.text,
    onSurfaceVariant = HeaderColors.muted,
)

@Composable
fun OnionFinderApp(bulgarian: Boolean, onToggleLanguage: () -> Unit) {
    var section by rememberSaveable { mutableStateOf(Section.CHECK) }
    val links: LinkViewModel = viewModel()
    var address by rememberSaveable { mutableStateOf("") }
    var about by rememberSaveable { mutableStateOf(false) }
    val landscape = isLandscape()

    MaterialTheme(colorScheme = colors) {
        Column(Modifier.fillMaxSize().background(HeaderColors.background).safeDrawingPadding()) {
            TopBar(stringResource(R.string.app_name), bulgarian, onToggleLanguage) { about = true }
            Row(Modifier.weight(1f)) {
                if (landscape) SectionsAside(section, bulgarian) { section = it }
                Box(Modifier.weight(1f)) {
                    val search = { link: String -> links.open(link); section = Section.LINK }
                    when (section) {
                        Section.CHECK -> Box(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { AddressScreen(address, { address = it }, bulgarian) }
                        Section.FILE -> ImageScreen(bulgarian, search)
                        Section.LINK -> LinkScreen(bulgarian, links)
                        Section.HIDE -> HideScreen(bulgarian)
                    }
                }
            }
            if (!landscape && !isTyping()) SectionsBelow(section, bulgarian) { section = it }
        }
    }
    // Outside the theme on purpose: its taller lines make the window cover the app name in landscape.
    if (about) AboutDialog(bulgarian) { about = false }
}
