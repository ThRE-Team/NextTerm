/*
 * NextSettingScreen - KernelSU Next Settings concept integrated with EnjoyTheme
 * Place in: term-repo/next-manager/ui/NextSettingsScreen.kt
 */
package com.rifsxd.ksunext.ui.screen

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.system.OsConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Fence
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.RemoveModerator
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import com.rifsxd.ksunext.BuildConfig
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.component.CenteredListItem
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.AboutDialog
import com.rifsxd.ksunext.ui.component.DialogHandle
import com.rifsxd.ksunext.ui.component.ExpressiveSnackbarHost
import com.rifsxd.ksunext.ui.component.ExpressiveSwitch
import com.rifsxd.ksunext.ui.component.LoadingDialogHandle
import com.rifsxd.ksunext.ui.component.SwitchItem
import com.rifsxd.ksunext.ui.component.rememberCustomDialog
import com.rifsxd.ksunext.ui.component.rememberLoadingDialog
import com.rifsxd.ksunext.ui.component.stackShape
import com.rifsxd.ksunext.ui.navigation.AppProfileTemplateScreenDestination
import com.rifsxd.ksunext.ui.navigation.BackupRestoreScreenDestination
import com.rifsxd.ksunext.ui.navigation.CustomizationScreenDestination
import com.rifsxd.ksunext.ui.navigation.DestinationsNavigator
import com.rifsxd.ksunext.ui.navigation.DeveloperScreenDestination
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.util.execKsud
import com.rifsxd.ksunext.ui.util.getBugreportFile
import com.rifsxd.ksunext.ui.util.getBugreportFileUnrooted
import com.rifsxd.ksunext.ui.util.getCurrentKmi
import com.rifsxd.ksunext.ui.util.getFeaturePersistValue
import com.rifsxd.ksunext.ui.util.getFeatureStatus
import com.rifsxd.ksunext.ui.util.getFeatureValue
import com.rifsxd.ksunext.getKernelVersion
import com.rifsxd.ksunext.ui.util.getSelinuxEnforce
import com.rifsxd.ksunext.ui.util.getSuSFS
import com.rifsxd.ksunext.ui.util.getSusfsAutoLoadEnabled
import com.rifsxd.ksunext.ui.util.isSusfsGuardLkmLoaded
import com.rifsxd.ksunext.ui.util.loadSusfsGuardLkm
import com.rifsxd.ksunext.ui.util.rootAvailable
import com.rifsxd.ksunext.ui.util.setSelinuxEnforce
import com.rifsxd.ksunext.ui.util.setSusfsAutoLoadEnabled
import com.rifsxd.ksunext.ui.util.unloadSusfsGuardLkm
import com.topjohnwu.superuser.ShellUtils
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextIconColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val NextSettingsGroupTopShape = stackShape(isFirst = true)
private val NextSettingsGroupMiddleShape = stackShape()
private val NextSettingsGroupBottomShape = stackShape(isLast = true)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSettingScreen(navigator: DestinationsNavigator) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val snackBarHost = remember { SnackbarHostState() }

    val isManager = Natives.isManager
    val ksuVersion = if (isManager) Natives.version else null

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    val bottomBarScrollConnection = if (scrollState != null) {
        rememberScrollConnection(
            isScrollingDown = scrollState.isScrollingDown,
            scrollOffset = scrollState.scrollOffset,
            previousScrollOffset = scrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    val aboutDialog = rememberCustomDialog { AboutDialog(it) }
    val loadingDialog = rememberLoadingDialog()

    var isUnrooted by remember { mutableStateOf(!rootAvailable()) }
    LaunchedEffect(Unit) { isUnrooted = !rootAvailable() }

    val exportBugreportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            loadingDialog.show()
            context.contentResolver.openOutputStream(uri)?.use { output ->
                val bugReport = if (isUnrooted) getBugreportFileUnrooted(context) else getBugreportFile(context)
                bugReport.inputStream().use { it.copyTo(output) }
            }
            loadingDialog.hide()
            snackBarHost.showSnackbar(context.getString(R.string.log_saved))
        }
    }

    var suCompatStatus by rememberSaveable { mutableStateOf("") }
    var kernelUmountStatus by rememberSaveable { mutableStateOf("") }
    var adbRootStatus by rememberSaveable { mutableStateOf("") }
    var shellSuAdbOnlyStatus by rememberSaveable { mutableStateOf("") }
    var isShellSuAdbOnlyEnabled by rememberSaveable { mutableStateOf(false) }
    var selinuxHideStatus by rememberSaveable { mutableStateOf("") }
    var sulogStatus by rememberSaveable { mutableStateOf("") }
    var isSulogEnabled by rememberSaveable { mutableStateOf(false) }
    var avcSpoofStatus by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        suCompatStatus = getFeatureStatus("su_compat")
        kernelUmountStatus = getFeatureStatus("kernel_umount")
        sulogStatus = getFeatureStatus("sulog")
        isSulogEnabled = if (sulogStatus == "forced") {
            getFeatureValue("sulog") == 1L
        } else {
            getFeaturePersistValue("sulog") == 1L
        }
        adbRootStatus = getFeatureStatus("adb_root")
        shellSuAdbOnlyStatus = getFeatureStatus("shell_su_adb_only")
        isShellSuAdbOnlyEnabled = if (shellSuAdbOnlyStatus == "forced") {
            getFeatureValue("shell_su_adb_only") == 1L
        } else {
            getFeaturePersistValue("shell_su_adb_only") == 1L
        }
        selinuxHideStatus = getFeatureStatus("selinux_hide")
        avcSpoofStatus = getFeatureStatus("avc_spoof")
    }

    val border = rememberNextBorder()

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.settings),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = {
                ExpressiveSnackbarHost(
                    hostState = snackBarHost,
                    modifier = Modifier.padding(bottom = navBarPadding)
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .let { mod ->
                        if (bottomBarScrollConnection != null) {
                            mod
                                .nestedScroll(bottomBarScrollConnection)
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            mod.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp)
                    .padding(bottom = navBarPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (ksuVersion != null) {
                    NextKernelFeaturesCard(
                        suCompatStatus = suCompatStatus,
                        kernelUmountStatus = kernelUmountStatus,
                        sulogStatusParam = sulogStatus,
                        isSulogEnabled = isSulogEnabled,
                        onSulogEnabledChange = { isSulogEnabled = it },
                        adbRootStatus = adbRootStatus,
                        shellSuAdbOnlyStatusParam = shellSuAdbOnlyStatus,
                        isShellSuAdbOnlyEnabled = isShellSuAdbOnlyEnabled,
                        onShellSuAdbOnlyEnabledChange = { isShellSuAdbOnlyEnabled = it },
                        selinuxHideStatus = selinuxHideStatus,
                        avcSpoofStatus = avcSpoofStatus,
                        scope = scope,
                        config = config,
                        border = border
                    )
                    NextSecurityCard(
                        navigator = navigator,
                        loadingDialog = loadingDialog,
                        config = config,
                        border = border
                    )
                }

                NextAppSettingsCard(
                    navigator = navigator,
                    prefs = prefs,
                    aboutDialog = aboutDialog,
                    exportBugreportLauncher = exportBugreportLauncher,
                    loadingDialog = loadingDialog,
                    scope = scope,
                    context = context,
                    isUnrooted = isUnrooted,
                    config = config,
                    border = border
                )

                Spacer(Modifier)
            }
        }
    }
}

@Composable
private fun NextSectionTitle(title: String, config: NextVisualConfig) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (config.hasCustomBg) Color.White.copy(alpha = 0.9f) else rememberNextIconColor(),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun NextSettingRowSurface(
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseColor = if (highlighted) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val containerColor = if (config.hasCustomBg) baseColor.copy(alpha = config.surfaceOpacity) else baseColor
    val contentColor = when {
        config.hasCustomBg -> Color.White
        highlighted -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        content = content
    )
}

@Composable
private fun NextSettingSwitchRow(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?,
    onCheckedChange: (Boolean) -> Unit
) {
    val contentColor = when {
        config.hasCustomBg -> Color.White
        checked -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = when {
        config.hasCustomBg -> Color.White.copy(alpha = 0.78f)
        checked -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconTint = if (config.hasCustomBg) Color.White else rememberNextIconColor()

    NextSettingRowSurface(
        shape = shape,
        config = config,
        border = border,
        highlighted = checked
    ) {
        CenteredListItem(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange
                ),
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = contentColor,
                supportingColor = supportingColor
            ),
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.enjoyIconBrush(border)
                )
            },
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = summary?.let { { Text(it) } },
            trailingContent = {
                ExpressiveSwitch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = onCheckedChange
                )
            }
        )
    }
}

@Composable
private fun NextSettingActionRow(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?,
    onClick: () -> Unit
) {
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = if (config.hasCustomBg) Color.White else rememberNextIconColor()

    NextSettingRowSurface(shape = shape, config = config, border = border) {
        CenteredListItem(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clickable(enabled = enabled, onClick = onClick),
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = contentColor,
                supportingColor = supportingColor
            ),
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.enjoyIconBrush(border)
                )
            },
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = summary?.let { { Text(it) } }
        )
    }
}

@Composable
private fun featureStatusSummary(status: String, defaultRes: Int): String = when (status) {
    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
    else -> stringResource(id = defaultRes)
}

@Composable
private fun NextKernelFeaturesCard(
    suCompatStatus: String,
    kernelUmountStatus: String,
    sulogStatusParam: String,
    isSulogEnabled: Boolean,
    onSulogEnabledChange: (Boolean) -> Unit,
    adbRootStatus: String,
    shellSuAdbOnlyStatusParam: String,
    isShellSuAdbOnlyEnabled: Boolean,
    onShellSuAdbOnlyEnabledChange: (Boolean) -> Unit,
    selinuxHideStatus: String,
    avcSpoofStatus: String,
    scope: CoroutineScope,
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NextSectionTitle(stringResource(R.string.settings_kernel_features), config)

        var umountChecked by rememberSaveable { mutableStateOf(Natives.isDefaultUmountModules()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.FolderDelete,
            title = stringResource(R.string.settings_umount_modules_default),
            summary = stringResource(R.string.settings_umount_modules_default_summary),
            checked = umountChecked,
            shape = NextSettingsGroupTopShape,
            config = config,
            border = border
        ) {
            if (Natives.setDefaultUmountModules(it)) umountChecked = it
        }

        var isSuEnabled by rememberSaveable { mutableStateOf(Natives.isSuEnabled()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.RemoveModerator,
            title = stringResource(R.string.settings_enable_su),
            summary = featureStatusSummary(suCompatStatus, R.string.settings_enable_su_summary),
            checked = isSuEnabled,
            enabled = suCompatStatus == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            if (Natives.setSuEnabled(checked)) {
                execKsud("feature save", true)
                prefs.edit { putInt("su_compat_mode", if (checked) 0 else 2) }
                isSuEnabled = checked
            }
        }

        var isKernelUmountEnabled by rememberSaveable { mutableStateOf(Natives.isKernelUmountEnabled()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.RemoveCircle,
            title = stringResource(id = R.string.settings_enable_kernel_umount),
            summary = featureStatusSummary(kernelUmountStatus, R.string.settings_enable_kernel_umount_summary),
            checked = isKernelUmountEnabled,
            enabled = kernelUmountStatus == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            if (Natives.setKernelUmountEnabled(checked)) {
                execKsud("feature save", true)
                prefs.edit { putInt("kernel_umount_mode", if (checked) 0 else 2) }
                isKernelUmountEnabled = checked
            }
        }

        NextSettingSwitchRow(
            icon = Icons.AutoMirrored.Filled.Article,
            title = stringResource(id = R.string.settings_sulog),
            summary = featureStatusSummary(sulogStatusParam, R.string.settings_sulog_summary),
            checked = isSulogEnabled,
            enabled = sulogStatusParam == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            if (execKsud("feature set sulog ${if (checked) 1 else 0}", true)) {
                execKsud("feature save", true)
                onSulogEnabledChange(checked)
            }
        }

        var isAdbRootEnabled by rememberSaveable { mutableStateOf(Natives.isAdbRootEnabled()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.Usb,
            title = stringResource(id = R.string.settings_adb_root),
            summary = featureStatusSummary(adbRootStatus, R.string.settings_adb_root_summary),
            checked = isAdbRootEnabled,
            enabled = adbRootStatus == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            if (Natives.setAdbRootEnabled(checked)) {
                execKsud("feature save", true)
                prefs.edit { putInt("adb_root_mode", if (checked) 0 else 2) }
                ShellUtils.fastCmd("setprop ctl.restart adbd")
                isAdbRootEnabled = checked
            }
        }

        NextSettingSwitchRow(
            icon = Icons.Filled.VerifiedUser,
            title = stringResource(id = R.string.settings_shell_su_adb_only),
            summary = featureStatusSummary(shellSuAdbOnlyStatusParam, R.string.settings_shell_su_adb_only_summary),
            checked = isShellSuAdbOnlyEnabled,
            enabled = shellSuAdbOnlyStatusParam == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            if (execKsud("feature set shell_su_adb_only ${if (checked) 1 else 0}", true)) {
                execKsud("feature save", true)
                onShellSuAdbOnlyEnabledChange(checked)
            }
        }

        var isSelinuxHideEnabled by rememberSaveable { mutableStateOf(Natives.isSelinuxHideEnabled()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.Policy,
            title = stringResource(id = R.string.settings_selinux_hide),
            summary = featureStatusSummary(selinuxHideStatus, R.string.settings_selinux_hide_summary),
            checked = isSelinuxHideEnabled,
            enabled = selinuxHideStatus == "supported",
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border
        ) { checked ->
            scope.launch(Dispatchers.IO) {
                val status = Natives.setSelinuxHideEnabled(checked)
                execKsud("feature save", true)
                prefs.edit { putInt("selinux_hide_mode", if (checked) 0 else 2) }
                isSelinuxHideEnabled = checked
                when (status) {
                    0 -> Unit
                    -OsConstants.EAGAIN -> withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            R.string.settings_selinux_hide_reboot_required,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    else -> withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_selinux_hide_failed, status),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        var isAvcSpoofEnabled by rememberSaveable { mutableStateOf(Natives.isAvcSpoofEnabled()) }
        NextSettingSwitchRow(
            icon = Icons.Filled.Shield,
            title = stringResource(id = R.string.settings_enable_avc_spoof),
            summary = featureStatusSummary(avcSpoofStatus, R.string.settings_enable_avc_spoof_summary),
            checked = isAvcSpoofEnabled,
            enabled = avcSpoofStatus == "supported",
            shape = NextSettingsGroupBottomShape,
            config = config,
            border = border
        ) { checked ->
            if (Natives.setAvcSpoofEnabled(checked)) {
                execKsud("feature save", true)
                prefs.edit { putInt("avc_spoof_mode", if (checked) 0 else 2) }
                isAvcSpoofEnabled = checked
            }
        }
    }
}

@Composable
private fun NextSecurityCard(
    navigator: DestinationsNavigator,
    loadingDialog: LoadingDialogHandle,
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGkiKernel = remember { getKernelVersion().isGKI() }
    var isSelinuxPermissive by remember { mutableStateOf(getSelinuxEnforce() == false) }
    var susfsAlreadySupported by remember { mutableStateOf(false) }
    var susfsGuardLkmLoaded by remember { mutableStateOf(false) }
    var susfsLoadInProgress by remember { mutableStateOf(false) }
    var showSusfsLoadSheet by remember { mutableStateOf(false) }
    var autoLoadSusfs by rememberSaveable { mutableStateOf(false) }
    var autoLoadStateLoaded by remember { mutableStateOf(false) }
    var autoLoadUpdating by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        autoLoadSusfs = runCatching { getSusfsAutoLoadEnabled() }.getOrDefault(false)
        autoLoadStateLoaded = true
    }
    LaunchedEffect(isGkiKernel) {
        if (isGkiKernel) {
            val state = withContext(Dispatchers.IO) {
                val supported = runCatching { getSuSFS().trim() == "Supported" }.getOrDefault(false)
                val lkmLoaded = runCatching { isSusfsGuardLkmLoaded() }.getOrDefault(false)
                supported to lkmLoaded
            }
            susfsAlreadySupported = state.first
            susfsGuardLkmLoaded = state.second
        }
    }

    val persistAutoLoad: (Boolean, String?) -> Unit = { enabled, kmi ->
        if (!autoLoadUpdating) {
            autoLoadUpdating = true
            scope.launch {
                val updated = withContext(Dispatchers.IO) {
                    runCatching { setSusfsAutoLoadEnabled(enabled, kmi) }.getOrDefault(false)
                }
                autoLoadUpdating = false
                if (updated) {
                    autoLoadSusfs = enabled
                    Toast.makeText(
                        context,
                        if (enabled) R.string.susfs_auto_load_enabled else R.string.susfs_auto_load_disabled,
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(context, R.string.susfs_auto_load_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val selectAutoLoadKmiDialog = rememberSelectKmiDialog { selectedKmi ->
        if (selectedKmi != null) persistAutoLoad(true, selectedKmi)
    }
    val onAutoLoadChanged: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            autoLoadUpdating = true
            scope.launch {
                val detectedKmi = withContext(Dispatchers.IO) {
                    runCatching { getCurrentKmi().trim() }
                        .getOrNull()
                        ?.takeIf { it.matches(Regex("[A-Za-z0-9._-]+")) }
                }
                autoLoadUpdating = false
                if (detectedKmi == null) {
                    showSusfsLoadSheet = false
                    selectAutoLoadKmiDialog.show()
                } else {
                    persistAutoLoad(true, detectedKmi)
                }
            }
        } else {
            persistAutoLoad(false, null)
        }
    }

    val startSusfsLoad: (String?) -> Unit = { selectedKmi ->
        susfsLoadInProgress = true
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { loadSusfsGuardLkm(selectedKmi) }.getOrDefault(false)
            }
            susfsLoadInProgress = false
            if (loaded) {
                susfsAlreadySupported = true
                susfsGuardLkmLoaded = true
            }
            showSusfsLoadSheet = false
            Toast.makeText(
                context,
                if (loaded) R.string.susfs_load_success else R.string.susfs_load_failed,
                Toast.LENGTH_LONG
            ).show()
        }
    }
    val selectSusfsKmiDialog = rememberSelectKmiDialog { selectedKmi ->
        selectedKmi?.let(startSusfsLoad)
    }
    val unloadSusfs: () -> Unit = {
        if (!susfsLoadInProgress) {
            susfsLoadInProgress = true
            scope.launch {
                val unloaded = withContext(Dispatchers.IO) {
                    runCatching { unloadSusfsGuardLkm() }.getOrDefault(false)
                }
                susfsLoadInProgress = false
                if (unloaded) {
                    susfsGuardLkmLoaded = false
                    susfsAlreadySupported = withContext(Dispatchers.IO) {
                        runCatching { getSuSFS().trim() == "Supported" }.getOrDefault(false)
                    }
                }
                showSusfsLoadSheet = false
                Toast.makeText(
                    context,
                    if (unloaded) R.string.susfs_unload_success else R.string.susfs_unload_failed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NextSectionTitle(stringResource(R.string.settings_system_management), config)

        NextSettingSwitchRow(
            icon = Icons.Filled.Security,
            title = stringResource(R.string.set_selinux),
            summary = stringResource(R.string.set_selinux_summary),
            checked = isSelinuxPermissive,
            shape = NextSettingsGroupTopShape,
            config = config,
            border = border
        ) { checked ->
            val shouldEnforce = !checked
            if (setSelinuxEnforce(shouldEnforce)) isSelinuxPermissive = !shouldEnforce
        }

        if (isGkiKernel) {
            NextSettingActionRow(
                icon = Icons.Filled.Memory,
                title = stringResource(R.string.susfs_load_action),
                summary = stringResource(R.string.susfs_load_summary),
                enabled = !susfsLoadInProgress,
                shape = NextSettingsGroupMiddleShape,
                config = config,
                border = border,
                onClick = { showSusfsLoadSheet = true }
            )
        }

        NextSettingActionRow(
            icon = Icons.Filled.Fence,
            title = stringResource(R.string.settings_profile_template),
            summary = stringResource(R.string.settings_profile_template_summary),
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border,
            onClick = { navigator.navigate(AppProfileTemplateScreenDestination) }
        )

        NextSettingActionRow(
            icon = Icons.Filled.Backup,
            title = stringResource(R.string.backup_restore),
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border,
            onClick = { navigator.navigate(BackupRestoreScreenDestination) }
        )

        val showUninstall = Natives.isLkmMode && !Natives.isLateLoadMode
        NextSettingActionRow(
            icon = Icons.Filled.DeveloperBoard,
            title = stringResource(R.string.developer),
            shape = if (showUninstall) NextSettingsGroupMiddleShape else NextSettingsGroupBottomShape,
            config = config,
            border = border,
            onClick = { navigator.navigate(DeveloperScreenDestination) }
        )

        if (showUninstall) {
            NextSettingRowSurface(
                shape = NextSettingsGroupBottomShape,
                config = config,
                border = border
            ) {
                UninstallItem(
                    navigator = navigator,
                    withLoading = { loadingDialog.withLoading(it) },
                    modifier = Modifier.fillMaxWidth().clip(NextSettingsGroupBottomShape)
                )
            }
        }
    }

    if (showSusfsLoadSheet) {
        NextSusfsLoadBottomSheet(
            loading = susfsLoadInProgress,
            susfsAlreadySupported = susfsAlreadySupported,
            autoLoadEnabled = autoLoadSusfs,
            autoLoadUpdating = autoLoadUpdating || !autoLoadStateLoaded,
            onAutoLoadChanged = onAutoLoadChanged,
            onDismiss = { showSusfsLoadSheet = false },
            onLoad = {
                if (susfsLoadInProgress) return@NextSusfsLoadBottomSheet
                susfsLoadInProgress = true
                scope.launch {
                    val kmi = runCatching { getCurrentKmi().trim() }.getOrDefault("")
                    if (kmi.isBlank()) {
                        susfsLoadInProgress = false
                        selectSusfsKmiDialog.show()
                    } else {
                        startSusfsLoad(null)
                    }
                }
            },
            onUnload = unloadSusfs,
            susfsGuardLkmLoaded = susfsGuardLkmLoaded
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextSusfsLoadBottomSheet(
    loading: Boolean,
    susfsAlreadySupported: Boolean,
    autoLoadEnabled: Boolean,
    autoLoadUpdating: Boolean,
    onAutoLoadChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onLoad: () -> Unit,
    onUnload: () -> Unit,
    susfsGuardLkmLoaded: Boolean
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.susfs_load_action),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.susfs_load_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchItem(
                title = stringResource(R.string.susfs_auto_load),
                summary = stringResource(R.string.susfs_auto_load_summary),
                checked = autoLoadEnabled,
                enabled = !autoLoadUpdating,
                modifier = Modifier.fillMaxWidth(),
                onCheckedChange = onAutoLoadChanged
            )
            Button(
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (susfsAlreadySupported && !susfsGuardLkmLoaded) 0.55f else 1f),
                enabled = !loading && (susfsGuardLkmLoaded || !susfsAlreadySupported),
                onClick = if (susfsGuardLkmLoaded) onUnload else onLoad
            ) {
                Text(
                    stringResource(
                        when {
                            loading && susfsGuardLkmLoaded -> R.string.susfs_unload_in_progress
                            loading -> R.string.susfs_load_in_progress
                            susfsGuardLkmLoaded -> R.string.susfs_unload_button
                            susfsAlreadySupported -> R.string.susfs_builtin_loaded
                            else -> R.string.susfs_load_button
                        }
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextAppSettingsCard(
    navigator: DestinationsNavigator,
    prefs: SharedPreferences,
    aboutDialog: DialogHandle,
    exportBugreportLauncher: ActivityResultLauncher<String>,
    loadingDialog: LoadingDialogHandle,
    scope: CoroutineScope,
    context: Context,
    isUnrooted: Boolean,
    config: NextVisualConfig,
    border: BorderStroke?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NextSectionTitle(stringResource(R.string.settings_manager), config)

        var checkUpdate by rememberSaveable { mutableStateOf(prefs.getBoolean("check_update", true)) }
        NextSettingSwitchRow(
            icon = Icons.Filled.Update,
            title = stringResource(R.string.settings_check_update),
            summary = stringResource(R.string.settings_check_update_summary),
            checked = checkUpdate,
            shape = NextSettingsGroupTopShape,
            config = config,
            border = border
        ) {
            prefs.edit { putBoolean("check_update", it) }
            checkUpdate = it
        }

        var requireBiometric by rememberSaveable { mutableStateOf(prefs.getBoolean("enable_biometric_lock", false)) }
        var appLockTimeout by rememberSaveable { mutableStateOf(prefs.getLong("app_lock_timeout", 60000L)) }
        var showTimeoutMenu by remember { mutableStateOf(false) }

        val timeoutOptions = remember {
            listOf(
                0L to R.string.settings_app_lock_timeout_immediate,
                60000L to R.string.settings_app_lock_timeout_1m,
                300000L to R.string.settings_app_lock_timeout_5m
            )
        }
        val timeoutLabel = stringResource(
            timeoutOptions.find { it.first == appLockTimeout }?.second
                ?: R.string.settings_app_lock_timeout_1m
        )

        val onRequireBiometricChange: (Boolean) -> Unit = { newValue ->
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (newValue && !km.isDeviceSecure) {
                Toast.makeText(context, context.getString(R.string.settings_app_lock_no_credential), Toast.LENGTH_SHORT).show()
            } else {
                requireBiometric = newValue
                prefs.edit { putBoolean("enable_biometric_lock", newValue) }
            }
        }

        val lockContentColor = when {
            config.hasCustomBg -> Color.White
            requireBiometric -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
        val lockSupportingColor = when {
            config.hasCustomBg -> Color.White.copy(alpha = 0.78f)
            requireBiometric -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val lockIconTint = if (config.hasCustomBg) Color.White else rememberNextIconColor()

        NextSettingRowSurface(
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border,
            highlighted = requireBiometric
        ) {
            CenteredListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = requireBiometric,
                        role = Role.Switch,
                        onValueChange = onRequireBiometricChange
                    ),
                colors = ListItemDefaults.colors(
                    containerColor = Color.Transparent,
                    headlineColor = lockContentColor,
                    supportingColor = lockSupportingColor
                ),
                leadingContent = {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = lockIconTint,
                        modifier = Modifier.enjoyIconBrush(border)
                    )
                },
                headlineContent = {
                    Text(
                        text = stringResource(R.string.settings_app_lock),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                supportingContent = {
                    Column(modifier = Modifier.animateContentSize()) {
                        Text(stringResource(R.string.settings_app_lock_summary))
                        if (requireBiometric) {
                            Box {
                                FilledTonalButton(
                                    onClick = { showTimeoutMenu = true },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text("${stringResource(R.string.settings_app_lock_timeout)}: $timeoutLabel")
                                }
                                DropdownMenu(
                                    expanded = showTimeoutMenu,
                                    onDismissRequest = { showTimeoutMenu = false }
                                ) {
                                    timeoutOptions.forEach { (time, stringRes) ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(stringRes)) },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = if (appLockTimeout == time) {
                                                        Icons.Filled.RadioButtonChecked
                                                    } else {
                                                        Icons.Filled.RadioButtonUnchecked
                                                    },
                                                    contentDescription = null,
                                                    tint = if (appLockTimeout == time) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            },
                                            onClick = {
                                                appLockTimeout = time
                                                prefs.edit { putLong("app_lock_timeout", time) }
                                                showTimeoutMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                trailingContent = {
                    ExpressiveSwitch(
                        checked = requireBiometric,
                        onCheckedChange = onRequireBiometricChange
                    )
                }
            )
        }

        NextSettingActionRow(
            icon = Icons.Filled.Palette,
            title = stringResource(R.string.customization),
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border,
            onClick = { navigator.navigate(CustomizationScreenDestination) }
        )

        var showBottomsheet by remember { mutableStateOf(false) }
        NextSettingActionRow(
            icon = Icons.Filled.BugReport,
            title = stringResource(if (isUnrooted) R.string.export_log_unrooted else R.string.export_log),
            shape = NextSettingsGroupMiddleShape,
            config = config,
            border = border,
            onClick = { showBottomsheet = true }
        )

        if (showBottomsheet) {
            NextExportLogBottomSheet(
                onDismiss = { showBottomsheet = false },
                onSave = {
                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                    val current = LocalDateTime.now().format(formatter)
                    exportBugreportLauncher.launch("Next_Manager_bugreport_${current}.tar.gz")
                    showBottomsheet = false
                },
                onShare = {
                    scope.launch {
                        val bugreport = loadingDialog.withLoading {
                            withContext(Dispatchers.IO) {
                                if (isUnrooted) getBugreportFileUnrooted(context) else getBugreportFile(context)
                            }
                        }
                        val uri: Uri = FileProvider.getUriForFile(
                            context,
                            "${BuildConfig.APPLICATION_ID}.fileprovider",
                            bugreport
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_STREAM, uri)
                            setDataAndType(uri, "application/gzip")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, context.getString(R.string.send_log))
                        )
                    }
                    showBottomsheet = false
                }
            )
        }

        NextSettingActionRow(
            icon = Icons.Filled.ContactPage,
            title = stringResource(R.string.about),
            shape = NextSettingsGroupBottomShape,
            config = config,
            border = border,
            onClick = { aboutDialog.show() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextExportLogBottomSheet(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier
                .padding(10.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = stringResource(id = R.string.save_log),
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = stringResource(id = R.string.send_log),
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}