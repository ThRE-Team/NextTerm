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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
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
import id.thre.apps.backup.NextBackupScreen
import id.thre.apps.manager.EnjoyCustomizationSection
import id.thre.apps.ui.NextBackgroundBox
import id.thre.apps.ui.NextCard
import id.thre.apps.ui.rememberNextBorder
import id.thre.apps.ui.rememberNextVisualConfig
import id.thre.apps.term.NextTermScreenStandalone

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
            var darkTheme by remember {
                mutableStateOf(prefs.getBoolean("dark_theme", true))
            }

            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
                    if (key == "dark_theme") {
                        darkTheme = sp.getBoolean("dark_theme", true)
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }

            val colorScheme = if (darkTheme) {
                darkColorScheme(
                    primary = Color(0xFF6EA8FF),
                    onPrimary = Color(0xFF0A192F),
                    primaryContainer = Color(0xFF1A2D4A),
                    onPrimaryContainer = Color(0xFFD6E6FF),
                    secondary = Color(0xFF4CE0B3),
                    surfaceContainer = Color(0xFF171C24),
                    surfaceContainerHigh = Color(0xFF1F2631)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF2563EB),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDBEAFE),
                    onPrimaryContainer = Color(0xFF1E3A8A),
                    secondary = Color(0xFF059669),
                    surfaceContainer = Color(0xFFF1F5F9),
                    surfaceContainerHigh = Color(0xFFE2E8F0)
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                var currentRoute by remember { mutableStateOf(ScreenRoute.HOME) }

                BackHandler(enabled = currentRoute != ScreenRoute.HOME) {
                    currentRoute = ScreenRoute.HOME
                }

                when (currentRoute) {
                    ScreenRoute.HOME -> {
                        MainThemeHomeScreen(
                            darkTheme = darkTheme,
                            onToggleDarkTheme = { enabled ->
                                prefs.edit().putBoolean("dark_theme", enabled).apply()
                                darkTheme = enabled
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
                TopAppBar(
                    title = {
                        Text(
                            text = "NextTerm",
                            fontWeight = FontWeight.Bold,
                            color = contentTint
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = contentTint
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (bgConfig.hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgConfig.surfaceOpacity)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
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
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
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
                TopAppBar(
                    title = {
                        Text(
                            text = "NextTerm",
                            fontWeight = FontWeight.Bold,
                            color = contentTint
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (bgConfig.hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgConfig.surfaceOpacity)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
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

                            FilterChip(
                                selected = darkTheme,
                                onClick = { onToggleDarkTheme(!darkTheme) },
                                shape = RoundedCornerShape(12.dp),
                                label = {
                                    Text(
                                        text = if (darkTheme) "Dark" else "Light",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        EnjoyCustomizationSection()
                    }
                }
            }
        }
    }
}
