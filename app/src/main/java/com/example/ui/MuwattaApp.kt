package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppDestination
import com.example.data.model.FatwaRecord
import com.example.ui.screens.FatwaScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReferencesScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.viewmodel.FatwaViewModel
import com.example.ui.viewmodel.SavedViewModel

private data class NavTab(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navTabs = listOf(
    NavTab(
        destination = AppDestination.FATWA,
        labelRes = R.string.nav_fatwa,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
    ),
    NavTab(
        destination = AppDestination.LIBRARY,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    NavTab(
        destination = AppDestination.REFERENCES,
        labelRes = R.string.nav_references,
        selectedIcon = Icons.Outlined.Balance,
        unselectedIcon = Icons.Outlined.Balance,
    ),
    NavTab(
        destination = AppDestination.SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
    ),
)

@Composable
fun MuwattaApp(
    fatwaViewModel: FatwaViewModel,
    savedViewModel: SavedViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.FATWA) }

    val fatwaState by fatwaViewModel.state.collectAsStateWithLifecycle()
    val snackbarMessage by fatwaViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val savedState by savedViewModel.state.collectAsStateWithLifecycle()
    val selectedSavedFatwa by savedViewModel.selectedFatwa.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            fatwaViewModel.consumeSnackbar()
        }
    }

    val copiedText = stringResource(R.string.copied_snackbar)

    val onCopyFatwa: (FatwaRecord) -> Unit = { record ->
        copyToClipboard(context, record.title, record.toShareableText())
        fatwaViewModel.showMessage(copiedText)
    }

    val onShareFatwa: (FatwaRecord) -> Unit = { record ->
        shareFatwaText(context, record.title, record.toShareableText())
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDestination == tab.destination
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = tab.destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${tab.destination.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDestination == tab.destination
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = tab.destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("rail_${tab.destination.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentDestination) {
                        AppDestination.FATWA -> {
                            FatwaScreen(
                                state = fatwaState,
                                onInputChanged = fatwaViewModel::onInputChanged,
                                onCategorySelected = fatwaViewModel::onCategorySelected,
                                onAnswerModeChanged = fatwaViewModel::onAnswerModeChanged,
                                onClearContext = fatwaViewModel::clearReferenceContext,
                                onNewSession = fatwaViewModel::startNewSession,
                                onSubmitQuestion = { q -> fatwaViewModel.submitQuestion(question = q) },
                                onToggleFavorite = fatwaViewModel::toggleFavorite,
                                onCopy = onCopyFatwa,
                                onShare = onShareFatwa,
                            )
                        }

                        AppDestination.LIBRARY -> {
                            LibraryScreen(
                                onAskWithContext = { question, refContext ->
                                    currentDestination = AppDestination.FATWA
                                    fatwaViewModel.askFromExternalContext(
                                        question = question,
                                        referenceContext = refContext,
                                    )
                                },
                            )
                        }

                        AppDestination.REFERENCES -> {
                            ReferencesScreen(
                                onAskTerm = { question, refContext ->
                                    currentDestination = AppDestination.FATWA
                                    fatwaViewModel.askFromExternalContext(
                                        question = question,
                                        referenceContext = refContext,
                                    )
                                },
                            )
                        }

                        AppDestination.SAVED -> {
                            SavedScreen(
                                state = savedState,
                                selectedFatwa = selectedSavedFatwa,
                                onSelectFatwa = savedViewModel::selectFatwa,
                                onFilterChanged = savedViewModel::setFilter,
                                onSearchChanged = savedViewModel::setSearchQuery,
                                onToggleFavorite = { record ->
                                    savedViewModel.toggleFavorite(record) { id, isFav ->
                                        fatwaViewModel.syncFavoriteState(id, isFav)
                                    }
                                },
                                onDeleteFatwa = { record ->
                                    savedViewModel.deleteFatwa(record.id) { deletedId ->
                                        fatwaViewModel.removeFromThread(deletedId)
                                    }
                                },
                                onClearNonFavorites = savedViewModel::clearNonFavorites,
                                onClearAll = savedViewModel::clearAll,
                                onCopy = onCopyFatwa,
                                onShare = onShareFatwa,
                                onOpenInFatwaTab = { record ->
                                    savedViewModel.selectFatwa(null)
                                    fatwaViewModel.openSavedFatwaInThread(record)
                                    currentDestination = AppDestination.FATWA
                                },
                                onGoToFatwa = { currentDestination = AppDestination.FATWA },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareFatwaText(context: Context, title: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val shareIntent = Intent.createChooser(sendIntent, title)
    context.startActivity(shareIntent)
}
