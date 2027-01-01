/*
 * NextModuleScreen - KernelSU Next Module concept integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Wysiwyg
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ksuApp
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.ConfirmResult
import com.rifsxd.ksunext.ui.component.ExpressivePullToRefreshBox
import com.rifsxd.ksunext.ui.component.ExpressiveSnackbarHost
import com.rifsxd.ksunext.ui.component.ExpressiveSwitch
import com.rifsxd.ksunext.ui.component.LabelItem
import com.rifsxd.ksunext.ui.component.LabelItemDefaults
import com.rifsxd.ksunext.ui.component.ShortcutDialog
import com.rifsxd.ksunext.ui.component.rememberConfirmDialog
import com.rifsxd.ksunext.ui.component.rememberLoadingDialog
import com.rifsxd.ksunext.ui.component.stackShape
import com.rifsxd.ksunext.ui.navigation.DestinationsNavigator
import com.rifsxd.ksunext.ui.navigation.ExecuteModuleActionScreenDestination
import com.rifsxd.ksunext.ui.navigation.FlashScreenDestination
import com.rifsxd.ksunext.ui.navigation.ModuleRepoScreenDestination
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.DownloadListener
import com.rifsxd.ksunext.ui.util.ZipUtils
import com.rifsxd.ksunext.ui.util.download
import com.rifsxd.ksunext.ui.util.hasMagisk
import com.rifsxd.ksunext.ui.util.module.Shortcut
import com.rifsxd.ksunext.ui.util.moduleWebUiIntent
import com.rifsxd.ksunext.ui.util.reboot
import com.rifsxd.ksunext.ui.util.restoreModule
import com.rifsxd.ksunext.ui.util.toggleModule
import com.rifsxd.ksunext.ui.util.uninstallModule
import com.rifsxd.ksunext.ui.viewmodel.ModuleViewModel
import com.topjohnwu.superuser.io.SuFile
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextSearchTopBar
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextModuleScreen(
    navigator: DestinationsNavigator,
    viewModel: ModuleViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackBarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    LaunchedEffect(Unit) {
        viewModel.sortAToZ = prefs.getBoolean("module_sort_a_to_z", true)
        viewModel.sortZToA = prefs.getBoolean("module_sort_z_to_a", false)
        viewModel.sortSizeLowToHigh = prefs.getBoolean("module_sort_size_low_to_high", false)
        viewModel.sortSizeHighToLow = prefs.getBoolean("module_sort_size_high_to_low", false)
        viewModel.sortEnabledFirst = prefs.getBoolean("module_sort_enabled_first", false)
        viewModel.sortActionFirst = prefs.getBoolean("module_sort_action_first", false)
        viewModel.sortWebUiFirst = prefs.getBoolean("module_sort_webui_first", false)

        if (!viewModel.isRefreshing && (!viewModel.hasLoaded || viewModel.isNeedRefresh)) {
            viewModel.fetchModuleList()
        }
    }

    val hasMagisk by produceState(initialValue = false) {
        value = withContext(Dispatchers.IO) { hasMagisk() }
    }
    val hideInstallButton = hasMagisk

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { viewModel.fetchModuleList() }

    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val data = result.data ?: return@rememberLauncherForActivityResult
        val clipData = data.clipData

        val uris = mutableListOf<Uri>()
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i)?.uri?.let { uris.add(it) }
            }
        } else {
            data.data?.let { uris.add(it) }
        }

        if (uris.isEmpty()) return@rememberLauncherForActivityResult

        if (uris.size == 1 && ZipUtils.isAnyKernel3Zip(context, uris.first())) {
            navigator.navigate(FlashScreenDestination(FlashIt.FlashAnyKernel(uris.first())))
            return@rememberLauncherForActivityResult
        }

        viewModel.updateZipUris(uris)
        navigator.navigate(FlashScreenDestination(FlashIt.FlashModules(uris)))
        viewModel.clearZipUris()
        viewModel.markNeedRefresh()
    }

    val listState = rememberLazyListState()
    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    val border = rememberNextBorder()

    fun applyModuleSort(activeKey: String, newValue: Boolean) {
        viewModel.sortAToZ = activeKey == "module_sort_a_to_z" && newValue
        viewModel.sortZToA = activeKey == "module_sort_z_to_a" && newValue
        viewModel.sortSizeLowToHigh = activeKey == "module_sort_size_low_to_high" && newValue
        viewModel.sortSizeHighToLow = activeKey == "module_sort_size_high_to_low" && newValue
        viewModel.sortEnabledFirst = activeKey == "module_sort_enabled_first" && newValue
        viewModel.sortActionFirst = activeKey == "module_sort_action_first" && newValue
        viewModel.sortWebUiFirst = activeKey == "module_sort_webui_first" && newValue

        prefs.edit {
            putBoolean("module_sort_a_to_z", viewModel.sortAToZ)
            putBoolean("module_sort_z_to_a", viewModel.sortZToA)
            putBoolean("module_sort_size_low_to_high", viewModel.sortSizeLowToHigh)
            putBoolean("module_sort_size_high_to_low", viewModel.sortSizeHighToLow)
            putBoolean("module_sort_enabled_first", viewModel.sortEnabledFirst)
            putBoolean("module_sort_action_first", viewModel.sortActionFirst)
            putBoolean("module_sort_webui_first", viewModel.sortWebUiFirst)
        }
        scope.launch { viewModel.fetchModuleList() }
    }

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextSearchTopBar(
                    title = stringResource(R.string.module),
                    searchText = viewModel.search,
                    onSearchTextChange = { viewModel.search = it },
                    onClearClick = { viewModel.search = "" },
                    pillBorder = border,
                    actions = {
                        IconButton(
                            onClick = { navigator.navigate(ModuleRepoScreenDestination) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cloud,
                                contentDescription = stringResource(id = R.string.module_repo_screen),
                                modifier = Modifier.enjoyIconBrush(border)
                            )
                        }

                        if (!hideInstallButton) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                        type = "application/zip"
                                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                    }
                                    selectZipLauncher.launch(intent)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(id = R.string.module_install),
                                    modifier = Modifier.enjoyIconBrush(border)
                                )
                            }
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
                                val sortOptions = listOf(
                                    Triple("module_sort_a_to_z", R.string.module_sort_a_to_z, viewModel.sortAToZ),
                                    Triple("module_sort_z_to_a", R.string.module_sort_z_to_a, viewModel.sortZToA),
                                    Triple("module_sort_size_low_to_high", R.string.module_size_low_to_high, viewModel.sortSizeLowToHigh),
                                    Triple("module_sort_size_high_to_low", R.string.module_size_high_to_low, viewModel.sortSizeHighToLow),
                                    Triple("module_sort_enabled_first", R.string.module_sort_enabled_first, viewModel.sortEnabledFirst),
                                    Triple("module_sort_action_first", R.string.module_sort_action_first, viewModel.sortActionFirst),
                                    Triple("module_sort_webui_first", R.string.module_sort_webui_first, viewModel.sortWebUiFirst)
                                )
                                sortOptions.forEach { (key, labelRes, checked) ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(labelRes)) },
                                        trailingIcon = {
                                            Checkbox(checked = checked, onCheckedChange = null)
                                        },
                                        onClick = { applyModuleSort(key, !checked) }
                                    )
                                }
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {},
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            snackbarHost = {
                ExpressiveSnackbarHost(
                    hostState = snackBarHost,
                    modifier = Modifier.padding(bottom = navBarPadding)
                )
            }
        ) { innerPadding ->
            when {
                hasMagisk -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.module_magisk_conflict),
                            color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    val bottomBarScrollConnection = if (scrollState != null) {
                        rememberScrollConnection(
                            isScrollingDown = scrollState.isScrollingDown,
                            scrollOffset = scrollState.scrollOffset,
                            previousScrollOffset = scrollState.previousScrollOffset,
                            threshold = 30f
                        )
                    } else null

                    NextModuleList(
                        navigator = navigator,
                        viewModel = viewModel,
                        config = config,
                        border = border,
                        modifier = Modifier.let { mod ->
                            if (bottomBarScrollConnection != null) {
                                mod
                                    .nestedScroll(bottomBarScrollConnection)
                                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                            } else {
                                mod.nestedScroll(scrollBehavior.nestedScrollConnection)
                            }
                        },
                        boxModifier = Modifier.padding(innerPadding),
                        onInstallModule = {
                            navigator.navigate(FlashScreenDestination(FlashIt.FlashModules(listOf(it))))
                        },
                        onClickModule = { id, name, hasWebUi ->
                            if (hasWebUi) {
                                webUILauncher.launch(moduleWebUiIntent(context, id, name))
                            }
                        },
                        context = context,
                        snackBarHost = snackBarHost,
                        listState = listState
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextModuleList(
    navigator: DestinationsNavigator,
    viewModel: ModuleViewModel,
    config: NextVisualConfig,
    border: BorderStroke?,
    modifier: Modifier = Modifier,
    boxModifier: Modifier = Modifier,
    onInstallModule: (Uri) -> Unit,
    onClickModule: (id: String, name: String, hasWebUi: Boolean) -> Unit,
    context: Context,
    snackBarHost: SnackbarHostState,
    listState: LazyListState
) {
    val failedEnable = stringResource(R.string.module_failed_to_enable)
    val failedDisable = stringResource(R.string.module_failed_to_disable)
    val failedUninstall = stringResource(R.string.module_uninstall_failed)
    val successUninstall = stringResource(R.string.module_uninstall_success)
    val rebootStr = stringResource(R.string.reboot)
    val rebootToApply = stringResource(R.string.reboot_to_apply)
    val moduleStr = stringResource(R.string.module)
    val uninstall = stringResource(R.string.uninstall)
    val restore = stringResource(R.string.restore)
    val cancel = stringResource(android.R.string.cancel)
    val moduleUninstallConfirm = stringResource(R.string.module_uninstall_confirm)
    val moduleRestoreConfirm = stringResource(R.string.module_restore_confirm)
    val updateText = stringResource(R.string.module_update)
    val changelogText = stringResource(R.string.module_changelog)
    val downloadingText = stringResource(R.string.module_downloading)
    val startDownloadingText = stringResource(R.string.module_start_downloading)
    val fetchChangeLogFailed = stringResource(R.string.module_changelog_failed)

    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val developerOptionsEnabled = remember(prefs) { prefs.getBoolean("enable_developer_options", false) }
    val softRebootAfterModuleFlash = remember(prefs) { prefs.getBoolean("soft_reboot_after_module_flash", false) }

    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()
    var expandedModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeDownloadId by remember { mutableStateOf<Long?>(null) }

    suspend fun onModuleUpdate(
        module: ModuleViewModel.ModuleInfo,
        changelogUrl: String,
        downloadUrl: String,
        fileName: String
    ) {
        val changelogResult = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                runCatching {
                    ksuApp.okhttpClient.newCall(
                        okhttp3.Request.Builder().url(changelogUrl).build()
                    ).execute().body!!.string()
                }
            }
        }

        val showToast: suspend (String) -> Unit = { msg ->
            withContext(Dispatchers.Main) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val changelog = changelogResult.getOrElse {
            showToast(fetchChangeLogFailed.format(it.message))
            return
        }.ifBlank {
            showToast(fetchChangeLogFailed.format(module.name))
            return
        }

        val confirmResult = confirmDialog.awaitConfirm(
            changelogText,
            content = changelog,
            markdown = true,
            confirm = updateText
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        showToast(startDownloadingText.format(module.name))

        val downloading = downloadingText.format(module.name)
        withContext(Dispatchers.IO) {
            download(
                context,
                downloadUrl,
                fileName,
                downloading,
                onDownloading = {
                    launch(Dispatchers.Main) {
                        Toast.makeText(context, downloading, Toast.LENGTH_SHORT).show()
                    }
                },
                onDownloadStarted = { activeDownloadId = it }
            )
        }
    }

    suspend fun onModuleUninstall(module: ModuleViewModel.ModuleInfo) {
        val confirmResult = confirmDialog.awaitConfirm(
            moduleStr,
            content = moduleUninstallConfirm.format(module.name),
            confirm = uninstall,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        val success = withContext(Dispatchers.IO) { uninstallModule(module.id) }
        if (success) viewModel.fetchModuleList()

        val message = if (success) successUninstall.format(module.name) else failedUninstall.format(module.name)
        val result = snackBarHost.showSnackbar(
            message = message,
            actionLabel = if (success) rebootStr else null,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            reboot(if (softRebootAfterModuleFlash) "soft-reboot" else "")
        }
    }

    suspend fun onModuleRestore(module: ModuleViewModel.ModuleInfo) {
        val confirmResult = confirmDialog.awaitConfirm(
            moduleStr,
            content = moduleRestoreConfirm.format(module.name),
            confirm = restore,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        val success = withContext(Dispatchers.IO) { restoreModule(module.id) }
        if (success) viewModel.fetchModuleList()
    }

    val haptic = LocalHapticFeedback.current
    ExpressivePullToRefreshBox(
        modifier = boxModifier,
        isRefreshing = viewModel.isRefreshing,
        onRefresh = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.fetchModuleList()
        }
    ) {
        val scrollState = LocalScrollState.current
        val navBarEnabled = LocalNavBarEnabled.current
        val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            if (isNavBarHidden) 0.dp else 112.dp

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 12.dp,
                end = 16.dp,
                bottom = 16.dp + navBarPadding
            )
        ) {
            when {
                viewModel.moduleList.isEmpty() && viewModel.hasLoaded && !viewModel.isRefreshing -> {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.module_empty),
                                color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    val modules = viewModel.moduleList
                    itemsIndexed(modules) { index, module ->
                        val scope = rememberCoroutineScope()
                        val updatedModule by produceState(key1 = module.id, initialValue = Triple("", "", "")) {
                            value = withContext(Dispatchers.IO) {
                                viewModel.checkUpdate(module)
                            }
                        }

                        NextModuleItem(
                            navigator = navigator,
                            module = module,
                            viewModel = viewModel,
                            shape = stackShape(index, modules.size),
                            config = config,
                            border = border,
                            updateUrl = updatedModule.first,
                            onUninstall = { scope.launch { onModuleUninstall(module) } },
                            onRestore = { scope.launch { onModuleRestore(module) } },
                            onCheckChanged = {
                                scope.launch {
                                    val success = withContext(Dispatchers.IO) {
                                        toggleModule(module.id, !module.enabled)
                                    }
                                    if (success) {
                                        viewModel.fetchModuleList()
                                        val result = snackBarHost.showSnackbar(
                                            message = rebootToApply,
                                            actionLabel = rebootStr,
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            reboot(if (softRebootAfterModuleFlash) "soft-reboot" else "")
                                        }
                                    } else {
                                        val message = if (module.enabled) failedDisable else failedEnable
                                        snackBarHost.showSnackbar(message.format(module.name))
                                    }
                                }
                            },
                            onUpdate = {
                                scope.launch {
                                    onModuleUpdate(
                                        module,
                                        updatedModule.third,
                                        updatedModule.first,
                                        "${module.name}-${updatedModule.second}.zip"
                                    )
                                    viewModel.markNeedRefresh()
                                }
                            },
                            onClick = { onClickModule(it.id, it.name, it.hasWebUi) },
                            expanded = if (developerOptionsEnabled) true else expandedModuleId == module.id,
                            onExpandToggle = {
                                if (!developerOptionsEnabled) {
                                    expandedModuleId = if (expandedModuleId == module.id) null else module.id
                                }
                            }
                        )
                    }
                }
            }
        }

        DownloadListener(
            context,
            downloadId = activeDownloadId,
            onFailure = { activeDownloadId = null },
            onDownloaded = {
                activeDownloadId = null
                onInstallModule(it)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextModuleItem(
    navigator: DestinationsNavigator,
    module: ModuleViewModel.ModuleInfo,
    viewModel: ModuleViewModel = viewModel(),
    updateUrl: String,
    config: NextVisualConfig,
    border: BorderStroke?,
    onUninstall: (ModuleViewModel.ModuleInfo) -> Unit,
    onRestore: (ModuleViewModel.ModuleInfo) -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onUpdate: (ModuleViewModel.ModuleInfo) -> Unit,
    onClick: (ModuleViewModel.ModuleInfo) -> Unit,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    shape: Shape = stackShape(isFirst = true, isLast = true)
) {
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var shortcutType by remember { mutableStateOf("") }
    var dialogInitialIcon by remember { mutableStateOf<String?>(null) }

    fun normalizeIconPath(p: String?): String? {
        if (p.isNullOrBlank()) return null
        try {
            val candidate = "/data/adb/modules/${module.id}/$p"
            if (SuFile(candidate).exists()) return "su://$candidate"
        } catch (_: Exception) {
        }
        if (p.startsWith("/")) {
            try {
                if (SuFile(p).exists()) return "su://$p"
            } catch (_: Exception) {
            }
            return "file://$p"
        }
        return p
    }

    val context = LocalContext.current

    if (showShortcutDialog) {
        ShortcutDialog(
            initialName = module.name,
            initialIconUri = dialogInitialIcon,
            onDismiss = { showShortcutDialog = false },
            onConfirm = { name, iconUri ->
                showShortcutDialog = false
                if (shortcutType == "action") {
                    Shortcut.createModuleActionShortcut(context, module.id, name, iconUri)
                } else if (shortcutType == "webui") {
                    Shortcut.createModuleWebUiShortcut(context, module.id, name, iconUri)
                }
            }
        )
    }

    if ((module.hasWebUi || module.hasActionScript) && showMenu) {
        Dialog(onDismissRequest = { showMenu = false }) {
            val dialogBg = if (config.hasCustomBg) {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity.coerceAtLeast(0.88f))
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Card(
                modifier = Modifier.fillMaxWidth(0.95f),
                shape = MaterialTheme.shapes.extraLarge,
                border = border,
                colors = CardDefaults.cardColors(
                    containerColor = dialogBg,
                    contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
                )
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = stringResource(R.string.module_shortcut),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (module.hasWebUi) {
                            FilledTonalButton(
                                modifier = Modifier.fillMaxWidth(),
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    showMenu = false
                                    shortcutType = "webui"
                                    dialogInitialIcon = normalizeIconPath(module.webUiIconPath)
                                    showShortcutDialog = true
                                },
                                contentPadding = ButtonDefaults.TextButtonContentPadding
                            ) {
                                Icon(
                                    modifier = Modifier.size(20.dp),
                                    imageVector = Icons.AutoMirrored.Outlined.Wysiwyg,
                                    contentDescription = null
                                )
                                Text(
                                    modifier = Modifier.padding(start = 8.dp),
                                    text = stringResource(R.string.create_webui_shortcut),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (module.hasActionScript) {
                            FilledTonalButton(
                                modifier = Modifier.fillMaxWidth(),
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    showMenu = false
                                    shortcutType = "action"
                                    dialogInitialIcon = normalizeIconPath(module.actionIconPath)
                                    showShortcutDialog = true
                                },
                                contentPadding = ButtonDefaults.TextButtonContentPadding
                            ) {
                                Icon(
                                    modifier = Modifier.size(20.dp),
                                    imageVector = Icons.Outlined.Terminal,
                                    contentDescription = null
                                )
                                Text(
                                    modifier = Modifier.padding(start = 8.dp),
                                    text = stringResource(R.string.create_action_shortcut),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showMenu = false },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = ButtonDefaults.TextButtonContentPadding
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                }
            }
        }
    }

    val filterZygiskModules = Natives.isZygiskEnabled() || !module.zygiskRequired
    val isActive = module.enabled && !module.update && !module.remove && filterZygiskModules
    val rawCardColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val cardColor = if (config.hasCustomBg) rawCardColor.copy(alpha = config.surfaceOpacity) else rawCardColor
    val contentColor = if (config.hasCustomBg) Color.White else contentColorFor(rawCardColor)

    val accentColor = if (isActive) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val accentChipStyle = LabelItemDefaults.style.copy(
        containerColor = accentColor,
        contentColor = contentColorFor(accentColor)
    )
    val tonalButtonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = accentColor,
        contentColor = contentColorFor(accentColor)
    )

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = cardColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onExpandToggle,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
            val useBanner = remember(prefs) { prefs.getBoolean("use_banner", true) }
            val developerOptionsEnabled = remember(prefs) { prefs.getBoolean("enable_developer_options", false) }
            val textDecoration = if (!module.remove) null else TextDecoration.LineThrough

            if (useBanner && module.banner.isNotEmpty()) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (module.banner.startsWith("http", true)) {
                        AsyncImage(
                            model = module.banner,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.18f
                        )
                    } else {
                        val bannerData by produceState<ByteArray?>(initialValue = null, module.id, module.banner) {
                            value = withContext(Dispatchers.IO) {
                                listOf("modules", "modules_update").firstNotNullOfOrNull { dir ->
                                    runCatching {
                                        SuFile("/data/adb/$dir/${module.id}/${module.banner}")
                                            .newInputStream().use { it.readBytes() }
                                    }.getOrNull()
                                }
                            }
                        }
                        if (bannerData != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(bannerData).build(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = 0.18f
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        rawCardColor.copy(alpha = 0.0f),
                                        rawCardColor.copy(alpha = if (config.hasCustomBg) config.surfaceOpacity else 0.8f)
                                    )
                                )
                            )
                    )
                }
            }

            Column {
                val interactionSource = remember { MutableInteractionSource() }

                Column(modifier = Modifier.padding(22.dp, 18.dp, 22.dp, 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val moduleVersion = stringResource(id = R.string.module_version)
                        val moduleAuthor = stringResource(id = R.string.module_author)
                        val moduleId = stringResource(id = R.string.module_id)
                        val moduleVersionCode = stringResource(id = R.string.module_version_code)
                        val moduleUpdateJson = stringResource(id = R.string.module_update_json)
                        val moduleUpdateJsonEmpty = stringResource(id = R.string.module_update_json_empty)

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = module.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = textDecoration
                            )
                            Text(
                                text = "$moduleVersion: ${module.version}",
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = textDecoration
                            )
                            Text(
                                text = "$moduleAuthor: ${module.author}",
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = textDecoration
                            )

                            if (developerOptionsEnabled) {
                                Text(
                                    text = "$moduleId: ${module.id}",
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = textDecoration
                                )
                                Text(
                                    text = "$moduleVersionCode: ${module.versionCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = textDecoration
                                )
                                Text(
                                    text = if (module.updateJson.isNotEmpty()) {
                                        "$moduleUpdateJson: ${module.updateJson}"
                                    } else {
                                        "$moduleUpdateJson: $moduleUpdateJsonEmpty"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = textDecoration
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        ExpressiveSwitch(
                            enabled = !module.update && !module.remove,
                            checked = module.enabled,
                            onCheckedChange = onCheckChanged,
                            interactionSource = if (!module.hasWebUi) interactionSource else null
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = module.description,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 3,
                        textDecoration = textDecoration
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LabelItem(text = formatSize(module.size))
                        if (module.remove) {
                            LabelItem(
                                text = stringResource(R.string.uninstalled),
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                        }
                        if (!Natives.isZygiskEnabled() && module.zygiskRequired && !module.remove) {
                            LabelItem(
                                text = stringResource(R.string.zygisk_required),
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                        }
                        if (module.isMetaModule && !module.remove) {
                            LabelItem(text = stringResource(R.string.meta_module), style = accentChipStyle)
                        }
                        if (module.isZygisk && !module.remove) {
                            LabelItem(text = stringResource(R.string.zygisk), style = accentChipStyle)
                        }
                        module.preinitWarning()?.let {
                            LabelItem(
                                text = stringResource(it),
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                        }
                        if (module.enabled && !module.remove) {
                            if (module.hasWebUi && filterZygiskModules) {
                                LabelItem(text = stringResource(R.string.webui), style = accentChipStyle)
                            }
                            if (module.hasActionScript && filterZygiskModules) {
                                LabelItem(text = stringResource(R.string.action), style = accentChipStyle)
                            }
                        }
                        if (updateUrl.isNotEmpty() && !module.remove && !module.update) {
                            LabelItem(
                                text = stringResource(R.string.module_update_available),
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                        if (!module.remove && module.update) {
                            LabelItem(
                                text = stringResource(R.string.module_updated),
                                style = LabelItemDefaults.style.copy(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    if (expanded) Spacer(modifier = Modifier.height(10.dp))

                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn() + expandVertically(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (module.hasActionScript) {
                                FilledTonalButton(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes(),
                                    colors = tonalButtonColors,
                                    enabled = !module.remove && module.enabled && filterZygiskModules,
                                    onClick = {
                                        navigator.navigate(ExecuteModuleActionScreenDestination(module.id))
                                        viewModel.markNeedRefresh()
                                    },
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .enjoyIconBrush(border),
                                        imageVector = Icons.Outlined.Terminal,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.action)
                                    )
                                }
                            }

                            if (module.hasWebUi) {
                                FilledTonalButton(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes(),
                                    colors = tonalButtonColors,
                                    enabled = !module.remove && module.enabled && filterZygiskModules,
                                    onClick = { onClick(module) },
                                    interactionSource = interactionSource,
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .enjoyIconBrush(border),
                                        imageVector = Icons.AutoMirrored.Outlined.Wysiwyg,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.open)
                                    )
                                }
                            }

                            if (module.donate.isNotEmpty()) {
                                val donateUrl = module.donate
                                val ctx = LocalContext.current
                                FilledTonalButton(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes(),
                                    colors = tonalButtonColors,
                                    enabled = !module.remove && module.enabled && filterZygiskModules,
                                    onClick = {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, donateUrl.toUri()))
                                        } catch (_: Exception) {
                                            Toast.makeText(
                                                ctx,
                                                ctx.getString(R.string.module_invalid_donate_url),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .enjoyIconBrush(border),
                                        imageVector = Icons.Outlined.AttachMoney,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.donate)
                                    )
                                }
                            }

                            if (updateUrl.isNotEmpty() && !module.remove && !module.update) {
                                Button(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    enabled = !module.remove,
                                    onClick = { onUpdate(module) },
                                    shapes = ButtonDefaults.shapes(shape = ButtonDefaults.textShape),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    ),
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.module_update)
                                    )
                                }
                            }

                            if (module.remove) {
                                FilledTonalButton(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes(),
                                    colors = tonalButtonColors,
                                    onClick = { onRestore(module) },
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .enjoyIconBrush(border),
                                        imageVector = Icons.Outlined.Restore,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.restore)
                                    )
                                }
                            } else {
                                FilledTonalButton(
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    enabled = true,
                                    onClick = { onUninstall(module) },
                                    contentPadding = ButtonDefaults.TextButtonContentPadding
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null
                                    )
                                    Text(
                                        modifier = Modifier.padding(start = 7.dp),
                                        text = stringResource(R.string.uninstall)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}