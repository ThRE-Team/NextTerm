/*
 * NextSulogScreen - KernelSU Next SU Log sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.screen.sulog.*
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.viewmodel.SulogViewModel
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextSearchTopBar
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextIconColor

@Composable
fun NextSulogScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<SulogViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshLatest()
    }

    val state = SulogScreenState(
        isLoading = uiState.isLoading,
        isRefreshing = uiState.isRefreshing,
        sulogStatus = uiState.sulogStatus,
        isSulogEnabled = uiState.isSulogEnabled,
        searchText = uiState.searchText,
        selectedFilters = uiState.selectedFilters,
        files = uiState.files,
        selectedFilePath = uiState.selectedFilePath,
        entries = uiState.entries,
        visibleEntries = uiState.visibleEntries,
        errorMessage = uiState.errorMessage,
    )
    val haptic = LocalHapticFeedback.current

    val actions = SulogActions(
        onBack = dropUnlessResumed { navigator.popBackStack() },
        onRefresh = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.refreshLatest(refreshing = true)
        },
        onEnableSulog = viewModel::enableSulog,
        onCleanFile = viewModel::cleanFile,
        onSearchTextChange = viewModel::setSearchText,
        onToggleFilter = viewModel::toggleFilter,
        onSelectFile = { viewModel.refresh(it) },
    )

    NextSuLogScreenContent(state, actions)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextSuLogScreenContent(
    state: SulogScreenState,
    actions: SulogActions,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    val bottomBarScrollState = LocalScrollState.current
    val bottomBarScrollConnection = if (bottomBarScrollState != null) {
        rememberScrollConnection(
            isScrollingDown = bottomBarScrollState.isScrollingDown,
            scrollOffset = bottomBarScrollState.scrollOffset,
            previousScrollOffset = bottomBarScrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    var selectedEntry by remember { mutableStateOf<SulogEntry?>(null) }
    var showFileMenu by remember { mutableStateOf(false) }
    val fileSelector = buildSulogFileSelector(state.files, state.selectedFilePath)
    val border = rememberNextBorder()
    val iconColor = rememberNextIconColor()

    if (selectedEntry != null) {
        NextSulogDetailDialog(
            entry = selectedEntry!!,
            onDismiss = { selectedEntry = null },
        )
    }

    NextBackgroundBox { config ->
        val cardColor = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val headlineColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
        val supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                NextSearchTopBar(
                    title = stringResource(R.string.settings_sulog),
                    searchText = state.searchText,
                    onSearchTextChange = actions.onSearchTextChange,
                    onClearClick = { actions.onSearchTextChange("") },
                    pillBorder = border,
                    onBack = actions.onBack,
                    actions = {
                        IconButton(onClick = actions.onCleanFile) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = stringResource(R.string.sulog_clean_title),
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                        }
                    },
                    dropdownContent = {
                        var showFilterMenu by remember { mutableStateOf(false) }

                        IconButton(onClick = { showFilterMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(id = R.string.settings),
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )

                            DropdownMenu(
                                expanded = showFilterMenu,
                                onDismissRequest = { showFilterMenu = false },
                            ) {
                                SulogEventFilter.entries.forEach { filter ->
                                    DropdownMenuItem(
                                        text = { Text(sulogFilterLabel(filter)) },
                                        trailingIcon = {
                                            Checkbox(
                                                checked = filter in state.selectedFilters,
                                                onCheckedChange = null,
                                            )
                                        },
                                        onClick = {
                                            actions.onToggleFilter(filter)
                                        },
                                    )
                                }
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            ExpressivePullToRefreshBox(
                modifier = Modifier.padding(innerPadding),
                onRefresh = actions.onRefresh,
                isRefreshing = state.isLoading || state.isRefreshing
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val scrollState = LocalScrollState.current
                    val navBarEnabled = LocalNavBarEnabled.current
                    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
                    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        if (isNavBarHidden) 0.dp else 112.dp

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .let { modifier ->
                                if (bottomBarScrollConnection != null) {
                                    modifier
                                        .nestedScroll(bottomBarScrollConnection)
                                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                                } else {
                                    modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = 16.dp + navBarPadding
                        )
                    ) {
                        item {
                            NextSulogStatusSection(state, actions, config, border)
                        }

                        if (state.files.isNotEmpty()) {
                            item {
                                val selectorShape = stackShape(isFirst = true, isLast = true)
                                Card(
                                    shape = selectorShape,
                                    border = border,
                                    colors = CardDefaults.cardColors(containerColor = cardColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(selectorShape)
                                        .clickable { showFileMenu = true }
                                ) {
                                    CenteredListItem(
                                        modifier = Modifier.fillMaxWidth(),
                                        headlineContent = {
                                            Text(
                                                text = stringResource(R.string.sulog_log_files),
                                                color = headlineColor
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                text = fileSelector.items.getOrNull(fileSelector.selectedIndex) ?: "",
                                                color = supportingColor
                                            )
                                        },
                                        leadingContent = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.List,
                                                contentDescription = null,
                                                tint = iconColor,
                                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                                            )
                                        },
                                        trailingContent = {
                                            Box {
                                                Icon(
                                                    imageVector = Icons.Filled.ArrowDropDown,
                                                    contentDescription = null,
                                                    tint = headlineColor
                                                )
                                                DropdownMenu(
                                                    expanded = showFileMenu,
                                                    onDismissRequest = { showFileMenu = false }
                                                ) {
                                                    state.files.forEachIndexed { index, file ->
                                                        DropdownMenuItem(
                                                            text = { Text(fileSelector.items[index]) },
                                                            onClick = {
                                                                actions.onSelectFile(file.path)
                                                                showFileMenu = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        if (!state.isLoading || state.visibleEntries.isNotEmpty() || state.errorMessage != null) {
                            nextSulogEntriesSection(
                                entries = state.visibleEntries,
                                errorMessage = state.errorMessage,
                                config = config,
                                border = border,
                                onEntryClick = { selectedEntry = it },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.nextSulogEntriesSection(
    entries: List<SulogEntry>,
    errorMessage: String?,
    config: NextVisualConfig,
    border: BorderStroke?,
    onEntryClick: (SulogEntry) -> Unit,
) {
    val textColor = if (config.hasCustomBg) Color.White else Color.Unspecified
    val subTextColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else Color.Unspecified

    when {
        errorMessage != null -> item {
            NextSulogMessageCard(
                modifier = Modifier.fillParentMaxSize(),
                title = stringResource(R.string.sulog_failed_to_load),
                summary = errorMessage,
                config = config,
            )
        }

        entries.isEmpty() -> item {
            NextSulogMessageCard(
                modifier = Modifier.fillParentMaxSize(),
                title = stringResource(R.string.sulog_no_log_entries),
                config = config,
            )
        }

        else -> {
            itemsIndexed(entries, key = { index, entry -> "$index-${entry.key}" }) { index, entry ->
                val shape = stackShape(index, entries.size)
                val containerColor = if (config.hasCustomBg) {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val headlineColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
                val supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

                Card(
                    shape = shape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable { onEntryClick(entry) },
                ) {
                    CenteredListItem(
                        modifier = Modifier.fillMaxWidth(),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text(
                                text = sulogEntryTitle(entry),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = headlineColor,
                            )
                        },
                        supportingContent = {
                            Column {
                                sulogEntryDescription(entry)?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = supportingColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        entry.timestampText?.let {
                                            LabelItem(
                                                text = it,
                                                style = LabelItemDefaults.style.copy(
                                                    containerColor = if (config.hasCustomBg) {
                                                        Color.White.copy(alpha = 0.14f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    contentColor = if (config.hasCustomBg) {
                                                        Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            )
                                        }
                                        sulogEntryStatus(entry)?.let { status ->
                                            val isSuccess = status == "Success"
                                            LabelItem(
                                                text = status,
                                                style = LabelItemDefaults.style.copy(
                                                    containerColor = if (isSuccess) {
                                                        if (config.hasCustomBg) {
                                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                                        } else {
                                                            MaterialTheme.colorScheme.tertiaryContainer
                                                        }
                                                    } else {
                                                        if (config.hasCustomBg) {
                                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                                                        } else {
                                                            MaterialTheme.colorScheme.errorContainer
                                                        }
                                                    },
                                                    contentColor = if (isSuccess) {
                                                        if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
                                                    } else {
                                                        if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onErrorContainer
                                                    },
                                                )
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        sulogEntrySummaryTags(entry).forEach { tag ->
                                            LabelItem(
                                                text = tag,
                                                style = LabelItemDefaults.style.copy(
                                                    containerColor = if (config.hasCustomBg) {
                                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    },
                                                    contentColor = if (config.hasCustomBg) {
                                                        Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    },
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextSulogStatusSection(
    state: SulogScreenState,
    actions: SulogActions,
    config: NextVisualConfig,
    border: BorderStroke?,
) {
    when (state.sulogStatus) {
        "unsupported" -> {
            NextSulogWarningCard(
                text = stringResource(R.string.sulog_unsupported_title),
                config = config,
                border = border,
            )
        }

        "managed" -> {
            NextSulogWarningCard(
                text = stringResource(R.string.feature_status_managed_summary),
                config = config,
                border = border,
            )
        }

        "supported" -> if (!state.isSulogEnabled) {
            NextSulogWarningCard(
                text = stringResource(R.string.sulog_disabled_title),
                config = config,
                border = border,
                action = {
                    Button(
                        onClick = actions.onEnableSulog,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(stringResource(R.string.sulog_enable_action))
                    }
                },
            )
        }

        else -> Unit
    }
}

@Composable
private fun NextSulogMessageCard(
    modifier: Modifier,
    title: String,
    summary: String? = null,
    config: NextVisualConfig,
) {
    val color = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = color)
            if (summary != null) {
                Text(
                    summary,
                    color = color,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NextSulogWarningCard(
    text: String,
    config: NextVisualConfig,
    border: BorderStroke?,
    action: (@Composable () -> Unit)? = null,
) {
    val containerColor = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onErrorContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = MaterialTheme.shapes.extraLarge,
        border = border,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                color = contentColor
            )
            action?.invoke()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextSulogDetailDialog(
    entry: SulogEntry,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sulogEntryTitle(entry)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = sulogEntryDetailText(entry),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.TextButtonContentPadding
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
    )
}