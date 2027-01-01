/*
 * NextTemplateScreen - KernelSU Next App Profile Templates sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.viewmodel.TemplateViewModel
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NextTemplateScreen(
    navigator: DestinationsNavigator,
    editorResult: Boolean?,
    onEditorResultHandled: () -> Unit,
) {
    val viewModel = viewModel<TemplateViewModel>()
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val border = rememberNextBorder()

    val bottomBarScrollState = LocalScrollState.current
    val bottomBarScrollConnection = if (bottomBarScrollState != null) {
        rememberScrollConnection(
            isScrollingDown = bottomBarScrollState.isScrollingDown,
            scrollOffset = bottomBarScrollState.scrollOffset,
            previousScrollOffset = bottomBarScrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    LaunchedEffect(Unit) {
        if (viewModel.templateList.isEmpty()) {
            viewModel.fetchTemplates()
        }
    }

    val isTabActive = LocalNavigationTabActive.current
    LaunchedEffect(editorResult, isTabActive) {
        if (isTabActive && editorResult != null) {
            if (editorResult) {
                scope.launch { viewModel.fetchTemplates() }
            }
            onEditorResultHandled()
        }
    }

    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val showToast = fun(msg: String) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                var showDropdown by remember { mutableStateOf(false) }
                NextTopBar(
                    title = stringResource(R.string.settings_profile_template),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(
                            onClick = {
                                navigator.navigate(
                                    TemplateEditorScreenDestination(
                                        TemplateViewModel.TemplateInfo(),
                                        false
                                    )
                                )
                            }
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = stringResource(id = R.string.app_profile_template_create)
                            )
                        }

                        IconButton(onClick = { showDropdown = true }) {
                            Icon(
                                imageVector = Icons.Filled.ImportExport,
                                contentDescription = stringResource(id = R.string.app_profile_import_export)
                            )

                            DropdownMenu(
                                expanded = showDropdown,
                                onDismissRequest = { showDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.app_profile_import_from_clipboard)) },
                                    onClick = {
                                        showDropdown = false
                                        scope.launch {
                                            clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text?.toString()?.let {
                                                if (it.isEmpty()) {
                                                    showToast(context.getString(R.string.app_profile_template_import_empty))
                                                    return@let
                                                }
                                                viewModel.importTemplates(
                                                    it,
                                                    {
                                                        showToast(context.getString(R.string.app_profile_template_import_success))
                                                        viewModel.fetchTemplates(false)
                                                    },
                                                    showToast
                                                )
                                            }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.app_profile_export_to_clipboard)) },
                                    onClick = {
                                        showDropdown = false
                                        scope.launch {
                                            viewModel.exportTemplates(
                                                {
                                                    showToast(context.getString(R.string.app_profile_template_export_empty))
                                                },
                                                {
                                                    scope.launch {
                                                        clipboard.setClipEntry(
                                                            ClipEntry(ClipData.newPlainText("template", it))
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { innerPadding ->
            ExpressivePullToRefreshBox(
                modifier = Modifier.padding(innerPadding),
                isRefreshing = viewModel.isRefreshing,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch { viewModel.fetchTemplates(true) }
                }
            ) {
                val scrollState = LocalScrollState.current
                val navBarEnabled = LocalNavBarEnabled.current
                val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
                val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    if (isNavBarHidden) 0.dp else 112.dp

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .let { mod ->
                            if (bottomBarScrollConnection != null) {
                                mod
                                    .nestedScroll(bottomBarScrollConnection)
                                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                            } else {
                                mod.nestedScroll(scrollBehavior.nestedScrollConnection)
                            }
                        },
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navBarPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val templates = viewModel.templateList
                    if (templates.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.app_profile_template_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (config.hasCustomBg) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(templates, key = { _, template -> template.id }) { index, app ->
                            NextTemplateItem(
                                navigator = navigator,
                                template = app,
                                shape = stackShape(index, templates.size),
                                config = config,
                                border = border
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextTemplateItem(
    navigator: DestinationsNavigator,
    template: TemplateViewModel.TemplateInfo,
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val containerColor = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        CenteredListItem(
            colors = ListItemDefaults.colors(
                containerColor = containerColor,
                headlineColor = contentTint,
                supportingColor = subTint
            ),
            modifier = Modifier
                .clip(shape)
                .clickable {
                    navigator.navigate(TemplateEditorScreenDestination(template, !template.local))
                },
            headlineContent = {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentTint
                )
            },
            supportingContent = {
                Column {
                    Text(
                        text = "${template.id}${if (template.author.isEmpty()) "" else "@${template.author}"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint
                    )
                    Text(
                        text = template.description,
                        color = subTint
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val secondaryStyle = LabelItemDefaults.style.copy(
                            containerColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        LabelItem(text = "UID: ${template.uid}")
                        LabelItem(text = "GID: ${template.gid}", style = secondaryStyle)
                        LabelItem(text = template.context, style = secondaryStyle)
                        if (template.local) {
                            LabelItem(text = "local", style = secondaryStyle)
                        } else {
                            LabelItem(
                                text = "remote",
                                style = LabelItemDefaults.style.copy(
                                    containerColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                    }
                }
            },
        )
    }
}