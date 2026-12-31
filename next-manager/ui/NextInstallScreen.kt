/*
 * NextInstallScreen - KernelSU Next Install sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextIconColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NextInstallScreen(navigator: DestinationsNavigator) {
    var installMethod by remember { mutableStateOf<InstallMethod?>(null) }
    var lkmSelection by remember { mutableStateOf<LkmSelection>(LkmSelection.KmiNone) }
    var advancedOptionsShown by rememberSaveable { mutableStateOf(false) }
    var allowShell by rememberSaveable { mutableStateOf(false) }
    var enableAdb by rememberSaveable { mutableStateOf(false) }

    val border = rememberNextBorder()
    val iconColor = rememberNextIconColor()

    val onInstall: () -> Unit = {
        installMethod?.let { method ->
            if (Natives.isLateLoadMode && method !is InstallMethod.SelectFile) {
                return@let
            }

            if (method is InstallMethod.AnyKernel) {
                method.uri?.let {
                    navigator.navigate(
                        FlashScreenDestination(FlashIt.FlashAnyKernel(it))
                    )
                }
                return@let
            }

            val flashIt = FlashIt.FlashBoot(
                boot = if (method is InstallMethod.SelectFile) method.uri else null,
                lkm = lkmSelection,
                ota = method is InstallMethod.DirectInstallToInactiveSlot,
                allowShell = allowShell,
                enableAdb = enableAdb
            )
            navigator.navigate(FlashScreenDestination(flashIt))
        }
    }

    val currentKmi by produceState(initialValue = "") {
        value = runCatching { getCurrentKmi().trim() }.getOrDefault("")
    }

    val selectKmiDialog = rememberSelectKmiDialog { kmi ->
        kmi?.let {
            lkmSelection = LkmSelection.KmiString(it)
            onInstall()
        }
    }

    val onClickNext: () -> Unit = {
        when (installMethod) {
            is InstallMethod.AnyKernel -> onInstall()
            else -> {
                if (lkmSelection == LkmSelection.KmiNone && currentKmi.isBlank()) {
                    selectKmiDialog.show()
                } else {
                    onInstall()
                }
            }
        }
    }

    val selectLkmLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                it.data?.data?.let { uri ->
                    lkmSelection = LkmSelection.LkmUri(uri)
                }
            }
        }

    val onLkmUpload = {
        selectLkmLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "application/octet-stream"
        })
    }

    val kernelVersion = getKernelVersion()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val bottomBarScrollState = LocalScrollState.current
    val bottomBarScrollConnection = if (bottomBarScrollState != null) {
        rememberScrollConnection(
            isScrollingDown = bottomBarScrollState.isScrollingDown,
            scrollOffset = bottomBarScrollState.scrollOffset,
            previousScrollOffset = bottomBarScrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    NextBackgroundBox { config ->
        val cardColor = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val headlineColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
        val supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.install),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    actions = if (kernelVersion.isGKI()) {
                        {
                            IconButton(onClick = onLkmUpload) {
                                Icon(
                                    imageVector = Icons.Filled.FileUpload,
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                                )
                            }
                        }
                    } else null,
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .let { modifier ->
                        if (bottomBarScrollConnection != null) {
                            modifier
                                .nestedScroll(bottomBarScrollConnection)
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    }
                    .verticalScroll(rememberScrollState())
            ) {
                NextSelectInstallMethod(
                    selectedMethod = installMethod,
                    config = config,
                    border = border,
                    onFlashModulesRequested = { uri ->
                        navigator.navigate(FlashScreenDestination(FlashIt.FlashModules(listOf(uri))))
                    }
                ) { method ->
                    installMethod = method
                }

                val rotationState by animateFloatAsState(
                    targetValue = if (advancedOptionsShown) 180f else 0f,
                    label = "NextInstallRotation"
                )
                SectionTitle(
                    stringResource(R.string.section_options),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                val advancedShape = stackShape(isFirst = true, isLast = !advancedOptionsShown)
                Card(
                    shape = advancedShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
                        .clip(advancedShape)
                        .clickable { advancedOptionsShown = !advancedOptionsShown }
                ) {
                    CenteredListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.advanced_options),
                                color = headlineColor
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = stringResource(R.string.expand),
                                tint = headlineColor,
                                modifier = Modifier.graphicsLayer { rotationZ = rotationState }
                            )
                        }
                    )
                }

                AnimatedVisibility(
                    visible = advancedOptionsShown,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val switchColors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = headlineColor,
                            supportingColor = supportingColor
                        )
                        Card(
                            shape = stackShape(),
                            border = border,
                            colors = CardDefaults.cardColors(
                                containerColor = if (allowShell) {
                                    if (config.hasCustomBg) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = config.surfaceOpacity)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                } else cardColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SwitchItem(
                                title = stringResource(id = R.string.allow_shell),
                                summary = stringResource(id = R.string.allow_shell_summary),
                                checked = allowShell,
                                shape = stackShape(),
                                colors = switchColors,
                                onCheckedChange = { allowShell = it }
                            )
                        }
                        Card(
                            shape = stackShape(isLast = true),
                            border = border,
                            colors = CardDefaults.cardColors(
                                containerColor = if (enableAdb) {
                                    if (config.hasCustomBg) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = config.surfaceOpacity)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                } else cardColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SwitchItem(
                                title = stringResource(id = R.string.enable_adb),
                                summary = stringResource(id = R.string.enable_adb_summary),
                                checked = enableAdb,
                                shape = stackShape(isLast = true),
                                colors = switchColors,
                                onCheckedChange = { enableAdb = it }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (lkmSelection as? LkmSelection.LkmUri)?.let {
                        Text(
                            text = stringResource(
                                id = R.string.selected_lkm,
                                it.uri.lastPathSegment ?: "(file)"
                            ),
                            color = headlineColor
                        )
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ButtonDefaults.shapes(),
                        enabled = installMethod != null,
                        onClick = { onClickNext() }
                    ) {
                        Text(
                            text = stringResource(id = R.string.install_next),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NextSelectInstallMethod(
    selectedMethod: InstallMethod?,
    config: NextVisualConfig,
    border: BorderStroke?,
    onFlashModulesRequested: (Uri) -> Unit = {},
    onSelected: (InstallMethod) -> Unit = {}
) {
    val context = LocalContext.current
    val rootAvailable = rootAvailable()
    val isAbDevice = produceState(initialValue = false) {
        value = isAbDevice()
    }.value
    val kernelVersion = getKernelVersion()
    val selectFileTip = stringResource(
        id = R.string.select_file_tip,
        if (kernelVersion.isKernel510()) "boot" else "init_boot/vendor_boot"
    )
    val radioOptions = mutableListOf<InstallMethod>()

    radioOptions.add(InstallMethod.SelectFile(summary = selectFileTip))

    if (rootAvailable && !Natives.isLateLoadMode) {
        if (kernelVersion.isGKI()) {
            radioOptions.add(InstallMethod.DirectInstall)
            if (isAbDevice) {
                radioOptions.add(InstallMethod.DirectInstallToInactiveSlot)
            }
        }
        radioOptions.add(InstallMethod.AnyKernel())
    }

    val selectImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                onSelected(InstallMethod.SelectFile(uri, summary = selectFileTip))
            }
        }
    }

    val selectAnyKernelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                if (ZipUtils.isAnyKernel3Zip(context, uri)) {
                    onSelected(InstallMethod.AnyKernel(uri))
                } else {
                    onFlashModulesRequested(uri)
                }
            }
        }
    }

    val confirmDialog = rememberConfirmDialog(
        onConfirm = { onSelected(InstallMethod.DirectInstallToInactiveSlot) },
        onDismiss = null
    )
    val dialogTitle = stringResource(id = android.R.string.dialog_alert_title)
    val dialogContent = stringResource(id = R.string.install_inactive_slot_warning)

    val onClick = { option: InstallMethod ->
        when (option) {
            is InstallMethod.SelectFile -> {
                selectImageLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "application/octet-stream"
                })
            }

            is InstallMethod.AnyKernel -> {
                selectAnyKernelLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "application/zip"
                    putExtra(
                        Intent.EXTRA_MIME_TYPES,
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                    )
                    addCategory(Intent.CATEGORY_OPENABLE)
                })
            }

            is InstallMethod.DirectInstall -> onSelected(option)

            is InstallMethod.DirectInstallToInactiveSlot -> {
                confirmDialog.showConfirm(dialogTitle, dialogContent)
            }
        }
    }

    Column(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 4.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SectionTitle(stringResource(R.string.section_install_method))
        radioOptions.forEachIndexed { index, option ->
            val interactionSource = remember { MutableInteractionSource() }
            val selected = option.javaClass == selectedMethod?.javaClass
            val baseContainer = if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val containerColor by animateColorAsState(
                targetValue = if (config.hasCustomBg) baseContainer.copy(alpha = config.surfaceOpacity) else baseContainer,
                label = "nextInstallMethodColor"
            )
            val titleColor = if (config.hasCustomBg) {
                Color.White
            } else if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val summaryColor = if (config.hasCustomBg) {
                Color.White.copy(alpha = 0.78f)
            } else if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val shape = stackShape(index, radioOptions.size)

            Card(
                shape = shape,
                border = border,
                colors = CardDefaults.cardColors(containerColor = containerColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        onClick = { onClick(option) },
                        role = Role.RadioButton,
                        indication = LocalIndication.current,
                        interactionSource = interactionSource
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            unselectedColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary
                        ),
                        interactionSource = interactionSource
                    )
                    Column(
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        Text(
                            text = stringResource(id = option.label),
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor
                        )
                        option.summary?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = summaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}