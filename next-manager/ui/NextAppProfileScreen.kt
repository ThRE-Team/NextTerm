/*
 * NextAppProfileScreen - KernelSU Next App Profile sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.component.profile.AppProfileConfig
import com.rifsxd.ksunext.ui.component.profile.RootProfileConfig
import com.rifsxd.ksunext.ui.component.profile.TemplateConfig
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.viewmodel.SuperUserViewModel
import com.rifsxd.ksunext.ui.viewmodel.getTemplateInfoById
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextAppProfileScreen(
    navigator: DestinationsNavigator,
    appInfo: SuperUserViewModel.AppInfo,
) {
    val context = LocalContext.current
    val snackBarHost = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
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
    val scope = rememberCoroutineScope()
    val viewModel: SuperUserViewModel = viewModel()
    val failToUpdateAppProfile = stringResource(R.string.failed_to_update_app_profile).format(appInfo.label)
    val failToUpdateSepolicy = stringResource(R.string.failed_to_update_sepolicy).format(appInfo.label)
    val suNotAllowed = stringResource(R.string.su_not_allowed).format(appInfo.label)

    val profileKey = appInfo.profileKey
    val initialProfile = Natives.getAppProfile(profileKey, appInfo.uid)
    if (initialProfile.allowSu) {
        initialProfile.rules = getSepolicy(profileKey)
    }
    var profile by rememberSaveable {
        mutableStateOf(initialProfile)
    }

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.profile),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = {
                ExpressiveSnackbarHost(
                    snackBarHost,
                    modifier = Modifier.padding(bottom = navBarPadding)
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { paddingValues ->
            NextAppProfileInner(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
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
                    .padding(bottom = navBarPadding),
                packageName = appInfo.packageName,
                appLabel = appInfo.label,
                config = config,
                border = border,
                appIcon = {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(appInfo.packageInfo).crossfade(true).build(),
                        contentDescription = appInfo.label,
                        modifier = Modifier
                            .padding(4.dp)
                            .width(48.dp)
                            .height(48.dp)
                    )
                },
                profile = profile,
                onViewTemplate = {
                    getTemplateInfoById(it)?.let { info ->
                        navigator.navigate(TemplateEditorScreenDestination(info))
                    }
                },
                onManageTemplate = {
                    navigator.navigate(AppProfileTemplateScreenDestination())
                },
                onProfileChange = {
                    scope.launch {
                        if (it.allowSu) {
                            if (appInfo.uid < 2000 && appInfo.uid != 1000) {
                                snackBarHost.showSnackbar(suNotAllowed)
                                return@launch
                            }
                            if (!it.rootUseDefault && it.rules.isNotEmpty() && !setSepolicy(profile.name, it.rules)) {
                                snackBarHost.showSnackbar(failToUpdateSepolicy)
                                return@launch
                            }
                        }
                        if (!Natives.setAppProfile(it)) {
                            snackBarHost.showSnackbar(failToUpdateAppProfile.format(appInfo.uid))
                        } else {
                            profile = it
                            viewModel.updateAppProfile(profileKey, it)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun NextAppProfileInner(
    modifier: Modifier = Modifier,
    packageName: String,
    appLabel: String,
    config: NextVisualConfig,
    border: BorderStroke?,
    appIcon: @Composable () -> Unit,
    profile: Natives.Profile,
    onViewTemplate: (id: String) -> Unit = {},
    onManageTemplate: () -> Unit = {},
    onProfileChange: (Natives.Profile) -> Unit,
) {
    val isRootGranted = profile.allowSu

    val appCardBg = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val appCardFg = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
    val switchCardBg = if (config.hasCustomBg) {
        (if (isRootGranted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .copy(alpha = config.surfaceOpacity)
    } else {
        if (isRootGranted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
    }
    val switchHeadlineFg = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val switchIconFg = if (config.hasCustomBg) {
        Color.White
    } else if (isRootGranted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle(stringResource(R.string.section_application))
            val appShape = stackShape(isFirst = true)
            NextAppMenuBox(packageName) {
                Card(
                    shape = appShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    CenteredListItem(
                        modifier = Modifier.clip(appShape),
                        colors = ListItemDefaults.colors(
                            containerColor = appCardBg,
                            headlineColor = appCardFg,
                            supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else appCardFg
                        ),
                        headlineContent = {
                            Text(
                                text = appLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = appCardFg
                            )
                        },
                        supportingContent = {
                            Text(
                                text = packageName,
                                color = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else appCardFg
                            )
                        },
                        leadingContent = appIcon,
                    )
                }
            }

            val suShape = stackShape(isLast = true)
            Card(
                shape = suShape,
                border = border,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                SwitchItem(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = stringResource(id = R.string.superuser),
                    checked = isRootGranted,
                    shape = suShape,
                    colors = ListItemDefaults.colors(
                        containerColor = switchCardBg,
                        headlineColor = switchHeadlineFg,
                        leadingIconColor = switchIconFg
                    ),
                    onCheckedChange = { onProfileChange(profile.copy(allowSu = it)) },
                )
            }
        }

        SectionTitle(stringResource(R.string.section_profile))

        Crossfade(targetState = isRootGranted, label = "") { current ->
            Column(
                modifier = Modifier.padding(bottom = 6.dp + 48.dp + 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (current) 8.dp else 6.dp)
            ) {
                if (current) {
                    val initialMode = if (profile.rootUseDefault) {
                        NextProfileMode.Default
                    } else if (profile.rootTemplate != null) {
                        NextProfileMode.Template
                    } else {
                        NextProfileMode.Custom
                    }
                    var mode by rememberSaveable {
                        mutableStateOf(initialMode)
                    }
                    NextProfileBox(
                        mode = mode,
                        hasTemplate = true,
                        shape = stackShape(isFirst = true, isLast = true),
                        config = config,
                        border = border
                    ) {
                        if (it == NextProfileMode.Default || it == NextProfileMode.Custom) {
                            onProfileChange(profile.copy(rootUseDefault = it == NextProfileMode.Default))
                        }
                        mode = it
                    }
                    Crossfade(targetState = mode, label = "") { currentMode ->
                        if (currentMode == NextProfileMode.Template) {
                            TemplateConfig(
                                profile = profile,
                                onViewTemplate = onViewTemplate,
                                onManageTemplate = onManageTemplate,
                                onProfileChange = onProfileChange
                            )
                        } else if (mode == NextProfileMode.Custom) {
                            RootProfileConfig(
                                fixedName = true,
                                profile = profile,
                                onProfileChange = onProfileChange
                            )
                        }
                    }
                } else {
                    val mode = if (profile.nonRootUseDefault) NextProfileMode.Default else NextProfileMode.Custom
                    NextProfileBox(
                        mode = mode,
                        hasTemplate = false,
                        shape = stackShape(isFirst = true),
                        config = config,
                        border = border
                    ) {
                        onProfileChange(profile.copy(nonRootUseDefault = (it == NextProfileMode.Default)))
                    }
                    Crossfade(targetState = mode, label = "") { currentMode ->
                        val modifyEnabled = currentMode == NextProfileMode.Custom
                        AppProfileConfig(
                            fixedName = true,
                            profile = profile,
                            enabled = modifyEnabled,
                            onProfileChange = onProfileChange
                        )
                    }
                }
            }
        }
    }
}

private enum class NextProfileMode(@param:StringRes private val res: Int) {
    Default(R.string.profile_default),
    Template(R.string.profile_template),
    Custom(R.string.profile_custom);

    val text: String
        @Composable get() = stringResource(res)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextProfileBox(
    mode: NextProfileMode,
    hasTemplate: Boolean,
    shape: Shape,
    config: NextVisualConfig,
    border: BorderStroke?,
    onModeChange: (NextProfileMode) -> Unit,
) {
    val containerColor = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.primary

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentTint
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = primaryTint,
                    modifier = Modifier.let {
                        if (config.hasCustomBg) it.enjoyIconBrush(border) else it
                    }
                )
                Column {
                    Text(
                        text = stringResource(R.string.profile),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentTint
                    )
                    Text(
                        text = mode.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subTint
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = mode == NextProfileMode.Default,
                    label = { Text(stringResource(R.string.profile_default)) },
                    onClick = { onModeChange(NextProfileMode.Default) },
                )
                if (hasTemplate) {
                    FilterChip(
                        selected = mode == NextProfileMode.Template,
                        label = { Text(stringResource(R.string.profile_template)) },
                        onClick = { onModeChange(NextProfileMode.Template) },
                    )
                }
                FilterChip(
                    selected = mode == NextProfileMode.Custom,
                    label = { Text(stringResource(R.string.profile_custom)) },
                    onClick = { onModeChange(NextProfileMode.Custom) },
                )
            }
        }
    }
}

@Composable
private fun NextAppMenuBox(packageName: String, content: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var touchPoint: Offset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    touchPoint = it
                    expanded = true
                }
            }
    ) {
        content()

        val (offsetX, offsetY) = with(density) {
            (touchPoint.x.toDp()) to (touchPoint.y.toDp())
        }

        DropdownMenu(
            expanded = expanded,
            offset = DpOffset(offsetX, -offsetY),
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(id = R.string.launch_app)) },
                onClick = {
                    expanded = false
                    launchApp(packageName)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(id = R.string.force_stop_app)) },
                onClick = {
                    expanded = false
                    forceStopApp(packageName)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(id = R.string.restart_app)) },
                onClick = {
                    expanded = false
                    restartApp(packageName)
                },
            )
        }
    }
}