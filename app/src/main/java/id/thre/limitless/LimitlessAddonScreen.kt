/*
 * NextTerm - Limitless Kernel Addon (Identity & S-OC)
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
fun LimitlessAddonScreen(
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

    var identityState by remember {
        mutableStateOf(
            LimitlessIdentityEngine.IdentityState(
                moduleAvailable = false,
                kernelName = "",
                userName = "",
                hostName = "",
                compiler = "",
                buildDate = "",
                applyOnBoot = false
            )
        )
    }

    var inKernel by remember { mutableStateOf("") }
    var inUser by remember { mutableStateOf("") }
    var inHost by remember { mutableStateOf("") }
    var inComp by remember { mutableStateOf("") }
    var inDate by remember { mutableStateOf("") }

    fun refreshAll() {
        scope.launch {
            isLoading = true
            val loadedSoc = LimitlessSocEngine.loadSocState(context)
            val loadedId = LimitlessIdentityEngine.loadIdentity(context)
            socState = loadedSoc
            identityState = loadedId
            inKernel = loadedId.kernelName
            inUser = loadedId.userName
            inHost = loadedId.hostName
            inComp = loadedId.compiler
            inDate = loadedId.buildDate
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshAll()
    }

    val isAddonSupported = socState.supported || identityState.moduleAvailable

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Limitless Addon",
                    subtitle = "Kernel Identity & S-OC Manager",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { if (!isBusy) refreshAll() },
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
                // Status Banner Dukungan Kernel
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
                                imageVector = if (isLoading || isAddonSupported) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null,
                                tint = when {
                                    isLoading -> MaterialTheme.colorScheme.primary
                                    isAddonSupported -> ThreAccentMint
                                    else -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isLoading -> "Checking Limitless Kernel Module..."
                                        isAddonSupported -> "Limitless Kernel Module Active"
                                        else -> "Unsupported Kernel"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Text(
                                    text = when {
                                        isLoading -> "Reading /sys/module/limitless/parameters"
                                        isAddonSupported -> "Exclusive kernel parameters detected and ready."
                                        else -> "Node /sys/module/limitless/parameters not found on this kernel."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }
                    }
                }

                // Kartu 1: Limitless Identity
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = null,
                                    tint = ThreAccentMint
                                )
                                Column {
                                    Text(
                                        text = "Limitless Identity",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = if (identityState.moduleAvailable) {
                                            "Override uname / kernel version strings"
                                        } else {
                                            "Not Support"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                            }

                            IdentityTextField(
                                label = "Kernel Name",
                                value = inKernel,
                                enabled = identityState.moduleAvailable && !isBusy,
                                onValueChange = { inKernel = it }
                            )
                            IdentityTextField(
                                label = "User Name",
                                value = inUser,
                                enabled = identityState.moduleAvailable && !isBusy,
                                onValueChange = { inUser = it }
                            )
                            IdentityTextField(
                                label = "Host Name",
                                value = inHost,
                                enabled = identityState.moduleAvailable && !isBusy,
                                onValueChange = { inHost = it }
                            )
                            IdentityTextField(
                                label = "Compiler",
                                value = inComp,
                                enabled = identityState.moduleAvailable && !isBusy,
                                onValueChange = { inComp = it }
                            )
                            IdentityTextField(
                                label = "Build Date",
                                value = inDate,
                                enabled = identityState.moduleAvailable && !isBusy,
                                onValueChange = { inDate = it }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            val res = LimitlessIdentityEngine.resetToBaseline(context)
                                            isBusy = false
                                            res.onSuccess {
                                                Toast.makeText(
                                                    context,
                                                    "Restored to Baseline!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                refreshAll()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Reset failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    enabled = identityState.moduleAvailable && !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Default", maxLines = 1)
                                }

                                FilledTonalButton(
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            val res = LimitlessIdentityEngine.applyGkiPreset(context)
                                            isBusy = false
                                            res.onSuccess {
                                                Toast.makeText(
                                                    context,
                                                    "Changed to 4.19.325-Limitless+!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                refreshAll()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Preset failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    enabled = identityState.moduleAvailable && !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.35f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Memory,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "4.19.325-Limitless+",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        val res = LimitlessIdentityEngine.applyIdentity(
                                            context = context,
                                            kernelName = inKernel,
                                            userName = inUser,
                                            hostName = inHost,
                                            compiler = inComp,
                                            buildDate = inDate
                                        )
                                        isBusy = false
                                        res.onSuccess {
                                            Toast.makeText(
                                                context,
                                                "Identity Overwritten Successfully!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            refreshAll()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "Apply failed",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = identityState.moduleAvailable && !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Apply Identity", fontWeight = FontWeight.Bold)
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
                                        text = if (identityState.applyOnBoot) {
                                            "Active via /data/adb/service.d/limitless_identity.sh"
                                        } else {
                                            "Restore custom kernel identity automatically after reboot"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = identityState.applyOnBoot,
                                    enabled = identityState.moduleAvailable && !isBusy,
                                    onCheckedChange = { checked ->
                                        scope.launch {
                                            isBusy = true
                                            val res = LimitlessIdentityEngine.setApplyOnBoot(
                                                context = context,
                                                enabled = checked,
                                                kernelName = inKernel,
                                                userName = inUser,
                                                hostName = inHost,
                                                compiler = inComp,
                                                buildDate = inDate
                                            )
                                            isBusy = false
                                            res.onSuccess {
                                                identityState = identityState.copy(applyOnBoot = checked)
                                                Toast.makeText(
                                                    context,
                                                    if (checked) {
                                                        "Identity auto-boot enabled"
                                                    } else {
                                                        "Identity auto-boot disabled"
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Failed to update identity boot script",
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

                // Kartu 2: Limitless S-OC Manager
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
                                        tint = ThreAccentBlue
                                    )
                                    Column {
                                        Text(
                                            text = "Limitless S-OC",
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

@Composable
private fun IdentityTextField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text("Not Support") },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
