package io.github.roggzuay.ondalune.ui.screens.themes

import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.heightIn
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.viewmodel.ThemeController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val FullMessage = "You have 50 themes. Delete one to save another."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesRow(controller: ThemeController, base: PlayerCustomizationSettings, coverSeed: String? = null,
    snackbar: SnackbarHostState? = null, pendingUri: String? = null, onUriConsumed: () -> Unit = {}) {
    val entries by controller.themes.collectAsState()
    val atCapacity = entries.count { !it.builtIn } >= 50
    val active by controller.active.collectAsState()
    val canUndo by controller.canUndo.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fallbackHost = remember { SnackbarHostState() }
    val host = snackbar ?: fallbackHost
    fun message(text: String, undo: Boolean = false) {
        host.currentSnackbarData?.dismiss()
        scope.launch {
            if (host.showSnackbar(text, actionLabel = if (undo) "Undo" else null, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) controller.undo()
        }
    }
    fun apply(look: Look, parts: Set<LookSection> = look.sections, makeActive: Boolean = true) {
        controller.apply(look, parts, makeActive); message("Applied ${look.name}", undo = true)
    }
    fun save(action: () -> SaveResult, success: String): Boolean = runCatching {
        if (action() == SaveResult.Full) { message(FullMessage); false } else { message(success); true }
    }.getOrElse { message("Couldn't save this theme. Please try again."); false }
    var importText by rememberSaveable { mutableStateOf<String?>(null) }
    var exportText by rememberSaveable { mutableStateOf<String?>(null) }
    var importMenu by remember { mutableStateOf(false) }
    var saveDialog by rememberSaveable { mutableStateOf(false) }
    var rename by remember { mutableStateOf<Look?>(null) }
    var deleting by remember { mutableStateOf<Look?>(null) }
    var partsLook by remember { mutableStateOf<Look?>(null) }
    var remixing by rememberSaveable { mutableStateOf(false) }
    suspend fun read(uri: Uri) {
        importText = withContext(Dispatchers.IO) { ThemeFiles.readUri(context.contentResolver, uri) } ?: ""
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) scope.launch { read(uri) } }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = exportText
        if (uri != null && text != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: error("Unavailable destination") }.isSuccess }
            message(if (ok) "Theme exported" else "Couldn't export this theme. Please try again.")
        }
        exportText = null
    }
    LaunchedEffect(pendingUri) { if (pendingUri != null) { read(Uri.parse(pendingUri)); onUriConsumed() } }
    DisposableEffect(controller) { onDispose { controller.clearUndoChip() } }

    Column(Modifier.fillMaxWidth().testTag("themes_panel"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Themes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 10.dp))
            Box {
                TextButton(onClick = { importMenu = true }) { Text("Import ▾") }
                DropdownMenu(importMenu, onDismissRequest = { importMenu = false }) {
                    DropdownMenuItem(text = { Text("From file") }, onClick = { importMenu = false; open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) })
                    DropdownMenuItem(text = { Text("Paste text") }, onClick = { importMenu = false; importText = clipboard.getText()?.text.orEmpty().take(LookCodec.MaxBytes + 1) })
                }
            }
        }
        FilledTonalButton(onClick = { remixing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("theme_remix")) {
            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
            Text("Remix a new look", Modifier.padding(start = 10.dp))
        }
        LazyRow(Modifier.fillMaxWidth().testTag("theme_cards"), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries, key = { it.look.id }) { entry ->
                val look = entry.look
                var menu by remember { mutableStateOf(false) }
                OutlinedCard(Modifier.width(136.dp).testTag("theme_card_${look.id}")
                    .combinedClickable(role = Role.Button, onClick = { apply(look) }, onLongClick = { menu = true }),
                    border = BorderStroke(if (active?.id == look.id) 2.dp else 1.dp, if (active?.id == look.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(11.dp)) {
                        ThemePreview(look, base, coverSeed)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(look.name, Modifier.weight(1f).padding(top = 14.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box {
                                IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp).testTag("theme_menu_${look.id}")) { Icon(Icons.Default.MoreVert, "Options for ${look.name}") }
                                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Apply some parts…") }, onClick = { menu = false; partsLook = look })
                                    if (!entry.builtIn) {
                                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; rename = look })
                                        DropdownMenuItem(text = { Text("Update from current look") }, onClick = { menu = false; save({ controller.updateFromCurrent(look.id); SaveResult.Saved }, "Updated ${look.name}") })
                                    }
                                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; save({ controller.duplicate(look) }, "Theme duplicated") })
                                    DropdownMenuItem(text = { Text("Share") }, onClick = { menu = false; runCatching { context.startActivity(Intent.createChooser(ThemeFiles.shareIntent(context, look), "Share theme")) }.onFailure { message("Couldn't share this theme. Please try again.") } })
                                    DropdownMenuItem(text = { Text("Export to file") }, onClick = { menu = false; exportText = ThemeFiles.exportText(look); export.launch("${ThemeFiles.slug(look.name)}.ondalune-theme.json") })
                                    DropdownMenuItem(text = { Text("Copy as text") }, onClick = { menu = false; clipboard.setText(AnnotatedString(ThemeFiles.exportText(look))); message("Theme copied") })
                                    if (!entry.builtIn) DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = look })
                                }
                            }
                        }
                    }
                }
            }
            item(key = "save") {
                OutlinedCard(onClick = { saveDialog = true }, modifier = Modifier.width(136.dp).height(218.dp).testTag("theme_save")) {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        Text("+", style = MaterialTheme.typography.headlineLarge)
                        Text("Save look", style = MaterialTheme.typography.titleMedium)
                        Text("Keep your current choices", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        active?.let { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text("● ${it.name} in use", style = MaterialTheme.typography.labelMedium); if (it.edited) Text("Edited", style = MaterialTheme.typography.labelMedium) } }
        if (canUndo) TextButton(onClick = controller::undo, modifier = Modifier.testTag("theme_undo")) { Text("Undo") }
        if (snackbar == null) SnackbarHost(host)
    }
    if (saveDialog) SaveLookDialog(atCapacity = atCapacity, onDismiss = { saveDialog = false }, onSave = { name, description -> if (save({ controller.saveCurrent(name, description) }, "Saved $name")) saveDialog = false })
    rename?.let { look -> SaveLookDialog(initialName = look.name, initialDescription = look.description.orEmpty(), title = "Rename theme", onDismiss = { rename = null }, onSave = { name, description ->
        if (controller.rename(look.id, name, description) is LookResult.Ok) { rename = null; message("Theme renamed") }
    }) }
    deleting?.let { look -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete ${look.name}?") }, text = { Text("Your current appearance stays as it is.") },
        confirmButton = { TextButton(onClick = { runCatching { controller.delete(look.id) }.onFailure { message("Couldn't delete this theme.") }; deleting = null }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }) }
    if (remixing) RemixSheet(base, coverSeed, onDismiss = { remixing = false }) { look, parts ->
        remixing = false
        apply(look, parts, makeActive = false)
    }
    partsLook?.let { look ->
        var selectedNames by rememberSaveable(look) { mutableStateOf(look.sections.map { it.name }) }
        val selected = selectedNames.mapNotNull { name -> LookSection.entries.find { it.name == name } }.toSet()
        ModalBottomSheet(onDismissRequest = { partsLook = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Apply parts of ${look.name}", style = MaterialTheme.typography.titleLarge)
                ThemeSectionChoices(look, selected) { selectedNames = if (it in selected) selectedNames - it.name else selectedNames + it.name }
                Button(onClick = { apply(look, selected); partsLook = null }, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("theme_parts_apply")) { Text("Apply") }
            }
        }
    }
    importText?.let { text ->
        val result = remember(text) { LookCodec.decode(text) }
        ThemeImportSheet(result, base, coverSeed, onTry = { look, parts -> apply(look, parts, makeActive = false) },
            onSave = { look -> if (save({ controller.saveImported(look).first }, "Saved ${look.name}")) importText = null },
            onSaveAndApply = { look, parts ->
                var copy = look
                if (save({ controller.saveImported(look).let { copy = it.second; it.first } }, "Saved ${look.name}")) { apply(copy, parts); importText = null }
            }, onDismiss = { importText = null }, atCapacity = atCapacity)
    }
}

@Composable
private fun SaveLookDialog(initialName: String = "", initialDescription: String = "", title: String = "Save look", atCapacity: Boolean = false, onDismiss: () -> Unit, onSave: (String, String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    val errors = remember(name, description) {
        (LookCodec.decode(LookCodec.encode(Look("11111111-1111-4111-8111-111111111111", name, description = description))) as? LookResult.Invalid)?.errors.orEmpty()
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (atCapacity) Text(FullMessage, color = MaterialTheme.colorScheme.error)
            val nameError = errors.firstOrNull { it.path == "name" }
            OutlinedTextField(name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.testTag("look_name"), singleLine = true,
                isError = nameError != null && name.isNotEmpty(), supportingText = { if (nameError != null && name.isNotEmpty()) Text("name: ${nameError.message}") })
            val descriptionError = errors.firstOrNull { it.path == "description" }
            OutlinedTextField(description, onValueChange = { description = it }, label = { Text("Description (optional)") }, maxLines = 3,
                isError = descriptionError != null, supportingText = { descriptionError?.let { Text("description: ${it.message}") } })
        }
    }, confirmButton = { TextButton(onClick = { onSave(name, description.takeIf { it.isNotEmpty() }) }, enabled = errors.isEmpty() && !atCapacity, modifier = Modifier.testTag("look_save_confirm")) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

fun sectionSummary(look: Look, section: LookSection): String = when (section) {
    LookSection.COLORS -> look.colors?.let { part -> "Colours: " + listOfNotNull(when (part.source) { AppColorSource.CUSTOM -> "My colour ${part.seed.orEmpty()}"; AppColorSource.COVER -> "Cover colours"; AppColorSource.SOLID -> "System colours"; null -> part.seed }, part.palette?.label, part.mode?.label).joinToString(", ") } ?: "Colours"
    LookSection.TEXT -> "Fonts: " + listOfNotNull(look.text?.header?.label, look.text?.body?.label).joinToString(" and ").ifEmpty { "Labels and badges" }
    LookSection.SHAPES -> "Shapes: " + listOfNotNull(look.shapes?.corners?.label, look.shapes?.art?.label, look.shapes?.rowArt?.label).joinToString(", ").ifEmpty { "Cover outlines" }
    LookSection.LISTS -> "Lists: " + (look.lists?.nowPlayingRow?.label ?: "Cards, covers and play buttons")
    LookSection.HOME -> "Home: " + when (val choice = look.home?.sections) { HomeChoice.Default -> "Theme default"; is HomeChoice.Sections -> choice.list.joinToString(", ") { it.label }; null -> "Current sections" }
    LookSection.HERO -> "Hero: " + listOfNotNull(look.hero?.layout?.label, look.hero?.shapes?.label).joinToString(", ").ifEmpty { "Variety" }
    LookSection.PLAYER -> "Player: " + listOfNotNull(look.player?.background?.label, look.player?.seekBar?.label).joinToString(", ").ifEmpty { "Time, format and favourite button" }
    LookSection.NAVIGATION -> "Navigation: " + listOfNotNull(look.navigation?.dock?.label, look.navigation?.buttons?.let { "Icon order" }).joinToString(", ").ifEmpty { "Mini-player behaviour" }
    LookSection.FEEL -> "Feel: " + listOfNotNull(look.feel?.motion?.label, look.feel?.haptics?.let { if (it) "Haptics on" else "Haptics off" }).joinToString(", ")
    LookSection.LIBRARY -> "Library page: " + pageSummary(look.library, "tabs" to "Order", "columnsPortrait" to "Columns", "spacing" to "Spacing")
    LookSection.ALBUM -> "Album page: " + ((look.album?.values?.get("header") as? Choice)?.let { "${it.label} header" }
        ?: pageSummary(look.album, "backdrop" to "Background", "dim" to "Dimming", "coverSize" to "Cover size"))
    LookSection.ARTIST -> "Artist page: " + pageSummary(look.artist, "headerHeight" to "Portrait height", "titlePlace" to "Name", "parts" to "Sections")
}

private fun pageSummary(patch: OptionPatch?, vararg names: Pair<String, String>): String =
    names.filter { patch?.values?.containsKey(it.first) == true }.joinToString(", ") { it.second }.ifEmpty { "Details" }
