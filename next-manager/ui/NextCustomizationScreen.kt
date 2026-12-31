/*
 * NextCustomizationScreen - KernelSU Next Customization sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.MainActivity
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextIconColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextCustomizationScreen(navigator: DestinationsNavigator) {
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
    val iconColor = rememberNextIconColor()

    val isManager = Natives.isManager
    val ksuVersion = if (isManager) Natives.version else null

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    val context = LocalContext.current
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var currentAppLocale by remember {
        mutableStateOf(LocaleHelper.getCurrentAppLocale(context))
    }
    var showLanguageSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentAppLocale = LocaleHelper.getCurrentAppLocale(context)
    }

    val configuration = LocalConfiguration.current
    val languageOptions = remember(context, configuration) {
        listOf(
            LocaleHelper.SYSTEM_LANGUAGE_TAG to context.getString(R.string.system_default)
        ) + LocaleHelper.getSupportedLocales(context)
            .map { it.toLanguageTag() to it.getDisplayName(it) }
            .sortedBy { (_, displayName) -> displayName }
    }
    val currentLanguageTag = currentAppLocale?.toLanguageTag()
        ?: LocaleHelper.SYSTEM_LANGUAGE_TAG

    NextBackgroundBox { config ->
        val cardColor = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val activeCardColor = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        val headlineColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
        val supportingColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
        val itemColors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = headlineColor,
            supportingColor = supportingColor
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.customization),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = { ExpressiveSnackbarHost(snackBarHost, modifier = Modifier.padding(bottom = navBarPadding)) },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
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
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBarPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val language = stringResource(id = R.string.settings_language)
                val currentLanguageDisplay = currentAppLocale?.let { it.getDisplayName(it) }
                    ?: stringResource(R.string.system_default)
                val langShape = stackShape(isFirst = true)

                Card(
                    shape = langShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(langShape)
                        .clickable { showLanguageSheet = true }
                ) {
                    CenteredListItem(
                        colors = itemColors,
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = language,
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                        },
                        headlineContent = {
                            Text(
                                text = language,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        supportingContent = { Text(currentLanguageDisplay) }
                    )
                }

                val theme = stringResource(R.string.theme)
                val themeShape = stackShape()

                Card(
                    shape = themeShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(themeShape)
                        .clickable { navigator.navigate(ThemeScreenDestination) }
                ) {
                    CenteredListItem(
                        colors = itemColors,
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.FormatPaint,
                                contentDescription = theme,
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                        },
                        headlineContent = {
                            Text(
                                text = theme,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        supportingContent = { Text(themeSummary()) }
                    )
                }

                var useBanner by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("use_banner", true))
                }
                if (ksuVersion != null) {
                    val bannerShape = stackShape()
                    Card(
                        shape = bannerShape,
                        border = border,
                        colors = CardDefaults.cardColors(
                            containerColor = if (useBanner) activeCardColor else cardColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SwitchItem(
                            icon = Icons.Filled.ViewCarousel,
                            title = stringResource(id = R.string.settings_banner),
                            summary = stringResource(id = R.string.settings_banner_summary),
                            checked = useBanner,
                            shape = bannerShape,
                            colors = itemColors,
                            onCheckedChange = {
                                prefs.edit { putBoolean("use_banner", it) }
                                useBanner = it
                            }
                        )
                    }
                }

                var enableNavBar by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("enable_navbar", true))
                }
                val activity = LocalContext.current as? MainActivity
                val navShape = stackShape(isLast = true)
                Card(
                    shape = navShape,
                    border = border,
                    colors = CardDefaults.cardColors(
                        containerColor = if (enableNavBar) activeCardColor else cardColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SwitchItem(
                        icon = Icons.Filled.Dock,
                        title = stringResource(id = R.string.settings_navbar),
                        summary = stringResource(id = R.string.settings_navbar_summary),
                        checked = enableNavBar,
                        shape = navShape,
                        colors = itemColors,
                        onCheckedChange = { checked ->
                            activity?.setNavBarEnabled(checked)
                            enableNavBar = checked
                        }
                    )
                }
            }
        }
    }

    if (showLanguageSheet) {
        NextLanguageBottomSheet(
            options = languageOptions,
            selectedLanguageTag = currentLanguageTag,
            onDismiss = { showLanguageSheet = false },
            onLanguageSelected = { languageTag ->
                showLanguageSheet = false
                if (languageTag != currentLanguageTag) {
                    LocaleHelper.setAppLocale(context, languageTag)
                    currentAppLocale = LocaleHelper.getCurrentAppLocale(context)
                    if (!LocaleHelper.usesFrameworkLocaleManager) {
                        refreshActivity(context)
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextLanguageBottomSheet(
    options: List<Pair<String, String>>,
    selectedLanguageTag: String,
    onDismiss: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Text(
            text = stringResource(R.string.select_language),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .semantics { heading() }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .selectableGroup(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(options, key = { _, option -> option.first }) { index, (tag, displayName) ->
                val selected = tag == selectedLanguageTag
                CenteredListItem(
                    headlineContent = { Text(displayName) },
                    trailingContent = {
                        RadioButton(selected = selected, onClick = null)
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        headlineColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(stackShape(index, options.size))
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                scope.launch {
                                    sheetState.hide()
                                    onLanguageSelected(tag)
                                }
                            }
                        )
                )
            }
        }
    }
}