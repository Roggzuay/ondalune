package io.github.roggzuay.ondalune.ui.screens.themes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeImportSheet(result: LookResult, base: PlayerCustomizationSettings, coverSeed: String? = null,
    onTry: (Look, Set<LookSection>) -> Unit, onSave: (Look) -> Unit,
    onSaveAndApply: (Look, Set<LookSection>) -> Unit, onDismiss: () -> Unit, atCapacity: Boolean = false) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (result) {
                LookResult.TooNew -> { Text("Update Ondalune to use this theme.", style = MaterialTheme.typography.titleLarge); TextButton(onClick = onDismiss) { Text("Close") } }
                is LookResult.Invalid -> {
                    Text("Couldn't read this theme", style = MaterialTheme.typography.titleLarge)
                    result.errors.take(ShownErrors).forEach { Text("${it.path.take(80)}: ${it.message}", color = MaterialTheme.colorScheme.error) }
                    if (result.errors.size > ShownErrors) Text("and ${result.errors.size - ShownErrors} more", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                is LookResult.Ok -> {
                    val look = result.look
                    var selectedNames by rememberSaveable(look) { mutableStateOf(look.sections.map { it.name }) }
                    val selected = selectedNames.mapNotNull { name -> LookSection.entries.find { it.name == name } }.toSet()
                    Text(look.name, style = MaterialTheme.typography.headlineSmall)
                    look.author?.takeIf { it.isNotBlank() }?.let { Text("By $it", style = MaterialTheme.typography.bodyMedium) }
                    look.description?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    if (atCapacity) Text(FullMessage, color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column { ThemePreview(look, base, coverSeed, modeOverride = AppThemeMode.LIGHT); Text("Light", style = MaterialTheme.typography.labelMedium) }
                        Column { ThemePreview(look, base, coverSeed, modeOverride = AppThemeMode.DARK); Text("Dark", style = MaterialTheme.typography.labelMedium) }
                    }
                    if ((look.home?.sections as? HomeChoice.Sections)?.list?.contains(HomeSection.YOUR_MIX) == false) {
                        Text("This theme hides the Your Mix hero", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Apply these parts", style = MaterialTheme.typography.titleMedium)
                    ThemeSectionChoices(look, selected) { section ->
                        selectedNames = if (section in selected) selectedNames - section.name else selectedNames + section.name
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onTry(look, selected) }, enabled = selected.isNotEmpty()) { Text("Try") }
                        OutlinedButton(onClick = { onSave(look) }, enabled = !atCapacity) { Text("Save") }
                    }
                    Button(onClick = { onSaveAndApply(look, selected) }, enabled = !atCapacity && selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Save and apply") }
                }
            }
        }
    }
}

@Composable
internal fun ThemeSectionChoices(look: Look, selected: Set<LookSection>, onToggle: (LookSection) -> Unit) {
    look.sections.forEach { section ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("part_${section.name}")
            .toggleable(value = section in selected, role = Role.Checkbox, onValueChange = { onToggle(section) }), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Checkbox(checked = section in selected, onCheckedChange = null)
            Text(sectionSummary(look, section), Modifier.padding(vertical = 12.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A file can be wrong in a thousand places; the first few say enough. */
private const val ShownErrors = 10
