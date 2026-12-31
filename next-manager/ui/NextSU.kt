/*
 * NextSuperUserScreen - KernelSU Next SuperUser concept integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.component.CenteredListItem
import com.rifsxd.ksunext.ksuApp
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.ExpressivePullToRefreshBox
import com.rifsxd.ksunext.ui.component.LabelItem
import com.rifsxd.ksunext.ui.component.LabelItemDefaults
import com.rifsxd.ksunext.ui.component.stackShape
import com.rifsxd.ksunext.ui.navigation.AppProfileScreenDestination
import com.rifsxd.ksunext.ui.navigation.DestinationsNavigator
import com.rifsxd.ksunext.ui.navigation.LocalNavigationTabActive
import com.rifsxd.ksunext.ui.navigation.SulogScreenDestination
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.viewmodel.SuperUserViewModel
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextSearchTopBar
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSuperUserScreen(
    navigator: DestinationsNavigator,
    viewModel: SuperUserViewModel = viewModel()
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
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

    val isTabActive = LocalNavigationTabActive.current
    LaunchedEffect(navigator, isTabActive) {
        if (isTabActive) {
            viewModel.search = ""
            if (viewModel.appList.isEmpty() && !viewModel.isRefreshing) {
                viewModel.fetchAppList()
            }
        }
    }

    val border = rememberNextBorder()

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextSearchTopBar(
                    title = stringResource(R.string.superuser),
                    searchText = viewModel.search,
                    onSearchTextChange = { viewModel.search = it },
                    onClearClick = { viewModel.search = "" },
                    pillBorder = border,
                    actions = {
                        IconButton(
                            onClick = { navigator.navigate(SulogScreenDestination) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Article,
                                contentDescription = stringResource(R.string.settings_sulog),
                                modifier = Modifier.enjoyIconBrush(border)
                            )
                        }
                    },
                    dropdownContent = {
                        var showDropdown by remember { mutableStateOf(false) }

                        Box {
                            IconButton(
                                onClick = { showDropdown = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(id = R.string.settings),
                                    modifier = Modifier.enjoyIconBrush(border)
                                )
                            }

                            DropdownMenu(
                                expanded = showDropdown,
                                onDismissRequest = { showDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.refresh)) },
                                    onClick = {
                                        scope.launch { viewModel.fetchAppList() }
                                        showDropdown = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (viewModel.showSystemApps) {
                                                stringResource(R.string.hide_system_apps)
                                            } else {
                                                stringResource(R.string.show_system_apps)
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.updateShowSystemApps(!viewModel.showSystemApps)
                                        showDropdown = false
                                    }
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            val haptic = LocalHapticFeedback.current

            ExpressivePullToRefreshBox(
                modifier = Modifier.padding(innerPadding),
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch { viewModel.fetchAppList() }
                },
                isRefreshing = viewModel.isRefreshing
            ) {
                val navBarEnabled = LocalNavBarEnabled.current
                val isNavBarHidden = (bottomBarScrollState?.isScrollingDown?.value ?: false) ||
                    (navBarEnabled?.value == false)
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 12.dp,
                        end = 16.dp,
                        bottom = 16.dp + navBarPadding
                    )
                ) {
                    val apps = viewModel.appList.filter { it.displayIdentifier != ksuApp.packageName }
                    if (apps.isEmpty() && !viewModel.isRefreshing) {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.superuser_empty),
                                    color = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            apps,
                            key = { _, app -> app.displayIdentifier + app.uid }
                        ) { index, app ->
                            NextAppItem(
                                app = app,
                                shape = stackShape(index, apps.size),
                                config = config,
                                border = border
                            ) {
                                navigator.navigate(AppProfileScreenDestination(app))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextAppItem(
    app: SuperUserViewModel.AppInfo,
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?,
    onClickListener: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val developerOptionsEnabled = remember(prefs) {
        prefs.getBoolean("enable_developer_options", false)
    }

    val baseContainer = if (app.allowSu) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val containerColor = if (config.hasCustomBg) {
        baseContainer.copy(alpha = config.surfaceOpacity)
    } else {
        baseContainer
    }
    val headlineColor = when {
        config.hasCustomBg -> Color.White
        app.allowSu -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = when {
        config.hasCustomBg -> Color.White.copy(alpha = 0.78f)
        app.allowSu -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClickListener)
    ) {
        CenteredListItem(
            modifier = Modifier.fillMaxWidth(),
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = headlineColor,
                supportingColor = supportingColor
            ),
            headlineContent = {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = {
                Column {
                    Text(
                        text = app.displayIdentifier,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (app.allowSu) {
                            val rootLabel = if (developerOptionsEnabled) {
                                "ROOT | UID: ${app.uid}"
                            } else {
                                "ROOT"
                            }
                            LabelItem(text = rootLabel)
                        } else if (Natives.uidShouldUmount(app.uid)) {
                            LabelItem(
                                text = "UMOUNT",
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }

                        if (app.hasCustomProfile) {
                            LabelItem(
                                text = "CUSTOM",
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        } else if (!app.allowSu && !Natives.uidShouldUmount(app.uid)) {
                            LabelItem(
                                text = "DEFAULT",
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }
                }
            },
            leadingContent = {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(app.packageInfo)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(4.dp)
                        .width(48.dp)
                        .height(48.dp)
                )
            }
        )
    }
}