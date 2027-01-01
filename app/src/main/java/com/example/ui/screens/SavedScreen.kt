package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FatwaRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FatwaCard
import com.example.ui.components.RulingStrengthBadge
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.formatArabicTimestamp
import com.example.ui.viewmodel.SavedFilter
import com.example.ui.viewmodel.SavedScreenState

@Composable
fun SavedScreen(
    state: SavedScreenState,
    selectedFatwa: FatwaRecord?,
    onSelectFatwa: (FatwaRecord?) -> Unit,
    onFilterChanged: (SavedFilter) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleFavorite: (FatwaRecord) -> Unit,
    onDeleteFatwa: (FatwaRecord) -> Unit,
    onClearNonFavorites: () -> Unit,
    onClearAll: () -> Unit,
    onCopy: (FatwaRecord) -> Unit,
    onShare: (FatwaRecord) -> Unit,
    onOpenInFatwaTab: (FatwaRecord) -> Unit,
    onGoToFatwa: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(text = stringResource(R.string.saved_clear_confirm_title)) },
            text = { Text(text = stringResource(R.string.saved_clear_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearNonFavorites()
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("clear_non_fav_button"),
                ) {
                    Text(text = stringResource(R.string.saved_clear_non_fav))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onClearAll()
                            showClearDialog = false
                        },
                        modifier = Modifier.testTag("clear_all_confirm_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.saved_clear_everything),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = { showClearDialog = false }) {
                        Text(text = stringResource(R.string.saved_cancel))
                    }
                }
            },
        )
    }

    if (selectedFatwa != null) {
        BackHandler { onSelectFatwa(null) }
        Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSelectFatwa(null) },
                    modifier = Modifier.testTag("saved_detail_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                Text(
                    text = selectedFatwa.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "saved_detail_card") {
                    FatwaCard(
                        record = selectedFatwa,
                        onToggleFavorite = onToggleFavorite,
                        onCopy = onCopy,
                        onShare = onShare,
                        onDelete = { record ->
                            onDeleteFatwa(record)
                            onSelectFatwa(null)
                        },
                    )
                }
                item(key = "saved_detail_continue") {
                    Button(
                        onClick = { onOpenInFatwaTab(selectedFatwa) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_research_button"),
                    ) {
                        Text(text = "متابعة البحث حول هذه المسألة")
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "saved_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.saved_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.saved_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.totalCount > 0) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("saved_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.saved_clear_all),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "saved_meta_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.saved_offline_badge)} • ${state.totalCount} فتاوى (${state.favoriteCount} في المفضلة)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item(key = "saved_search") {
                SearchFieldBar(
                    query = state.searchQuery,
                    onQueryChange = onSearchChanged,
                    placeholder = stringResource(R.string.saved_search_hint),
                    testTag = "saved_search_input",
                )
            }

            item(key = "saved_filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SavedFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { onFilterChanged(filter) },
                            label = {
                                Text(
                                    text = filter.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("saved_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (state.items.isEmpty()) {
                item(key = "saved_empty") {
                    if (state.filter == SavedFilter.FAVORITES && state.totalCount > 0) {
                        EmptyStateCard(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = stringResource(R.string.saved_empty_fav_title),
                            body = stringResource(R.string.saved_empty_fav_body),
                        )
                    } else {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = stringResource(R.string.saved_empty_title),
                            body = stringResource(R.string.saved_empty_body),
                            actionLabel = stringResource(R.string.saved_go_to_fatwa),
                            onAction = onGoToFatwa,
                        )
                    }
                }
            } else {
                items(
                    items = state.items,
                    key = { it.id },
                ) { item ->
                    SavedHistoryRow(
                        record = item,
                        onClick = { onSelectFatwa(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun SavedHistoryRow(
    record: FatwaRecord,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("saved_item_${record.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RulingStrengthBadge(
                        label = record.rulingStrengthLabel,
                        strength = record.rulingStrength,
                    )
                    Text(
                        text = formatArabicTimestamp(record.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("saved_fav_toggle_${record.id}"),
                ) {
                    Icon(
                        imageVector = if (record.isFavorite) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(
                            if (record.isFavorite) R.string.action_bookmarked else R.string.action_bookmark,
                        ),
                        tint = if (record.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = record.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = record.question,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = record.rulingSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
