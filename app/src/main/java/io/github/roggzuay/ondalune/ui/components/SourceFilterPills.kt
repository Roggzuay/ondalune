package io.github.roggzuay.ondalune.ui.components

import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilters
import io.github.roggzuay.ondalune.ui.viewmodel.LibrarySourceChoice

/** The same saved source choice beside each collection's browsing controls. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibrarySourceFilterPills(
    sources: List<LibrarySourceChoice>,
    filters: LibraryFilters,
    onChange: (LibraryFilters) -> Unit,
    modifier: Modifier = Modifier
) {
    if (sources.size < 2) return
    val selected = filters.onlySourceId?.takeIf { id -> sources.any { it.id == id } }
    FlowRow(
        modifier.fillMaxWidth().testTag("collection_source_filters"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onChange(filters.copy(onlySourceId = null)) },
            label = { Text("All sources") },
            modifier = Modifier.testTag("collection_source_all")
        )
        sources.forEach { source ->
            val label = when (source.kind) {
                SourceType.YOUTUBE_MUSIC -> "YT Music only"
                SourceType.LOCAL -> "This $deviceWord"
                else -> "Server only"
            }
            FilterChip(
                selected = selected == source.id,
                onClick = { onChange(filters.copy(onlySourceId = source.id)) },
                label = { Text(label) },
                modifier = Modifier.testTag("collection_source_${source.id}").semantics {
                    contentDescription = "Only music from ${source.name}"
                }
            )
        }
    }
}
