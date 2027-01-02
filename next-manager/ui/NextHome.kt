/*
 * NextHomeScreen - KernelSU Next Home concept integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.system.Os
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalAmoledModeEnabled
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.LabelItem
import com.rifsxd.ksunext.ui.component.LabelItemDefaults
import com.rifsxd.ksunext.ui.component.rememberConfirmDialog
import com.rifsxd.ksunext.ui.component.stackShape
import com.rifsxd.ksunext.ui.navigation.DestinationsNavigator
import com.rifsxd.ksunext.ui.navigation.InstallScreenDestination
import com.rifsxd.ksunext.ui.navigation.LocalNavigationTabActive
import com.rifsxd.ksunext.ui.navigation.ModuleScreenDestination
import com.rifsxd.ksunext.ui.navigation.SettingScreenDestination
import com.rifsxd.ksunext.ui.navigation.SuperUserScreenDestination
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.KernelVersion
import com.rifsxd.ksunext.ui.theme.ThemeSettings
import com.rifsxd.ksunext.ui.util.checkNewVersion
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.getKernelVersion
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.util.getMetaModule
import com.rifsxd.ksunext.ui.util.getModuleCount
import com.rifsxd.ksunext.ui.util.getSELinuxStatus
import com.rifsxd.ksunext.ui.util.getSuSFS
import com.rifsxd.ksunext.ui.util.getSuSFSVariant
import com.rifsxd.ksunext.ui.util.getSuSFSVersion
import com.rifsxd.ksunext.ui.util.getSuperuserCount
import com.rifsxd.ksunext.ui.util.isSuCompatDisabled
import com.rifsxd.ksunext.ui.util.module.LatestVersionInfo
import com.rifsxd.ksunext.ui.util.restartActivity
import com.rifsxd.ksunext.ui.util.rootAvailable
import com.rifsxd.ksunext.ui.viewmodel.ModuleViewModel
import id.thre.ui.FELogoDual
import id.thre.ui.EnjoyThemeBridge
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextHomeTopBar
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextCornerRadius
import id.thre.ui.rememberNextIconColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextHomeScreen(navigator: DestinationsNavigator) {
    val kernelVersion = getKernelVersion()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    val isManager = Natives.isManager
    val fullFeatured = Natives.isFullFeatured()
    val ksuVersion = if (isManager) Natives.version else null
    val ksuVersionTag = if (isManager) Natives.getVersionTag() else null
    val kernelUAPIVersion = if (isManager) Natives.kernelUAPIVersion else null
    val managerUAPIVersion = Natives.managerUAPIVersion

    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val developerOptionsEnabled = remember(prefs) {
        prefs.getBoolean("enable_developer_options", false)
    }

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val amoledMode = LocalAmoledModeEnabled.current
    val bridgeContext = LocalContext.current
    DisposableEffect(amoledMode, bridgeContext) {
        EnjoyThemeBridge.onAmoledChanged = { amoledMode?.value = it }
        EnjoyThemeBridge.onUiScaleChanged = { ThemeSettings.updateUiScale(bridgeContext, it) }
        onDispose {
            EnjoyThemeBridge.onAmoledChanged = null
            EnjoyThemeBridge.onUiScaleChanged = null
        }
    }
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

    val border = rememberNextBorder()

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextHomeTopBar(
                    title = stringResource(R.string.aaa_app_name),
                    pillBorder = border,
                    toggleIconColorOnClick = true,
                    scrollBehavior = scrollBehavior,
                    logo = {
                        FELogoDual(
                            modifier = Modifier.size(40.dp),
                            border = border
                        )
                    },
                    actions = {
                        if (navBarEnabled?.value == false) {
                            IconButton(
                                onClick = { navigator.navigate(SettingScreenDestination) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = stringResource(id = R.string.settings),
                                    modifier = Modifier.enjoyIconBrush(border)
                                )
                            }
                        }

                        if (ksuVersion != null) {
                            IconButton(
                                onClick = { navigator.navigate(InstallScreenDestination) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Archive,
                                    contentDescription = stringResource(id = R.string.install),
                                    modifier = Modifier.enjoyIconBrush(border)
                                )
                            }
                        }

                        if (ksuVersion != null) {
                            var showDropdown by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showDropdown = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PowerSettingsNew,
                                        contentDescription = stringResource(id = R.string.reboot),
                                        modifier = Modifier.enjoyIconBrush(border)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showDropdown,
                                    onDismissRequest = { showDropdown = false }
                                ) {
                                    RebootDropdownItem(id = R.string.reboot)
                                    RebootDropdownItem(id = R.string.reboot_userspace, reason = "soft-reboot")

                                    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager?
                                    @Suppress("DEPRECATION")
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                                        RebootDropdownItem(id = R.string.reboot_userspace, reason = "userspace")
                                    }
                                    RebootDropdownItem(id = R.string.reboot_recovery, reason = "recovery")
                                    RebootDropdownItem(id = R.string.reboot_bootloader, reason = "bootloader")
                                    RebootDropdownItem(id = R.string.reboot_download, reason = "download")
                                    RebootDropdownItem(id = R.string.reboot_edl, reason = "edl")
                                }
                            }
                        }
                    }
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
                val lkmMode = ksuVersion?.let { Natives.isLkmMode }

                // Status stack: status card di atas, counter Superuser & Module di bawah.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NextStatusCard(
                        kernelVersionParam = kernelVersion,
                        ksuVersionParam = ksuVersion,
                        uapiVerParam = kernelUAPIVersion,
                        lkmModeParam = lkmMode,
                        ksuVersionTagParam = ksuVersionTag,
                        shape = stackShape(isFirst = true, isLast = !fullFeatured),
                        config = config,
                        border = border,
                        onClickInstall = { navigator.navigate(InstallScreenDestination) },
                        onClickTerminal = {
                            runCatching {
                                val threIntent = Intent().apply {
                                    setClassName(context.packageName, "id.thre.Activity")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(threIntent)
                            }
                        }
                    )

                    if (fullFeatured) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                NextSuperuserCard(
                                    config = config,
                                    border = border,
                                    onClick = { navigator.navigate(SuperUserScreenDestination) }
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                NextModuleCard(
                                    config = config,
                                    border = border,
                                    onClick = { navigator.navigate(ModuleScreenDestination) }
                                )
                            }
                        }
                    }
                }

                val currentVersionCode = getManagerVersion(context).second
                val requiresNewKernel = isManager && kernelUAPIVersion != null && managerUAPIVersion > kernelUAPIVersion
                val requiresNewManager = isManager && kernelUAPIVersion != null && managerUAPIVersion < kernelUAPIVersion
                val canInstallKernelUpdate = lkmMode == true && !Natives.isLateLoadMode

                if (requiresNewKernel) {
                    NextWarningCard(
                        message = stringResource(
                            id = if (canInstallKernelUpdate) R.string.require_kernel_version else R.string.require_kernel_version_gki,
                            kernelUAPIVersion!!,
                            managerUAPIVersion
                        ),
                        config = config,
                        border = border,
                        onClick = if (canInstallKernelUpdate) {
                            { navigator.navigate(InstallScreenDestination) }
                        } else null
                    )
                }

                if (requiresNewManager) {
                    NextWarningCard(
                        message = stringResource(
                            id = R.string.require_manager_version,
                            managerUAPIVersion,
                            kernelUAPIVersion!!
                        ),
                        config = config,
                        border = border
                    )
                }

                val showLkmUpdate = isManager && lkmMode == true && Natives.isLkmBundled &&
                    ksuVersion?.toLong() != currentVersionCode && !requiresNewKernel && !requiresNewManager

                if (showLkmUpdate) {
                    NextWarningCard(
                        message = stringResource(R.string.home_lkm_update_available),
                        baseColor = MaterialTheme.colorScheme.tertiaryContainer,
                        config = config,
                        border = border,
                        onClick = { navigator.navigate(InstallScreenDestination) }
                    )
                }

                if (ksuVersion != null && !rootAvailable()) {
                    NextWarningCard(
                        message = stringResource(id = R.string.grant_root_failed),
                        config = config,
                        border = border,
                        onClick = { restartActivity(context) }
                    )
                }

                val checkUpdate = remember(prefs) {
                    prefs.getBoolean("check_update", true)
                }
                if (checkUpdate) {
                    NextUpdateCard(config = config, border = border)
                }

                NextInfoCard(
                    autoExpand = developerOptionsEnabled,
                    config = config,
                    border = border
                )

                NextIssueReportCard(
                    shape = RoundedCornerShape(rememberNextCornerRadius(28.dp)),
                    config = config,
                    border = border
                )

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private val NextHomeGeminiBlue = Color(0xFF4285F4)
private val NextHomeGeminiPurple = Color(0xFF9B72CB)
private val NextHomeGeminiPink = Color(0xFFD96570)

@Composable
private fun resolveContainerColor(baseColor: Color, config: NextVisualConfig): Color {
    return if (config.hasCustomBg) baseColor.copy(alpha = config.surfaceOpacity) else baseColor
}

@Composable
private fun resolveContentColor(baseColor: Color, config: NextVisualConfig): Color {
    return if (config.hasCustomBg) Color.White else contentColorFor(baseColor)
}

@Composable
private fun resolveSubContentColor(baseColor: Color, config: NextVisualConfig): Color {
    return if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
}

private fun extractDefaultCodename(versionName: String): String {
    val clean = versionName.trim()
    if (clean.isEmpty()) return "Unknown"
    val hashMatch = Regex("""(?:^|[-_.]g?)([0-9a-fA-F]{7,12})$""").find(clean)
    if (hashMatch != null) return hashMatch.groupValues[1].take(7)
    val afterDash = clean.substringAfterLast('-', "").trim().removePrefix("g")
    if (afterDash.isNotEmpty()) return afterDash.take(12)
    return clean.take(12)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun NextStatusCard(
    kernelVersionParam: KernelVersion,
    ksuVersionParam: Int?,
    uapiVerParam: Int? = null,
    lkmModeParam: Boolean?,
    ksuVersionTagParam: String? = null,
    shape: Shape = RoundedCornerShape(rememberNextCornerRadius(28.dp)),
    config: NextVisualConfig,
    border: BorderStroke?,
    onClickInstall: () -> Unit = {},
    onClickTerminal: () -> Unit = {}
) {
    val rawStatusColor = when {
        ksuVersionParam != null -> MaterialTheme.colorScheme.primaryContainer
        kernelVersionParam.isGKI() -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val containerColor = resolveContainerColor(rawStatusColor, config)
    val contentColor = resolveContentColor(rawStatusColor, config)
    val iconBadgeBg = if (config.hasCustomBg) Color.White.copy(alpha = 0.18f) else contentColorFor(rawStatusColor)
    val iconBadgeFg = if (config.hasCustomBg) Color.White else rawStatusColor
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val defaultCodename = remember(context) {
        extractDefaultCodename(getManagerVersion(context).first)
    }
    var customCodename by remember {
        mutableStateOf(prefs.getString("home_codename", "")?.trim().orEmpty())
    }
    val displayedCodename = customCodename.ifBlank { defaultCodename }
    var showCodenameDialog by remember { mutableStateOf(false) }
    var codenameDraft by remember { mutableStateOf("") }

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                if (ksuVersionParam != null) onClickTerminal() else onClickInstall()
            }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            NextGeminiSparkleIcon(
                animate = false,
                alpha = 0.14f,
                modifier = Modifier
                    .size(104.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = (-18).dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                Surface(
                    shape = CircleShape,
                    color = iconBadgeBg,
                    contentColor = iconBadgeFg
                ) {
                    Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                ksuVersionParam != null -> Icons.Filled.Mood
                                kernelVersionParam.isGKI() -> Icons.Filled.AutoFixHigh
                                else -> Icons.Filled.MoodBad
                            },
                            contentDescription = null,
                            modifier = Modifier
                                .size(28.dp)
                                .let { if (config.hasCustomBg) it.enjoyIconBrush(border) else it }
                        )
                    }
                }
                Text(
                    text = stringResource(
                        when {
                            ksuVersionParam != null -> R.string.home_working
                            kernelVersionParam.isGKI() -> R.string.home_not_installed
                            else -> R.string.home_failure
                        }
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                if (ksuVersionParam == null) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                } else {
                    val codenameShape = RoundedCornerShape(
                        if (config.cardCornerDp == 20f) 10.dp else (config.cardCornerDp * 0.5f).dp
                    )
                    Surface(
                        shape = codenameShape,
                        color = if (config.hasCustomBg) {
                            Color.White.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            0.5.dp,
                            NextHomeGeminiPurple.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .clip(codenameShape)
                            .combinedClickable(
                                onClick = onClickTerminal,
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    codenameDraft = displayedCodename
                                    showCodenameDialog = true
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            NextGeminiSparkleIcon(
                                animate = true,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = displayedCodename,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            when {
                ksuVersionParam != null -> {
                    val workingMode = if (lkmModeParam == true || lkmModeParam == false) {
                        val mode = if (lkmModeParam == true) "LKM" else "BUILT-IN"
                        "$mode (" + kernelVersionParam.getKernelType() + ")"
                    } else kernelVersionParam.getKernelType()

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val labelStyle = LabelItemDefaults.style
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val modeBadgeBg = if (config.hasCustomBg) {
                                Color.White.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                            val modeBadgeFg = if (config.hasCustomBg) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            LabelItem(
                                icon = {
                                    Icon(
                                        imageVector = if (Natives.isSafeMode) Icons.Filled.Security else Icons.Filled.VerifiedUser,
                                        tint = modeBadgeFg,
                                        contentDescription = null,
                                        modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                                    )
                                },
                                text = {
                                    Text(
                                        text = workingMode,
                                        style = labelStyle.textStyle.copy(
                                            color = modeBadgeFg
                                        )
                                    )
                                },
                                style = LabelItemDefaults.style.copy(
                                    containerColor = modeBadgeBg
                                )
                            )
                            if (isSuCompatDisabled()) {
                                LabelItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            contentDescription = null
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(R.string.sucompat_disabled),
                                            style = labelStyle.textStyle.copy(
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        )
                                    },
                                    style = LabelItemDefaults.style.copy(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                )
                            }
                            if (Natives.isLateLoadMode) {
                                LabelItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            contentDescription = null
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(R.string.jailbreak_mode),
                                            style = labelStyle.textStyle.copy(
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        )
                                    },
                                    style = LabelItemDefaults.style.copy(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    )
                                )
                            }
                        }

                        val uapiVer = uapiVerParam ?: 0
                        val tag = if (!ksuVersionTagParam.isNullOrEmpty()) ksuVersionTagParam else "v0.0.0"
                        val versionText = stringResource(
                            R.string.home_working_version,
                            tag,
                            "$ksuVersionParam-$uapiVer"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = versionText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (lkmModeParam == true && !Natives.isLkmBundled) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_lkm_custom),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                kernelVersionParam.isGKI() -> {
                    Text(
                        text = stringResource(R.string.home_click_to_install),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                else -> {
                    Text(
                        text = stringResource(R.string.home_failure_tip),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            }
        }
    }

    if (showCodenameDialog) {
        AlertDialog(
            onDismissRequest = { showCodenameDialog = false },
            title = { Text("Rename Codename") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = codenameDraft,
                        onValueChange = { if (it.length <= 24) codenameDraft = it },
                        singleLine = true,
                        placeholder = { Text(defaultCodename) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Default: $defaultCodename",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = codenameDraft.trim()
                        if (cleaned.isEmpty() || cleaned == defaultCodename) {
                            prefs.edit().remove("home_codename").apply()
                            customCodename = ""
                        } else {
                            prefs.edit().putString("home_codename", cleaned).apply()
                            customCodename = cleaned
                        }
                        showCodenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (customCodename.isNotBlank()) {
                        TextButton(
                            onClick = {
                                prefs.edit().remove("home_codename").apply()
                                customCodename = ""
                                showCodenameDialog = false
                            }
                        ) {
                            Text("Reset")
                        }
                    }
                    TextButton(onClick = { showCodenameDialog = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun NextSuperuserCard(
    config: NextVisualConfig,
    border: BorderStroke?,
    onClick: (() -> Unit)? = null
) {
    val count = remember(LocalNavigationTabActive.current) { getSuperuserCount() }
    val outerCorner = if (config.cardCornerDp == 20f) 28.dp else config.cardCornerDp.dp
    val innerCorner = if (config.cardCornerDp == 20f) 8.dp else (outerCorner * 0.25f).coerceAtMost(8.dp)
    val shape = RoundedCornerShape(topStart = innerCorner, bottomStart = outerCorner, topEnd = innerCorner, bottomEnd = innerCorner)
    val baseColor = MaterialTheme.colorScheme.secondaryContainer
    val containerColor = resolveContainerColor(baseColor, config)
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .enjoyIconBrush(border)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            Text(
                text = if (count <= 1) {
                    stringResource(R.string.home_superuser_count_singular)
                } else {
                    stringResource(R.string.home_superuser_count_plural)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun NextModuleCard(
    config: NextVisualConfig,
    border: BorderStroke?,
    onClick: (() -> Unit)? = null
) {
    var count by rememberSaveable { mutableStateOf(0) }
    val isTabActive = LocalNavigationTabActive.current
    LaunchedEffect(isTabActive) {
        count = withContext(Dispatchers.IO) { getModuleCount() }
    }
    val moduleViewModel: ModuleViewModel = viewModel()

    val modules = moduleViewModel.moduleList
    val moduleUpdateCount by produceState(initialValue = 0, modules) {
        value = withContext(Dispatchers.IO) {
            modules.count { module ->
                module.enabled && moduleViewModel.checkUpdate(module).first.isNotEmpty()
            }
        }
    }

    var step by remember { mutableStateOf(0) }
    LaunchedEffect(moduleUpdateCount) {
        if (moduleUpdateCount > 0) {
            step = 1
            delay(1200)
            step = 2
        } else {
            step = 0
        }
    }

    val outerCorner = if (config.cardCornerDp == 20f) 28.dp else config.cardCornerDp.dp
    val innerCorner = if (config.cardCornerDp == 20f) 8.dp else (outerCorner * 0.25f).coerceAtMost(8.dp)
    val shape = RoundedCornerShape(topStart = innerCorner, bottomStart = innerCorner, topEnd = innerCorner, bottomEnd = outerCorner)
    val baseColor = MaterialTheme.colorScheme.secondaryContainer
    val containerColor = resolveContainerColor(baseColor, config)
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Layers,
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .enjoyIconBrush(border)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (moduleUpdateCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(4.dp))
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            slideInHorizontally { -it } + fadeIn() togetherWith
                                slideOutHorizontally { it } + fadeOut()
                        },
                        label = "nextModuleUpdateCount"
                    ) { target ->
                        when (target) {
                            1 -> Text(
                                text = stringResource(id = R.string.home_module_update_available),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            2 -> Text(
                                text = buildAnnotatedString {
                                    append(moduleUpdateCount.toString())
                                    append("*")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Text(
                text = if (count <= 1) {
                    stringResource(R.string.home_module_count_singular)
                } else {
                    stringResource(R.string.home_module_count_plural)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextUpdateCard(
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    var preferSpoofed by remember { mutableStateOf(false) }

    val newVersion by produceState(initialValue = LatestVersionInfo(), key1 = preferSpoofed) {
        value = withContext(Dispatchers.IO) {
            checkNewVersion(preferSpoofed)
        }
    }

    val currentVersionCode = getManagerVersion(context).second
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog
    val newVersionTag = newVersion.versionTag

    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = newVersionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        val baseColor = MaterialTheme.colorScheme.tertiaryContainer
        val containerColor = resolveContainerColor(baseColor, config)
        val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onTertiaryContainer

        val updateCardShape = RoundedCornerShape(rememberNextCornerRadius(28.dp))
        Card(
            shape = updateCardShape,
            border = border,
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(updateCardShape)
                .clickable {
                    if (changelog.isEmpty()) {
                        uriHandler.openUri(newVersionUrl)
                    } else {
                        updateDialog.showConfirm(
                            title = title,
                            content = changelog,
                            markdown = true,
                            confirm = updateText
                        )
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Update,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .padding(end = 20.dp)
                            .enjoyIconBrush(border)
                    )
                    Text(
                        text = if (!newVersionTag.isNullOrEmpty()) {
                            stringResource(id = R.string.new_version_available, newVersionTag, newVersionCode)
                        } else {
                            stringResource(id = R.string.new_version_available, "", newVersionCode)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = contentColor
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(id = R.string.select_build_type),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val buildTypeButtonColors = if (config.hasCustomBg) {
                        ToggleButtonDefaults.toggleButtonColors(
                            containerColor = Color.White.copy(alpha = 0.12f),
                            contentColor = Color.White,
                            checkedContainerColor = Color.White.copy(alpha = 0.28f),
                            checkedContentColor = Color.White
                        )
                    } else {
                        ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            checkedContainerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        ToggleButton(
                            checked = !preferSpoofed,
                            onCheckedChange = { preferSpoofed = false },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton },
                            colors = buildTypeButtonColors,
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(stringResource(id = R.string.main), style = MaterialTheme.typography.labelLarge)
                        }
                        ToggleButton(
                            checked = preferSpoofed,
                            onCheckedChange = { preferSpoofed = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton },
                            colors = buildTypeButtonColors,
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(stringResource(id = R.string.spoofed), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextWarningCard(
    message: String,
    baseColor: Color = MaterialTheme.colorScheme.errorContainer,
    config: NextVisualConfig,
    border: BorderStroke?,
    onClick: (() -> Unit)? = null
) {
    val containerColor = resolveContainerColor(baseColor, config)
    val contentColor = resolveContentColor(baseColor, config)

    Card(
        shape = RoundedCornerShape(rememberNextCornerRadius(28.dp)),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(onClick?.let { Modifier.clickable { it() } } ?: Modifier)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.padding(end = 20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (onClick != null) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

private data class NextInfoSnapshot(
    val managerVersion: Pair<String, Long> = "" to 0L,
    val managerUAPIVersion: Int = 0,
    val managerAppId: Int = 0,
    val hookMode: String? = null,
    val metaModule: String? = null,
    val metaInfo: ModuleViewModel.ModuleInfo? = null,
    val suSFS: String? = null,
    val suSFSVersion: String? = null,
    val suSFSVariant: String? = null,
    val zygiskEnabled: Boolean = false,
    val zygiskInfo: ModuleViewModel.ModuleInfo? = null,
    val unameRelease: String = "",
    val unameMachine: String = "",
    val seccompStatus: String = "Unavailable",
    val selinuxStatusRes: Int = R.string.selinux_status_unknown
)

private fun buildNextInfoSnapshot(
    context: Context,
    ksuVersion: Int?,
    moduleList: List<ModuleViewModel.ModuleInfo>
): NextInfoSnapshot {
    val managerVersion = getManagerVersion(context)
    val managerUAPIVersion = Natives.managerUAPIVersion
    val managerAppId = Natives.getManagerAppid()
    val hookMode = if (ksuVersion == null) null else {
        Natives.getHookMode().takeUnless { it.isNullOrBlank() } ?: "Unavailable"
    }
    val metaModule = if (ksuVersion == null) null else getMetaModule()
    val metaInfo = if (metaModule == null) null else moduleList.firstOrNull { it.isMetaModule }
    val suSFS = if (ksuVersion == null) null else getSuSFS()
    val suSFSVersion = if (suSFS == "Supported" && ksuVersion != null) getSuSFSVersion() else null
    val suSFSVariant = if (suSFS == "Supported" && ksuVersion != null) getSuSFSVariant() else null
    val zygiskEnabled = if (ksuVersion == null) false else Natives.isZygiskEnabled()
    val zygiskInfo = if (!zygiskEnabled) null else moduleList.firstOrNull { it.isZygisk && it.enabled }
    val uname = runCatching { Os.uname() }.getOrNull()
    val statusInt = runCatching { Os.prctl(21, 0, 0, 0, 0) }.getOrDefault(-1)
    val seccompStatus = when (statusInt) {
        -1 -> "Unavailable"
        0 -> "Disabled"
        1 -> "Strict"
        2 -> "Filter"
        else -> "Unknown"
    }

    return NextInfoSnapshot(
        managerVersion = managerVersion,
        managerUAPIVersion = managerUAPIVersion,
        managerAppId = managerAppId,
        hookMode = hookMode,
        metaModule = metaModule,
        metaInfo = metaInfo,
        suSFS = suSFS,
        suSFSVersion = suSFSVersion,
        suSFSVariant = suSFSVariant,
        zygiskEnabled = zygiskEnabled,
        zygiskInfo = zygiskInfo,
        unameRelease = uname?.release.orEmpty(),
        unameMachine = uname?.machine.orEmpty(),
        seccompStatus = seccompStatus,
        selinuxStatusRes = getSELinuxStatus()
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextInfoCard(
    autoExpand: Boolean = false,
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    val isManager = remember { Natives.isManager }
    val ksuVersion = remember(isManager) { if (isManager) Natives.version else null }

    var expanded by rememberSaveable { mutableStateOf(false) }
    val isTabActive = LocalNavigationTabActive.current
    val developerOptionsEnabled = remember(prefs, isTabActive) {
        prefs.getBoolean("enable_developer_options", false)
    }

    LaunchedEffect(autoExpand) {
        if (autoExpand) expanded = true
    }

    val moduleViewModel: ModuleViewModel = viewModel()
    var homeInfo by remember { mutableStateOf(NextInfoSnapshot()) }

    LaunchedEffect(ksuVersion, moduleViewModel.moduleList, isTabActive) {
        homeInfo = withContext(Dispatchers.IO) {
            buildNextInfoSnapshot(context, ksuVersion, moduleViewModel.moduleList)
        }
    }

    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val containerColor = resolveContainerColor(baseColor, config)
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = resolveSubContentColor(baseColor, config)
    val iconTint = rememberNextIconColor()

    Card(
        shape = RoundedCornerShape(rememberNextCornerRadius(28.dp)),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            @Composable
            fun InfoCardItem(label: String, content: String, icon: Any? = null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        when (icon) {
                            is ImageVector -> Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .padding(end = 20.dp)
                                    .enjoyIconBrush(border)
                            )
                            is Painter -> Icon(
                                painter = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .padding(end = 20.dp)
                                    .enjoyIconBrush(border)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = subTint
                        )
                        Text(
                            text = content,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Column {
                InfoCardItem(
                    label = stringResource(R.string.home_manager_version),
                    content = if (developerOptionsEnabled) {
                        "${homeInfo.managerVersion.first} (${homeInfo.managerVersion.second}-${homeInfo.managerUAPIVersion}) | UID: ${homeInfo.managerAppId}"
                    } else {
                        "${homeInfo.managerVersion.first} (${homeInfo.managerVersion.second}-${homeInfo.managerUAPIVersion})"
                    },
                    icon = Icons.Filled.AutoAwesomeMotion
                )

                if (ksuVersion != null) {
                    Spacer(Modifier.height(16.dp))
                    InfoCardItem(
                        label = stringResource(R.string.hook_mode),
                        content = homeInfo.hookMode ?: stringResource(R.string.unavailable),
                        icon = Icons.Filled.Phishing
                    )

                    val metaInfo = homeInfo.metaInfo
                    val metaDetail = if (metaInfo != null) " | ${metaInfo.name} | ${metaInfo.version}" else ""
                    Spacer(Modifier.height(16.dp))
                    InfoCardItem(
                        label = stringResource(R.string.home_metamodule_status),
                        content = when {
                            homeInfo.metaModule == "Installed" && metaInfo != null && !metaInfo.enabled ->
                                stringResource(R.string.disabled) + metaDetail
                            homeInfo.metaModule == "Installed" ->
                                stringResource(R.string.installed) + metaDetail
                            else ->
                                stringResource(R.string.home_not_installed)
                        },
                        icon = Icons.Filled.SettingsSuggest
                    )

                    if (homeInfo.suSFS == "Supported") {
                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_susfs_version),
                            content = "${stringResource(R.string.supported)} | ${homeInfo.suSFSVersion ?: stringResource(R.string.unavailable)} (${homeInfo.suSFSVariant ?: stringResource(R.string.unavailable)})",
                            icon = painterResource(R.drawable.ic_sus)
                        )
                    }

                    if (homeInfo.zygiskEnabled) {
                        Spacer(Modifier.height(16.dp))
                        val zygiskInfo = homeInfo.zygiskInfo
                        val zygiskDetail = if (zygiskInfo != null) " | ${zygiskInfo.name} | ${zygiskInfo.version}" else ""
                        InfoCardItem(
                            label = stringResource(R.string.zygisk_status),
                            content = stringResource(R.string.enabled) + zygiskDetail,
                            icon = Icons.Filled.Vaccines
                        )
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_kernel),
                            content = "${homeInfo.unameRelease} (${homeInfo.unameMachine})",
                            icon = painterResource(R.drawable.ic_linux)
                        )

                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_android),
                            content = "${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT})",
                            icon = Icons.Filled.Android
                        )

                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_abi),
                            content = Build.SUPPORTED_ABIS.joinToString(", "),
                            icon = Icons.Filled.Memory
                        )

                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_selinux_status),
                            content = stringResource(homeInfo.selinuxStatusRes),
                            icon = Icons.Filled.Security
                        )

                        Spacer(Modifier.height(16.dp))
                        InfoCardItem(
                            label = stringResource(R.string.home_seccomp_status),
                            content = homeInfo.seccompStatus,
                            icon = Icons.Filled.LocalPolice
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    val rotationAngle by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "nextHomeInfoExpand"
                    )

                    TextButton(
                        onClick = { expanded = !expanded },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(
                            text = stringResource(if (expanded) R.string.collapse else R.string.expand),
                            color = iconTint
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.graphicsLayer { rotationZ = rotationAngle }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextIssueReportCard(
    shape: Shape = RoundedCornerShape(rememberNextCornerRadius(28.dp)),
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val uriHandler = LocalUriHandler.current
    val githubIssueUrl = stringResource(R.string.aaa_issue_report_github_link)
    val telegramUrl = stringResource(R.string.aaa_issue_report_telegram_link)

    val baseColor = MaterialTheme.colorScheme.secondaryContainer
    val containerColor = resolveContainerColor(baseColor, config)
    val contentColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
    val outlineColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
    val iconTint = rememberNextIconColor()

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = stringResource(R.string.issue_report_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.issue_report_body),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.issue_report_body_2),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(12.dp))
            NextIssueReportLink(
                icon = painterResource(R.drawable.ic_github),
                text = stringResource(R.string.issue_report_github),
                iconTint = iconTint,
                textColor = contentColor,
                hasCustomBg = config.hasCustomBg,
                border = border,
                onClick = { uriHandler.openUri(githubIssueUrl) }
            )
            Spacer(Modifier.height(4.dp))
            NextIssueReportLink(
                icon = painterResource(R.drawable.ic_telegram),
                text = stringResource(R.string.issue_report_telegram),
                iconTint = iconTint,
                textColor = contentColor,
                hasCustomBg = config.hasCustomBg,
                border = border,
                onClick = { uriHandler.openUri(telegramUrl) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextIssueReportLink(
    icon: Painter,
    text: String,
    iconTint: Color,
    textColor: Color,
    hasCustomBg: Boolean,
    border: BorderStroke?,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .heightIn(min = 48.dp),
        shapes = ButtonDefaults.shapes(),
        colors = if (hasCustomBg) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.White.copy(alpha = 0.14f),
                contentColor = textColor
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        }
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(24.dp)
                .enjoyIconBrush(border)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor
        )
    }
}

@Composable
private fun NextGeminiSparkleIcon(
    modifier: Modifier = Modifier,
    animate: Boolean = false,
    alpha: Float = 1f
) {
    val rotationAngle = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "geminiSparkleTransition")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "geminiSparkleRotation"
        )
        angle
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(cx, cy) * 0.92f

        val gradient = Brush.linearGradient(
            colors = listOf(
                NextHomeGeminiBlue.copy(alpha = alpha),
                NextHomeGeminiPurple.copy(alpha = alpha),
                NextHomeGeminiPink.copy(alpha = alpha)
            ),
            start = Offset.Zero,
            end = Offset(w, h)
        )

        val starPath = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx, cy, cx + r, cy)
            quadraticTo(cx, cy, cx, cy + r)
            quadraticTo(cx, cy, cx - r, cy)
            quadraticTo(cx, cy, cx, cy - r)
            close()
        }

        rotate(degrees = rotationAngle, pivot = Offset(cx, cy)) {
            drawPath(path = starPath, brush = gradient)
        }
    }
}