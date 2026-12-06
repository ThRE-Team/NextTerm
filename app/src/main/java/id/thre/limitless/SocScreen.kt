/*
 * NextTerm - Limitless S-OC Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.limitless

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SocScreen(
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var socState by remember {
        mutableStateOf(
            LimitlessSocEngine.SocState(
                supported = false,
                currentLevel = null,
                currentProfile = null,
                lastKernelLog = "",
                applyOnBoot = false,
                savedBootLevel = null
            )
        )
    }

    fun refreshSoc() {
        scope.launch {
            isLoading = true
            socState = LimitlessSocEngine.loadSocState(context)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshSoc()
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "S-OC",
                    subtitle = "Limitless Frequency & Power Level",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { if (!isBusy) refreshSoc() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = navBarPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status Banner Modul S-OC
                item {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isLoading || socState.supported) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null,
                                tint = when {
                                    isLoading -> MaterialTheme.colorScheme.primary
                                    socState.supported -> ThreAccentMint
                                    else -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isLoading -> "Checking S-OC Node..."
                                        socState.supported -> "Limitless S-OC Active"
                                        else -> "Unsupported Kernel"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Text(
                                    text = when {
                                        isLoading -> "Reading ${LimitlessSocEngine.PATH_SOC_LEVEL}"
                                        socState.supported -> "Dynamic SoC overclock & power-saver levels ready."
                                        else -> "Node ${LimitlessSocEngine.PATH_SOC_LEVEL} not found on this kernel."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }
                    }
                }

                // Kartu Kontrol S-OC Level
                item {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Speed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "S-OC Profile",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                        Text(
                                            text = if (socState.supported) {
                                                val p = socState.currentProfile
                                                "Active: ${p?.name ?: "Unknown"} (${p?.subtitle ?: "-"})"
                                            } else {
                                                "Not Support"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTint
                                        )
                                    }
                                }

                                if (socState.currentLevel != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "LVL ${socState.currentLevel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 2
                            ) {
                                LimitlessSocEngine.presets.forEach { profile ->
                                    val selected = socState.currentLevel == profile.level
                                    val accent = when {
                                        profile.level >= 3 -> Color(0xFFF01E1E)
                                        profile.level > 0 -> ThreAccentBlue
                                        profile.level == 0 -> ThreAccentMint
                                        else -> ThreAccentOrange
                                    }

                                    Surface(
                                        onClick = {
                                            if (!socState.supported || isBusy) return@Surface
                                            scope.launch {
                                                isBusy = true
                                                val res = LimitlessSocEngine.applySocLevel(context, profile.level)
                                                isBusy = false
                                                res.onSuccess { dmesgLog ->
                                                    socState = socState.copy(
                                                        currentLevel = profile.level,
                                                        currentProfile = profile,
                                                        savedBootLevel = profile.level,
                                                        lastKernelLog = dmesgLog.ifBlank { socState.lastKernelLog }
                                                    )
                                                    Toast.makeText(
                                                        context,
                                                        "SpeedUP: ${profile.name} (level ${profile.level})",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Failed to apply S-OC level",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        enabled = socState.supported && !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = if (selected) {
                                            BorderStroke(1.5.dp, accent)
                                        } else {
                                            cardBorder ?: BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                        },
                                        color = if (selected) {
                                            accent.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = profile.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = contentTint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = profile.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = subTint,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = "[${profile.level}]",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) accent else subTint
                                            )
                                        }
                                    }
                                }
                            }

                            if (socState.lastKernelLog.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF14171C),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = socState.lastKernelLog,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        ),
                                        color = ThreAccentMint,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto Apply on Reboot",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = if (socState.applyOnBoot) {
                                            val target = socState.savedBootLevel ?: socState.currentLevel ?: 0
                                            val p = LimitlessSocEngine.resolveProfile(target)
                                            "Active: ${p.name} (level $target) via service.d"
                                        } else {
                                            "Restore selected S-OC level automatically after reboot"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = socState.applyOnBoot,
                                    enabled = socState.supported && !isBusy,
                                    onCheckedChange = { checked ->
                                        val targetLevel = socState.currentLevel ?: socState.savedBootLevel ?: 0
                                        scope.launch {
                                            isBusy = true
                                            val res = LimitlessSocEngine.setApplyOnBoot(context, checked, targetLevel)
                                            isBusy = false
                                            res.onSuccess {
                                                socState = socState.copy(
                                                    applyOnBoot = checked,
                                                    savedBootLevel = targetLevel
                                                )
                                                Toast.makeText(
                                                    context,
                                                    if (checked) {
                                                        "S-OC auto-boot enabled (level $targetLevel)"
                                                    } else {
                                                        "S-OC auto-boot disabled"
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Failed to update boot script",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
