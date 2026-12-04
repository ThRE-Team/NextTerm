/*
 *  NextTerm - ThRE Apps Host Launcher Activity
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.thre.apps.EditTextScreen
import id.thre.apps.NextBackupScreen
import id.thre.apps.WeaveActivity
import id.thre.kieboard.KieboardScreen
import id.thre.term.NTermScreenStandalone
import id.thre.ui.EnjoyCustomizationSection
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private enum class ScreenRoute {
    HOME,
    TERMINAL,
    BACKUP,
    KIEBOARD,
    EDITTEXT
}

class Activity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                var currentRoute by remember { mutableStateOf(ScreenRoute.HOME) }

                BackHandler(enabled = currentRoute != ScreenRoute.HOME) {
                    currentRoute = ScreenRoute.HOME
                }

                when (currentRoute) {
                    ScreenRoute.HOME -> {
                        MainThemeHomeScreen(
                            onOpenTerminal = { currentRoute = ScreenRoute.TERMINAL },
                            onOpenBackup = { currentRoute = ScreenRoute.BACKUP },
                            onOpenKieboard = { currentRoute = ScreenRoute.KIEBOARD },
                            onOpenEditText = { currentRoute = ScreenRoute.EDITTEXT }
                        )
                    }

                    ScreenRoute.TERMINAL -> {
                        NTermScreenStandalone(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }

                    ScreenRoute.BACKUP -> {
                        NextBackupScreen(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }

                    ScreenRoute.KIEBOARD -> {
                        KieboardScreen(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }

                    ScreenRoute.EDITTEXT -> {
                        EditTextScreen(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveTagCommitVersion(context: Context): String {
    val resId = context.resources.getIdentifier("thre_version_label", "string", context.packageName)
    if (resId != 0) {
        val fromRes = runCatching { context.getString(resId) }.getOrNull()
        if (!fromRes.isNullOrBlank()) return fromRes
    }

    val buildConfigTag = runCatching {
        val clazz = Class.forName("${context.packageName}.BuildConfig")
        clazz.getField("GIT_TAG_COMMIT").get(null) as? String
    }.getOrNull()?.takeIf { it.isNotBlank() }

    if (buildConfigTag != null) return buildConfigTag

    return runCatching {
        @Suppress("DEPRECATION")
        val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val vName = pInfo.versionName ?: "1.0"
        @Suppress("DEPRECATION")
        val vCode = pInfo.longVersionCode
        "$vName ($vCode)"
    }.getOrDefault("1.0")
}

private fun executeRootReboot(reason: String?): Boolean {
    val cmd = if (reason.isNullOrEmpty()) {
        "svc power reboot || reboot"
    } else if (reason == "soft-reboot") {
        "setprop ctl.restart surfaceflinger; setprop ctl.restart zygote"
    } else {
        "svc power reboot $reason || reboot $reason"
    }
    return runCatching {
        val proc = ProcessBuilder("su", "-c", cmd).start()
        proc.waitFor() == 0
    }.getOrDefault(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainHomeTopBar(
    versionSubtitle: String,
    pillBorder: BorderStroke?,
    onMinimizeClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = rememberNextVisualConfig()
    val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    val pillContentColor = if (config.hasCustomBg) {
        Color.White
    } else {
        contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
    }
    val effectiveMenuBorder = pillBorder ?: BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    val logoResId = remember(context) {
        val id = context.resources.getIdentifier("ic_thre_nod", "drawable", context.packageName)
        if (id != 0) id else android.R.drawable.sym_def_app_icon
    }

    TopAppBar(
        title = {
            val density = LocalDensity.current
            var textBlockHeightDp by remember { mutableStateOf(36.dp) }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = logoResId),
                    contentDescription = "NextTerm Logo",
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(textBlockHeightDp)
                )
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        if (size.height > 0) {
                            textBlockHeightDp = with(density) { size.height.toDp() }
                        }
                    }
                ) {
                    Text(
                        text = "NextTerm",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (versionSubtitle.isNotEmpty()) {
                        Text(
                            text = versionSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.hasCustomBg) {
                                Color.White.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        actions = {
            Surface(
                shape = CircleShape,
                color = pillColor,
                contentColor = pillContentColor,
                border = pillBorder,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    IconButton(
                        onClick = onMinimizeClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Minimize",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    var showRebootMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showRebootMenu = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PowerSettingsNew,
                                contentDescription = "Advanced Reboot",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showRebootMenu,
                            onDismissRequest = { showRebootMenu = false },
                            shape = RoundedCornerShape(16.dp),
                            border = effectiveMenuBorder,
                            containerColor = if (config.hasCustomBg) {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                    alpha = config.surfaceOpacity.coerceIn(0.70f, 0.96f)
                                )
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                            val rebootOptions = buildList {
                                add("Reboot" to null)
                                add("Soft Reboot" to "soft-reboot")
                                @Suppress("DEPRECATION")
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                                    add("Userspace Reboot" to "userspace")
                                }
                                add("Recovery" to "recovery")
                                add("Bootloader" to "bootloader")
                                add("Download" to "download")
                                add("EDL" to "edl")
                            }

                            rebootOptions.forEach { (label, reason) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        showRebootMenu = false
                                        scope.launch(Dispatchers.IO) {
                                            val ok = executeRootReboot(reason)
                                            if (!ok) {
                                                launch(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        "Root access required for $label",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onCloseClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close App",
                            modifier = Modifier.size(20.dp)
                        )
                    }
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

@Composable
private fun ModuleGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    contentTint: Color,
    subTint: Color,
    cardBorder: BorderStroke?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainThemeHomeScreen(
    onOpenTerminal: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenKieboard: () -> Unit,
    onOpenEditText: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val versionTag = remember(context) { resolveTagCommitVersion(context) }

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
                MainHomeTopBar(
                    versionSubtitle = versionTag,
                    pillBorder = cardBorder,
                    onMinimizeClick = { activity?.moveTaskToBack(true) },
                    onCloseClick = { activity?.finishAndRemoveTask() }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Baris 1: N-Term & Back-UP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleGridCard(
                        title = "N-Term",
                        subtitle = "Root shell & split FM",
                        icon = Icons.Filled.Terminal,
                        iconTint = ThreAccentBlue,
                        contentTint = contentTint,
                        subTint = subTint,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTerminal
                    )

                    ModuleGridCard(
                        title = "Back-UP",
                        subtitle = "App & data backup",
                        icon = Icons.Filled.Archive,
                        iconTint = ThreAccentOrange,
                        contentTint = contentTint,
                        subTint = subTint,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBackup
                    )
                }

                // Baris 2: Kieboard & EditText
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleGridCard(
                        title = "Kieboard",
                        subtitle = "IME & extra keys",
                        icon = Icons.Filled.Keyboard,
                        iconTint = ThreAccentMint,
                        contentTint = contentTint,
                        subTint = subTint,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenKieboard
                    )

                    ModuleGridCard(
                        title = "EditText",
                        subtitle = "Root text & patch editor",
                        icon = Icons.AutoMirrored.Filled.Notes,
                        iconTint = ThreAccentBlue,
                        contentTint = contentTint,
                        subTint = subTint,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenEditText
                    )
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
                        onClick = {
                            context.startActivity(Intent(context, WeaveActivity::class.java))
                        },
                        shape = CircleShape,
                        border = cardBorder,
                        color = if (bgConfig.hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = bgConfig.surfaceOpacity)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = contentTint
                    ) {
                        Text(
                            text = "linex Project",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}
