/*
 * NextTerm - Main Activity
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import id.thre.apps.backup.NextBackupScreen
import id.thre.apps.manager.EnjoyCustomizationSection
import id.thre.apps.term.NextTermScreenStandalone
import id.thre.apps.ui.NextBackgroundBox
import id.thre.apps.ui.NextCard
import id.thre.apps.ui.NextVisualConfig
import id.thre.apps.ui.ThreAppsTheme
import id.thre.apps.ui.rememberNextBorder
import id.thre.apps.ui.rememberNextVisualConfig

private enum class ScreenRoute {
    HOME,
    TERMINAL,
    BACKUP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            val prefs = remember(this) {
                getSharedPreferences("settings", Context.MODE_PRIVATE)
            }
            var amoledEnabled by remember {
                mutableStateOf(prefs.getBoolean("enable_amoled", false))
            }

            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
                    if (key == "enable_amoled") {
                        amoledEnabled = sp.getBoolean("enable_amoled", false)
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }

            ThreAppsTheme {
                var currentRoute by remember { mutableStateOf(ScreenRoute.HOME) }

                BackHandler(enabled = currentRoute != ScreenRoute.HOME) {
                    currentRoute = ScreenRoute.HOME
                }

                when (currentRoute) {
                    ScreenRoute.HOME -> {
                        MainThemeHomeScreen(
                            amoledEnabled = amoledEnabled,
                            onToggleAmoled = { enabled ->
                                prefs.edit { putBoolean("enable_amoled", enabled) }
                                amoledEnabled = enabled
                            },
                            onOpenTerminal = { currentRoute = ScreenRoute.TERMINAL },
                            onOpenBackup = { currentRoute = ScreenRoute.BACKUP }
                        )
                    }

                    ScreenRoute.TERMINAL -> {
                        NextTermScreenStandalone(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }

                    ScreenRoute.BACKUP -> {
                        NextBackupScreen(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTitleBar(
    title: String,
    bgConfig: NextVisualConfig,
    cardBorder: androidx.compose.foundation.BorderStroke?,
    contentTint: Color,
    onBack: (() -> Unit)? = null
) {
    val barBgColor = if (bgConfig.hasCustomBg) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = barBgColor,
        contentColor = contentTint,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = contentTint
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = contentTint
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            ),
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextTermPlaceholderScreen(
    onBack: () -> Unit
) {
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
    val contentTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                MainTitleBar(
                    title = "NextTerm",
                    bgConfig = bgConfig,
                    cardBorder = cardBorder,
                    contentTint = contentTint,
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                NextCard(
                    cornerRadius = 20.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Terminal Screen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentTint
                        )
                        Text(
                            text = "Hubungkan composable terminal utama dari id.thre.apps.term ke rute ScreenRoute.TERMINAL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (visualConfig.hasCustomBg) {
                                Color.White.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainThemeHomeScreen(
    amoledEnabled: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
    val isDarkSystem = isSystemInDarkTheme()
    val contentTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subTint = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                MainTitleBar(
                    title = "NextTerm",
                    bgConfig = bgConfig,
                    cardBorder = cardBorder,
                    contentTint = contentTint
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenTerminal)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "NextTerm",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "Root shell & split FM",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                        }
                    }

                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenBackup)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Archive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "NextBackup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "App backup & spoof",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                        }
                    }
                }

                NextCard(
                    cornerRadius = 20.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Theme & Appearance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                            }

                            if (isDarkSystem) {
                                FilterChip(
                                    selected = amoledEnabled,
                                    onClick = { onToggleAmoled(!amoledEnabled) },
                                    shape = RoundedCornerShape(12.dp),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Contrast,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "AMOLED",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        EnjoyCustomizationSection()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        border = cardBorder,
                        color = if (bgConfig.hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgConfig.surfaceOpacity)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = contentTint
                    ) {
                        Text(
                            text = "linex Project",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
