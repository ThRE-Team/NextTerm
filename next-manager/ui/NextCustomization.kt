package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.rifsxd.ksunext.Natives
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.MainActivity
import com.rifsxd.ksunext.ui.component.SwitchItem
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.LocaleHelper
import com.rifsxd.ksunext.ui.util.LocalSnackbarHost
import com.rifsxd.ksunext.ui.util.refreshActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSearchTopBar
import id.thre.ui.rememberNextBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextCustomizationScreen(navigator: DestinationsNavigator) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val bottomBarScrollState = LocalScrollState.current
    val bottomBarScrollConnection = if (bottomBarScrollState != null) {
        rememberScrollConnection(
            isScrollingDown = bottomBarScrollState.isScrollingDown,
            scrollOffset = bottomBarScrollState.scrollOffset,
            previousScrollOffset = bottomBarScrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    val snackBarHost = LocalSnackbarHost.current
    val cardBorder = rememberNextBorder()
    val scope = rememberCoroutineScope()

    val isManager = Natives.isManager
    val ksuVersion = if (isManager) Natives.version else null

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            if (isNavBarHidden) 0.dp else 112.dp

    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var currentAppLocale by remember {
        mutableStateOf(LocaleHelper.getCurrentAppLocale(context))
    }
    var showLanguageSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentAppLocale = LocaleHelper.getCurrentAppLocale(context)
    }

    val languageOptions = remember(context) {
        listOf(
            LocaleHelper.SYSTEM_LANGUAGE_TAG to context.getString(R.string.system_default)
        ) + LocaleHelper.getSupportedLocales(context)
            .map { it.toLanguageTag() to it.getDisplayName(it) }
            .sortedBy { (_, displayName) -> displayName }
    }
    val currentLanguageTag = currentAppLocale?.toLanguageTag()
        ?: LocaleHelper.SYSTEM_LANGUAGE_TAG

    // Synced Layout, Background, Border & Opacity States
    var isNextLayout by remember {
        mutableStateOf((prefs.getString("home_style", "default") ?: "default") == "next_manager")
    }
    var backgroundMode by remember {
        mutableStateOf(prefs.getString("background_mode", "default") ?: "default")
    }
    var borderStyle by remember {
        mutableStateOf(prefs.getString("border_style", "default") ?: "default")
    }
    var hasCustomWallpaperFile by remember {
        mutableStateOf(File(context.filesDir, "custom_wallpaper").exists())
    }
    var wallpaperOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("wallpaper_opacity", 0.60f))
    }
    var surfaceOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("card_opacity", 0.75f))
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "home_style" -> isNextLayout = (sp.getString("home_style", "default") ?: "default") == "next_manager"
                "background_mode" -> backgroundMode = sp.getString("background_mode", "default") ?: "default"
                "border_style" -> borderStyle = sp.getString("border_style", "default") ?: "default"
                "wallpaper_opacity" -> wallpaperOpacity = sp.getFloat("wallpaper_opacity", 0.60f)
                "card_opacity" -> surfaceOpacity = sp.getFloat("card_opacity", 0.75f)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val pickWallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val destFile = File(context.filesDir, "custom_wallpaper")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    destFile.exists() && destFile.length() > 0L
                }.getOrDefault(false)
            }
            if (saved) {
                hasCustomWallpaperFile = true
                backgroundMode = "image"
                prefs.edit {
                    putString("background_mode", "image")
                    putLong("wallpaper_version", System.currentTimeMillis())
                }
            } else {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = if (config.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSearchTopBar(
                    title = stringResource(R.string.customization),
                    pillBorder = cardBorder,
                    onBack = dropUnlessResumed { navigator.popBackStack() }
                    //scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = { SnackbarHost(snackBarHost, modifier = Modifier.padding(bottom = navBarPadding)) },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { paddingValues ->
            Column(
                modifier = Modifier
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
                    .padding(top = 12.dp)
                    .padding(bottom = navBarPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Appearance
                NextCard(
                    cornerRadius = 20.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NextCustomSectionHeader("Appearance")

                        val language = stringResource(id = R.string.settings_language)
                        val currentLanguageDisplay = currentAppLocale?.let { it.getDisplayName(it) }
                            ?: stringResource(R.string.system_default)

                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showLanguageSheet = true },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Filled.Translate, language) },
                            headlineContent = {
                                Text(
                                    text = language,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            supportingContent = { Text(currentLanguageDisplay) }
                        )

                        var useBanner by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("use_banner", true))
                        }
                        if (ksuVersion != null) {
                            SwitchItem(
                                icon = Icons.Filled.ViewCarousel,
                                title = stringResource(id = R.string.settings_banner),
                                summary = stringResource(id = R.string.settings_banner_summary),
                                checked = useBanner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp)),
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            ) {
                                prefs.edit { putBoolean("use_banner", it) }
                                useBanner = it
                            }
                        }

                        var enableAmoled by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("enable_amoled", false))
                        }
// 3. Pada SwitchItem AMOLED Mode, simpan langsung ke prefs ("enable_amoled") agar EnjoyTheme langsung merespons:
                        if (isSystemInDarkTheme()) {
                            val activity = LocalContext.current as? MainActivity
                            SwitchItem(
                                icon = Icons.Filled.Contrast,
                                title = stringResource(id = R.string.settings_amoled_mode),
                                summary = stringResource(id = R.string.settings_amoled_mode_summary),
                                checked = enableAmoled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp)),
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            ) { checked ->
                                prefs.edit { putBoolean("enable_amoled", checked) }
                                activity?.setAmoledMode(checked)
                                enableAmoled = checked
                            }
                        }

                        var enableNavBar by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("enable_navbar", true))
                        }
                        val activity = LocalContext.current as? MainActivity
                        SwitchItem(
                            icon = Icons.Filled.Dock,
                            title = stringResource(id = R.string.settings_navbar),
                            summary = stringResource(id = R.string.settings_navbar_summary),
                            checked = enableNavBar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)),
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        ) { checked ->
                            activity?.setNavBarEnabled(checked)
                            enableNavBar = checked
                        }

                        var enableStartupAnimation by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("enable_startup_animation", true))
                        }
                        SwitchItem(
                            icon = Icons.Filled.Animation,
                            title = stringResource(id = R.string.settings_startup_animation),
                            summary = stringResource(id = R.string.settings_startup_animation_summary),
                            checked = enableStartupAnimation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)),
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        ) { checked ->
                            prefs.edit { putBoolean("enable_startup_animation", checked) }
                            enableStartupAnimation = checked
                        }
                    }
                }

                // Card 2: Layout, Background & Border (Unified)
                NextCard(
                    cornerRadius = 20.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NextCustomSectionHeader("Layout & Background")

                        SwitchItem(
                            icon = Icons.Filled.DashboardCustomize,
                            title = "Next Manager Layout",
                            summary = "Use modern card-based Next Manager interface",
                            checked = isNextLayout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)),
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        ) { checked ->
                            isNextLayout = checked
                            prefs.edit {
                                putString("home_style", if (checked) "next_manager" else "default")
                            }
                            refreshActivity(context)
                        }

                        AnimatedVisibility(visible = isNextLayout) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))

                                // Background Mode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val bgModes = listOf(
                                        Triple("default", "Default", Icons.Filled.FormatPaint),
                                        Triple("wallpaper", "System", Icons.Filled.Wallpaper),
                                        Triple("image", "Image", Icons.Filled.Image)
                                    )
                                    bgModes.forEach { (modeKey, label, icon) ->
                                        val selected = backgroundMode == modeKey
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                if (modeKey == "image" && !hasCustomWallpaperFile) {
                                                    pickWallpaperLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                } else {
                                                    backgroundMode = modeKey
                                                    prefs.edit { putString("background_mode", modeKey) }
                                                }
                                            },
                                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = backgroundMode == "image") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                pickWallpaperLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PhotoLibrary,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Select Image")
                                        }

                                        if (hasCustomWallpaperFile) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching { File(context.filesDir, "custom_wallpaper").delete() }
                                                    hasCustomWallpaperFile = false
                                                    backgroundMode = "default"
                                                    prefs.edit {
                                                        putString("background_mode", "default")
                                                        putLong("wallpaper_version", System.currentTimeMillis())
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.error
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Card Border Style (Always visible in Next Manager Layout)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Card Border",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    val borderOptions = listOf(
                                        "default" to "Default",
                                        "accent" to "Accent",
                                        "gradient" to "Gradient",
                                        "disable" to "Disable"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        borderOptions.forEach { (key, label) ->
                                            FilterChip(
                                                selected = borderStyle == key,
                                                onClick = {
                                                    borderStyle = key
                                                    prefs.edit { putString("border_style", key) }
                                                },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Opacity Sliders (Only when custom background is active)
                                AnimatedVisibility(visible = backgroundMode != "default") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NextOpacitySlider(
                                            label = "Wallpaper Brightness",
                                            value = wallpaperOpacity,
                                            onValueChange = {
                                                wallpaperOpacity = it
                                                prefs.edit { putFloat("wallpaper_opacity", it) }
                                            }
                                        )

                                        NextOpacitySlider(
                                            label = "Surface Opacity",
                                            value = surfaceOpacity,
                                            onValueChange = {
                                                surfaceOpacity = it
                                                prefs.edit {
                                                    putFloat("card_opacity", it)
                                                    putFloat("topbar_opacity", it)
                                                }
                                            }
                                        )

                                        TextButton(
                                            onClick = {
                                                wallpaperOpacity = 0.60f
                                                surfaceOpacity = 0.75f
                                                prefs.edit {
                                                    putFloat("wallpaper_opacity", 0.60f)
                                                    putFloat("card_opacity", 0.75f)
                                                    putFloat("topbar_opacity", 0.75f)
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RestartAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reset Opacity")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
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

@Composable
private fun NextCustomSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun NextOpacitySlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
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
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(options, key = { (tag, _) -> tag }) { (tag, displayName) ->
                val selected = tag == selectedLanguageTag
                ListItem(
                    headlineContent = { Text(displayName) },
                    trailingContent = {
                        RadioButton(selected = selected, onClick = null)
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onLanguageSelected(tag) }
                        )
                )
            }
        }
    }
}
