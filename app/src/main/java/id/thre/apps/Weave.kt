/*
 * NextTerm - Weave Guide, About & Documentation Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig

private enum class WeaveGuideTab(val label: String) {
    OVERVIEW("About & Info"),
    NTERM("N-Term Guide"),
    BACKUP("Back-UP Guide"),
    KIEBOARD("Kieboard Guide")
}

private data class WeaveInstructionStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val commandHint: String? = null
)

/**
 * Standalone Activity to launch Weave directly when invoked via Intent or Manifest.
 */
class WeaveActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)
        setContent {
            EnjoyTheme {
                WeaveScreen(
                    onBack = { finish() }
                )
            }
        }
    }
}

/**
 * Main Weave composable following the NextTerm screen pattern (`EnjoyTheme` + `NextBackgroundBox` + `NextCard`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeaveScreen(
    onBack: (() -> Unit)? = null,
    onOpenTerminal: (() -> Unit)? = null,
    onOpenBackup: (() -> Unit)? = null,
    onOpenKieboard: (() -> Unit)? = null
) {
    val context = LocalContext.current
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

    val versionLabel = remember(context) { resolveWeaveVersionLabel(context) }
    val packageInfoSummary = remember(context) { resolveWeavePackageSummary(context) }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var selectedTab by remember { mutableStateOf(WeaveGuideTab.OVERVIEW) }

    val nTermFeatures = remember {
        listOf(
            "Multi-Session Shell: Up to 3 terminal session tabs (su / sh) with command history (hstr) that can be saved and reloaded.",
            "Integrated Split File Manager: Term Only, Dual Panel (Left-Right / Top-Bottom), and Fullscreen FM modes (create, rename, delete, chmod, hide/show).",
            "Universal APK / Split / OBB Installer (apk): Install .apk, .apks, .apkm, .xapk, batch folders, and automatic OBB placement.",
            "Direct Partition Image Flasher & Root Text Editor: Flash .img files to boot/recovery partitions (with A/B slot detection & backup) and edit system files via root."
        )
    }

    val nTermSteps = remember {
        listOf(
            WeaveInstructionStep(
                stepNumber = 1,
                title = "Open Terminal Session & Grant Root Access",
                description = "Enter the N-Term screen, open a new tab if needed (up to 3 tabs), and run the root shell (su) to access system directories or root utilities.",
                commandHint = "su"
            ),
            WeaveInstructionStep(
                stepNumber = 2,
                title = "Use the Split File Manager",
                description = "Switch to Split or Fullscreen File Manager mode to browse directories, adjust permissions (chmod), extract .zip archives, or open text files in the root editor."
            ),
            WeaveInstructionStep(
                stepNumber = 3,
                title = "Install APK / Split / OBB via CLI",
                description = "Use the apk command in the terminal to install standalone packages, split bundles (XAPK/APKM/APKS), or batch-install a directory along with OBB files.",
                commandHint = "apk --help"
            ),
            WeaveInstructionStep(
                stepNumber = 4,
                title = "Manage Command History (hstr)",
                description = "Open your saved command history to quickly reload frequently used commands and shell scripts."
            )
        )
    }

    val backupSteps = remember {
        listOf(
            WeaveInstructionStep(
                stepNumber = 1,
                title = "Open Back-UP Module & Grant Root Permission",
                description = "Open the Back-UP screen from the NextTerm home hub. Make sure your device has root access (su) and internal storage is accessible.",
                commandHint = "/sdcard/NextTerm/Back-UP/"
            ),
            WeaveInstructionStep(
                stepNumber = 2,
                title = "Select Target App & Create a Backup",
                description = "Search for an app in the installed apps list, open the item options menu, and select the components to back up (APK, data, media, or OBB)."
            ),
            WeaveInstructionStep(
                stepNumber = 3,
                title = "Restore or Manage Backup Archives",
                description = "Switch to the backup archives tab to inspect timestamps and app versions, restore applications, or clean up older archives."
            ),
            WeaveInstructionStep(
                stepNumber = 4,
                title = "Check Freeze / Archive Status",
                description = "Review app states in the list (including frozen or archived apps) before restoring to prevent version mismatches."
            )
        )
    }

    val kieboardFeatures = remember {
        listOf(
            "Lightweight AOSP-Style IME (id.thre.kieboard): Fast, responsive keyboard engineered specifically for terminal workflows and everyday typing.",
            "Terminal Extra Keys with LED Toggles: Two dedicated rows (Esc, Ctrl, Alt, Shift, Tab, Del, Home, End, PgUp, PgDn, and Arrow keys) with active mint LED indicators on modifier keys.",
            "Spacebar Trackpad & Quick Gestures: Slide across the spacebar to move the cursor precisely, long-press Enter to toggle Extra Keys, and long-press comma (,) for instant settings.",
            "EnjoyTheme & Custom Wallpaper Support: Syncs with Dynamic Monet, AMOLED dark mode, Enjoy borders, custom key radii, custom number rows, and cropped background wallpapers."
        )
    }

    val kieboardSteps = remember {
        listOf(
            WeaveInstructionStep(
                stepNumber = 1,
                title = "Enable & Select Kieboard in Android Settings",
                description = "Open Kieboard Settings, enable Kieboard under System → Languages & Input → On-screen Keyboard, then switch your active input method to Kieboard.",
                commandHint = "Settings → System → Keyboard → Kieboard"
            ),
            WeaveInstructionStep(
                stepNumber = 2,
                title = "Toggle Terminal Extra Keys On the Fly",
                description = "Enable Extra Keys in Kieboard Settings or long-press the Enter key anytime to show or hide the 2-row terminal shortcut bar (Ctrl, Alt, Shift, Esc, Tab, Arrows)."
            ),
            WeaveInstructionStep(
                stepNumber = 3,
                title = "Use Modifier Toggles, Popups & Spacebar Trackpad",
                description = "Tap Ctrl, Alt, or Shift on the extra row to latch modifiers (indicated by a glowing green LED) for shortcuts like Ctrl+C or Ctrl+Z. Slide on the spacebar to move the cursor, or long-press '.' and symbols for quick character popups.",
                commandHint = "Ctrl + C  •  Ctrl + D  •  Ctrl + Z"
            ),
            WeaveInstructionStep(
                stepNumber = 4,
                title = "Customize Theme, Layout & Wallpaper",
                description = "Long-press the comma (,) key to open Kieboard Settings directly and customize key borders (Enjoy / Kieboard), custom number rows, keyboard height, or cropped wallpapers."
            )
        )
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSimpleTopBar(
                    title = "linex Project",
                    subtitle = "About, Developer & Usage Guide",
                    pillBorder = cardBorder,
                    onBack = onBack ?: {
                        context.findWeaveActivity()?.finish()
                        Unit
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = navBarPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    WeaveHeroCard(
                        versionLabel = versionLabel,
                        packageInfoSummary = packageInfoSummary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint
                    )
                }

                item {
                    WeaveTabSelectorRow(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        contentTint = contentTint
                    )
                }

                when (selectedTab) {
                    WeaveGuideTab.OVERVIEW -> {
                        item {
                            WeaveSectionCard(
                                title = "About the Application",
                                icon = Icons.Filled.Info,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Weave is the central documentation, information, and usage guide hub inside the FE Menu. It helps you explore core features, root terminal workflows, app backup/restore management, and Kieboard shortcuts without leaving the EnjoyTheme interface.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subTint
                                )
                                Spacer(Modifier.height(10.dp))
                                WeaveInfoRow(
                                    label = "Application Name",
                                    value = "FE Menu 2026",
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                WeaveInfoRow(
                                    label = "App Version",
                                    value = versionLabel,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                WeaveInfoRow(
                                    label = "Build / Package",
                                    value = packageInfoSummary,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                WeaveInfoRow(
                                    label = "FE Modules",
                                    value = "N-Term • Back-UP • Kieboard",
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                            }
                        }

                        item {
                            WeaveSectionCard(
                                title = "Developer & License",
                                icon = Icons.Filled.Groups,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Developed by ThRE Team as part of the NextTerm Android system utility suite.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentTint,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Copyright © 2026 ThRE Team. All interface components on this screen adapt dynamically to EnjoyTheme visual settings (including Dark Mode, AMOLED Black, dynamic borders, and custom wallpapers).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }

                        item {
                            WeaveQuickActionsCard(
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                onOpenTerminal = onOpenTerminal,
                                onOpenBackup = onOpenBackup,
                                onOpenKieboard = onOpenKieboard,
                                onJumpToNTermGuide = { selectedTab = WeaveGuideTab.NTERM },
                                onJumpToBackupGuide = { selectedTab = WeaveGuideTab.BACKUP },
                                onJumpToKieboardGuide = { selectedTab = WeaveGuideTab.KIEBOARD }
                            )
                        }
                    }

                    WeaveGuideTab.NTERM -> {
                        item {
                            WeaveSectionCard(
                                title = "N-Term Feature Overview",
                                icon = Icons.Filled.Terminal,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    nTermFeatures.forEach { feature ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = ThreAccentMint,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = feature,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            WeaveGuideStepsCard(
                                title = "How to Use N-Term",
                                subtitle = "Step-by-step workflow for shell sessions, split file manager, and CLI tools",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                iconTint = ThreAccentBlue,
                                steps = nTermSteps,
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                actionLabel = if (onOpenTerminal != null) "Open N-Term" else null,
                                onActionClick = onOpenTerminal
                            )
                        }
                    }

                    WeaveGuideTab.BACKUP -> {
                        item {
                            WeaveSectionCard(
                                title = "Back-UP Module Overview",
                                icon = Icons.Filled.Archive,
                                iconTint = ThreAccentOrange,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Back-UP (NextBackup) lets you back up and restore installed applications along with their associated components to /sdcard/NextTerm/Back-UP/.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subTint
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Ensure root access (su) is granted when backing up or restoring application data so operations complete without system permission restrictions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentTint
                                )
                            }
                        }

                        item {
                            WeaveGuideStepsCard(
                                title = "How to Use Back-UP",
                                subtitle = "Workflow for backing up, restoring, and managing app archives",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                iconTint = ThreAccentOrange,
                                steps = backupSteps,
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                actionLabel = if (onOpenBackup != null) "Open Back-UP" else null,
                                onActionClick = onOpenBackup
                            )
                        }
                    }

                    WeaveGuideTab.KIEBOARD -> {
                        item {
                            WeaveSectionCard(
                                title = "Kieboard Feature Overview",
                                icon = Icons.Filled.Keyboard,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    kieboardFeatures.forEach { feature ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = ThreAccentMint,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = feature,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            WeaveGuideStepsCard(
                                title = "How to Use Kieboard",
                                subtitle = "Setup, terminal extra keys, spacebar trackpad, and visual customization",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                iconTint = ThreAccentMint,
                                steps = kieboardSteps,
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                actionLabel = if (onOpenKieboard != null) "Open Kieboard Settings" else null,
                                onActionClick = onOpenKieboard
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaveHeroCard(
    versionLabel: String,
    packageInfoSummary: String,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weave",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Documentation",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = versionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = ThreAccentMint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Dev: ThRE Team • $packageInfoSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = subTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WeaveTabSelectorRow(
    selectedTab: WeaveGuideTab,
    onSelectTab: (WeaveGuideTab) -> Unit,
    contentTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WeaveGuideTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            FilterChip(
                selected = selected,
                onClick = { onSelectTab(tab) },
                label = {
                    Text(
                        text = tab.label,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    labelColor = contentTint
                )
            )
        }
    }
}

@Composable
private fun WeaveSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    content: @Composable () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentTint
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            content()
        }
    }
}

@Composable
private fun WeaveGuideStepsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    steps: List<WeaveInstructionStep>,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    var expandedStep by remember(steps) { mutableIntStateOf(steps.firstOrNull()?.stepNumber ?: 1) }

    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentTint
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            steps.forEach { step ->
                val isExpanded = expandedStep == step.stepNumber
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            expandedStep = if (isExpanded) -1 else step.stepNumber
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${step.stepNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = subTint
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                                step.commandHint?.let { hint ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ) {
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp
                                            ),
                                            color = ThreAccentMint,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onActionClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WeaveQuickActionsCard(
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onOpenTerminal: (() -> Unit)?,
    onOpenBackup: (() -> Unit)?,
    onOpenKieboard: (() -> Unit)?,
    onJumpToNTermGuide: () -> Unit,
    onJumpToBackupGuide: () -> Unit,
    onJumpToKieboardGuide: () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Module Guides & Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentTint
            )
            Text(
                text = "Jump straight into step-by-step guides or launch N-Term, Back-UP, and Kieboard.",
                style = MaterialTheme.typography.bodySmall,
                color = subTint
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onJumpToNTermGuide,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("N-Term", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onJumpToBackupGuide,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Back-UP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onJumpToKieboardGuide,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Kieboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (onOpenTerminal != null || onOpenBackup != null || onOpenKieboard != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenTerminal != null) {
                        Button(
                            onClick = onOpenTerminal,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Open N-Term", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onOpenBackup != null) {
                        Button(
                            onClick = onOpenBackup,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Open Back-UP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onOpenKieboard != null) {
                        Button(
                            onClick = onOpenKieboard,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Open Kieboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaveInfoRow(
    label: String,
    value: String,
    contentTint: Color,
    subTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = subTint
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private tailrec fun Context.findWeaveActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWeaveActivity()
    else -> null
}

private fun resolveWeaveVersionLabel(context: Context): String {
    val resId = context.resources.getIdentifier("thre_version_label", "string", context.packageName)
    if (resId != 0) {
        val fromRes = runCatching { context.getString(resId) }.getOrNull()
        if (!fromRes.isNullOrBlank()) return fromRes
    }
    val buildConfigTag = runCatching {
        val clazz = Class.forName("${context.packageName}.BuildConfig")
        clazz.getField("GIT_TAG_COMMIT").get(null) as? String
    }.getOrNull()
    if (!buildConfigTag.isNullOrBlank()) return buildConfigTag

    val pkgInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    return pkgInfo?.versionName?.takeIf { it.isNotBlank() } ?: "v1.0.0"
}

private fun resolveWeavePackageSummary(context: Context): String {
    val pkgInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pkgInfo?.longVersionCode?.toString()
    } else {
        @Suppress("DEPRECATION")
        pkgInfo?.versionCode?.toString()
    } ?: "1"
    return "${context.packageName} (#$code)"
}
