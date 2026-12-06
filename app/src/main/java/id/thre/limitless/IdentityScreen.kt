/*
 * NextTerm - Limitless Identity Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.limitless

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentMint
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentityScreen(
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

    fun refreshIdentity() {
        scope.launch {
            isLoading = true
            val loaded = LimitlessIdentityEngine.loadIdentity(context)
            identityState = loaded
            inKernel = loaded.kernelName
            inUser = loaded.userName
            inHost = loaded.hostName
            inComp = loaded.compiler
            inDate = loaded.buildDate
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshIdentity()
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Identity",
                    subtitle = "Kernel Uname & Version Spoofer",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { if (!isBusy) refreshIdentity() },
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
                // Status Banner Modul Identity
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
                                imageVector = if (isLoading || identityState.moduleAvailable) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null,
                                tint = when {
                                    isLoading -> MaterialTheme.colorScheme.primary
                                    identityState.moduleAvailable -> ThreAccentMint
                                    else -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isLoading -> "Checking Identity Module..."
                                        identityState.moduleAvailable -> "Limitless Identity Active"
                                        else -> "Unsupported Kernel"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Text(
                                    text = when {
                                        isLoading -> "Reading /sys/module/limitless/parameters"
                                        identityState.moduleAvailable -> "Ready to override kernel uname & build strings."
                                        else -> "Node /sys/module/limitless/parameters not found on this kernel."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }
                    }
                }

                // Form Editor Identity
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Kernel Identity",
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
                                                refreshIdentity()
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
                                                refreshIdentity()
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
                                            refreshIdentity()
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
