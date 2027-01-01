/*
 * NextBackupRestoreScreen - KernelSU Next Backup & Restore sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ksuApp
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import com.topjohnwu.superuser.ShellUtils
import com.topjohnwu.superuser.io.SuFile
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val NEXT_BACKUP_BUSYBOX = "/data/adb/ksu/bin/busybox"

private suspend fun nextBackupModulesToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    val modulesDir = SuFile("/data/adb/modules")
    if (modulesDir.listFiles()?.isEmpty() != false) return@withContext false

    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val tmpPath = "${ksuApp.cacheDir}/modules_backup_$timestamp.tar"

    val tarCmd = "$NEXT_BACKUP_BUSYBOX tar -cpf '$tmpPath' -C /data/adb/modules \$(ls /data/adb/modules)"
    if (!ShellUtils.fastCmdResult(tarCmd)) return@withContext false

    return@withContext try {
        SuFile(tmpPath).newInputStream().use { input ->
            ksuApp.contentResolver.openOutputStream(uri)?.use { out ->
                input.copyTo(out)
            }
        }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    } finally {
        SuFile(tmpPath).delete()
    }
}

private suspend fun nextBackupAllowlistToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    if (!SuFile("/data/adb/ksu/.allowlist").exists()) return@withContext false

    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val tmpPath = "${ksuApp.cacheDir}/allowlist_backup_$timestamp.tar"

    val tarCmd = "$NEXT_BACKUP_BUSYBOX tar -cpf '$tmpPath' -C /data/adb/ksu .allowlist"
    if (!ShellUtils.fastCmdResult(tarCmd)) return@withContext false

    return@withContext try {
        SuFile(tmpPath).newInputStream().use { input ->
            ksuApp.contentResolver.openOutputStream(uri)?.use { out ->
                input.copyTo(out)
            }
        }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    } finally {
        SuFile(tmpPath).delete()
    }
}

private suspend fun nextRestoreModulesFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val tmpPath = "${ksuApp.cacheDir}/modules_restore_$timestamp.tar"

    try {
        ksuApp.contentResolver.openInputStream(uri)?.use { input ->
            SuFile(tmpPath).newOutputStream().use { out ->
                input.copyTo(out)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext false
    }

    val extractCmd = "mkdir -p '/data/adb/modules_update' && $NEXT_BACKUP_BUSYBOX tar -xpf '$tmpPath' -C /data/adb/modules_update"
    val result = ShellUtils.fastCmdResult(extractCmd)

    SuFile(tmpPath).delete()
    return@withContext result
}

private suspend fun nextRestoreAllowlistFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val tmpPath = "${ksuApp.cacheDir}/allowlist_restore_$timestamp.tar"

    try {
        ksuApp.contentResolver.openInputStream(uri)?.use { input ->
            SuFile(tmpPath).newOutputStream().use { out ->
                input.copyTo(out)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext false
    }

    val extractCmd = "$NEXT_BACKUP_BUSYBOX tar -xpf '$tmpPath' -C /data/adb/ksu"
    val result = ShellUtils.fastCmdResult(extractCmd)

    SuFile(tmpPath).delete()
    return@withContext result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextBackupRestoreScreen(navigator: DestinationsNavigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val snackBarHost = remember { SnackbarHostState() }
    val border = rememberNextBorder()

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    NextBackgroundBox { config ->
        val cardContainerHigh = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val cardContainer = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
        val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
        val primaryTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.primary

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.backup_restore),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = {
                ExpressiveSnackbarHost(
                    hostState = snackBarHost,
                    modifier = Modifier.padding(bottom = navBarPadding)
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { paddingValues ->
            val loadingDialog = rememberLoadingDialog()
            val context: Context = LocalContext.current
            val scope = rememberCoroutineScope()
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val softRebootAfterModuleFlash = prefs.getBoolean("soft_reboot_after_module_flash", false)

            val lastBackupType = rememberSaveable { mutableStateOf("module") }
            val lastRestoreType = rememberSaveable { mutableStateOf("module") }
            val lastBackupName = rememberSaveable { mutableStateOf("") }

            val backupSuccess = stringResource(R.string.backup_success)
            val backupFailed = stringResource(R.string.backup_failed)
            val restoreSuccess = stringResource(R.string.restore_success)
            val restoreFailed = stringResource(R.string.restore_failed)
            val rebootLabel = stringResource(R.string.reboot)

            val createBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
                val uri = result.data?.data ?: return@rememberLauncherForActivityResult
                scope.launch {
                    val ok = loadingDialog.withLoading {
                        if (lastBackupType.value == "allowlist") {
                            nextBackupAllowlistToUri(uri)
                        } else {
                            nextBackupModulesToUri(uri)
                        }
                    }
                    snackBarHost.showSnackbar(
                        message = if (ok) backupSuccess else backupFailed,
                        duration = SnackbarDuration.Short
                    )
                }
            }

            val openRestoreLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
                val uri = result.data?.data ?: return@rememberLauncherForActivityResult
                scope.launch {
                    val ok = loadingDialog.withLoading {
                        if (lastRestoreType.value == "allowlist") {
                            nextRestoreAllowlistFromUri(uri)
                        } else {
                            nextRestoreModulesFromUri(uri)
                        }
                    }
                    if (ok && lastRestoreType.value == "module") {
                        val snackResult = snackBarHost.showSnackbar(
                            message = restoreSuccess,
                            actionLabel = rebootLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (snackResult == SnackbarResult.ActionPerformed) {
                            reboot(if (softRebootAfterModuleFlash) "soft-reboot" else "")
                        }
                    } else {
                        snackBarHost.showSnackbar(
                            message = if (ok) restoreSuccess else restoreFailed,
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }

            val bottomBarScrollConnection = scrollState?.let {
                rememberScrollConnection(
                    isScrollingDown = it.isScrollingDown,
                    scrollOffset = it.scrollOffset,
                    previousScrollOffset = it.previousScrollOffset,
                    threshold = 30f
                )
            }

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
                SectionTitle(stringResource(R.string.home_module_count_plural))

                val moduleBackupShape = stackShape(isFirst = true)
                Card(
                    shape = moduleBackupShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    CenteredListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = cardContainerHigh,
                            headlineColor = contentTint,
                            leadingIconColor = primaryTint
                        ),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = null,
                                tint = primaryTint,
                                modifier = Modifier.let {
                                    if (config.hasCustomBg) it.enjoyIconBrush(border) else it
                                }
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.module_backup),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        },
                        modifier = Modifier
                            .clip(moduleBackupShape)
                            .clickable {
                                val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                val suggested = "modules_backup_$ts.tar"
                                lastBackupName.value = suggested
                                lastBackupType.value = "module"
                                createBackupLauncher.launch(
                                    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "application/x-tar"
                                        putExtra(Intent.EXTRA_TITLE, suggested)
                                    }
                                )
                            }
                    )
                }

                val moduleRestoreShape = stackShape(isLast = true)
                Card(
                    shape = moduleRestoreShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    CenteredListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = cardContainer,
                            headlineColor = contentTint,
                            leadingIconColor = contentTint
                        ),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.let {
                                    if (config.hasCustomBg) it.enjoyIconBrush(border) else it
                                }
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.module_restore),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        },
                        modifier = Modifier
                            .clip(moduleRestoreShape)
                            .clickable {
                                lastRestoreType.value = "module"
                                openRestoreLauncher.launch(
                                    Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "application/x-tar"
                                    }
                                )
                            }
                    )
                }

                SectionTitle(stringResource(R.string.section_allowlist))

                val allowlistBackupShape = stackShape(isFirst = true)
                Card(
                    shape = allowlistBackupShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    CenteredListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = cardContainerHigh,
                            headlineColor = contentTint,
                            leadingIconColor = primaryTint
                        ),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = null,
                                tint = primaryTint,
                                modifier = Modifier.let {
                                    if (config.hasCustomBg) it.enjoyIconBrush(border) else it
                                }
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.allowlist_backup),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        },
                        modifier = Modifier
                            .clip(allowlistBackupShape)
                            .clickable {
                                val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                val suggested = "allowlist_backup_$ts.tar"
                                lastBackupName.value = suggested
                                lastBackupType.value = "allowlist"
                                createBackupLauncher.launch(
                                    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "application/x-tar"
                                        putExtra(Intent.EXTRA_TITLE, suggested)
                                    }
                                )
                            }
                    )
                }

                val allowlistRestoreShape = stackShape(isLast = true)
                Card(
                    shape = allowlistRestoreShape,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    CenteredListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = cardContainer,
                            headlineColor = contentTint,
                            leadingIconColor = contentTint
                        ),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.let {
                                    if (config.hasCustomBg) it.enjoyIconBrush(border) else it
                                }
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.allowlist_restore),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        },
                        modifier = Modifier
                            .clip(allowlistRestoreShape)
                            .clickable {
                                lastRestoreType.value = "allowlist"
                                openRestoreLauncher.launch(
                                    Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "application/x-tar"
                                    }
                                )
                            }
                    )
                }
            }
        }
    }
}