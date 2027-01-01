/*
 * NextDeveloperScreen - KernelSU Next Developer sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coronavirus
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.rememberNextBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextDeveloperScreen(navigator: DestinationsNavigator) {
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
    val snackBarHost = remember { SnackbarHostState() }
    val border = rememberNextBorder()

    val isManager = Natives.isManager
    val ksuVersion = if (isManager) Natives.version else null

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    NextBackgroundBox { config ->
        val cardContainerChecked = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        val cardContainerUnchecked = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
        val headlineTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
        val supportingTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
        val iconTintChecked = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.primary
        val iconTintUnchecked = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.developer),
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
            Column(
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
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBarPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val context = LocalContext.current
                val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

                var developerOptionsEnabled by rememberSaveable {
                    mutableStateOf(
                        prefs.getBoolean("enable_developer_options", false)
                    )
                }
                if (ksuVersion != null) {
                    val devShape = stackShape(isFirst = true)
                    Card(
                        shape = devShape,
                        border = border,
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        SwitchItem(
                            icon = Icons.Filled.DeveloperMode,
                            title = stringResource(id = R.string.enable_developer_options),
                            summary = stringResource(id = R.string.enable_developer_options_summary),
                            checked = developerOptionsEnabled,
                            shape = devShape,
                            colors = ListItemDefaults.colors(
                                containerColor = if (developerOptionsEnabled) cardContainerChecked else cardContainerUnchecked,
                                headlineColor = headlineTint,
                                supportingColor = supportingTint,
                                leadingIconColor = if (developerOptionsEnabled) iconTintChecked else iconTintUnchecked
                            )
                        ) {
                            prefs.edit { putBoolean("enable_developer_options", it) }
                            developerOptionsEnabled = it
                        }
                    }
                }

                var enableWebDebugging by rememberSaveable {
                    mutableStateOf(
                        prefs.getBoolean("enable_web_debugging", false)
                    )
                }
                if (ksuVersion != null) {
                    val webShape = stackShape()
                    Card(
                        shape = webShape,
                        border = border,
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        SwitchItem(
                            enabled = developerOptionsEnabled,
                            icon = Icons.Filled.Web,
                            title = stringResource(id = R.string.enable_web_debugging),
                            summary = stringResource(id = R.string.enable_web_debugging_summary),
                            checked = enableWebDebugging,
                            shape = webShape,
                            colors = ListItemDefaults.colors(
                                containerColor = if (enableWebDebugging) cardContainerChecked else cardContainerUnchecked,
                                headlineColor = headlineTint,
                                supportingColor = supportingTint,
                                leadingIconColor = if (enableWebDebugging) iconTintChecked else iconTintUnchecked,
                                disabledHeadlineColor = headlineTint.copy(alpha = 0.45f),
                                disabledLeadingIconColor = iconTintUnchecked.copy(alpha = 0.45f)
                            )
                        ) {
                            prefs.edit { putBoolean("enable_web_debugging", it) }
                            enableWebDebugging = it
                        }
                    }
                }

                var softRebootAfterModuleFlash by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("soft_reboot_after_module_flash", false))
                }
                if (ksuVersion != null) {
                    val softRebootShape = stackShape()
                    Card(
                        shape = softRebootShape,
                        border = border,
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        SwitchItem(
                            icon = Icons.Filled.Refresh,
                            title = stringResource(R.string.soft_reboot_after_module_flash),
                            summary = stringResource(R.string.soft_reboot_after_module_flash_summary),
                            checked = softRebootAfterModuleFlash,
                            shape = softRebootShape,
                            colors = ListItemDefaults.colors(
                                containerColor = if (softRebootAfterModuleFlash) cardContainerChecked else cardContainerUnchecked,
                                headlineColor = headlineTint,
                                supportingColor = supportingTint,
                                leadingIconColor = if (softRebootAfterModuleFlash) iconTintChecked else iconTintUnchecked
                            )
                        ) { checked ->
                            prefs.edit { putBoolean("soft_reboot_after_module_flash", checked) }
                            softRebootAfterModuleFlash = checked
                        }
                    }
                }

                var isRiskEnabled by rememberSaveable {
                    mutableStateOf(getRiskStatus() == true)
                }
                val riskShape = stackShape(isFirst = ksuVersion == null, isLast = true)
                Card(
                    shape = riskShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    SwitchItem(
                        icon = Icons.Filled.Coronavirus,
                        title = stringResource(R.string.enable_risk),
                        summary = stringResource(R.string.enable_risk_summary),
                        checked = isRiskEnabled,
                        shape = riskShape,
                        colors = ListItemDefaults.colors(
                            containerColor = if (isRiskEnabled) cardContainerChecked else cardContainerUnchecked,
                            headlineColor = headlineTint,
                            supportingColor = supportingTint,
                            leadingIconColor = if (isRiskEnabled) iconTintChecked else iconTintUnchecked
                        )
                    ) { checked ->
                        if (setRisk(checked)) {
                            isRiskEnabled = getRiskStatus() == true
                        }
                    }
                }
            }
        }
    }
}