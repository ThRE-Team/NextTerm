/*
 * NextBackup - Root App Backup, Restore & Installer Spoofer
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSearchTopBar
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextCornerRadius
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BACKUP_DIR = "/sdcard/NextTerm/Back-UP/"

private object SuExecutor {
    @Volatile
    private var cachedSuArgs: Array<String>? = null

    private fun testCommand(args: Array<String>): Boolean {
        var proc: Process? = null
        var os: DataOutputStream? = null
        return try {
            proc = Runtime.getRuntime().exec(args)
            os = DataOutputStream(proc.outputStream)
            os.writeBytes("id\nexit\n")
            os.flush()
            proc.waitFor() == 0
        } catch (_: Exception) {
            false
        } finally {
            runCatching { os?.close() }
            runCatching { proc?.destroy() }
        }
    }

    fun resolveArgs(forceRecheck: Boolean = false): Array<String> {
        if (!forceRecheck) {
            cachedSuArgs?.let { return it }
        }
        val chosen = when {
            testCommand(arrayOf("su", "-M")) -> arrayOf("su", "-M")
            else -> arrayOf("su")
        }
        cachedSuArgs = chosen
        return chosen
    }

    fun openShell(forceRecheck: Boolean = false): Process {
        return Runtime.getRuntime().exec(resolveArgs(forceRecheck))
    }
}

data class AppModel(
    val appName: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Int
)

private data class BackupHistoryEntry(
    val timeStamp: String,
    val versionName: String,
    val hasApk: Boolean,
    val hasData: Boolean,
    val hasMedia: Boolean,
    val hasObb: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextBackupScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    val cardBorder = rememberNextBorder()
    val config = rememberNextVisualConfig()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var isShowingArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<AppModel>>(emptyList()) }
    var archivedApps by remember { mutableStateOf<List<AppModel>>(emptyList()) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var loadingMessage by remember { mutableStateOf<String?>(null) }

    var showStoragePermissionDialog by remember { mutableStateOf(false) }
    var showRootDeniedDialog by remember { mutableStateOf(false) }

    var selectedAppForBackup by remember { mutableStateOf<AppModel?>(null) }
    var selectedPkgForHistory by remember { mutableStateOf<String?>(null) }
    var historyListForPkg by remember { mutableStateOf<List<BackupHistoryEntry>>(emptyList()) }
    var selectedHistoryAction by remember { mutableStateOf<Pair<String, BackupHistoryEntry>?>(null) }
    var selectedRestoreEntry by remember { mutableStateOf<Pair<String, BackupHistoryEntry>?>(null) }
    var selectedDeleteConfirm by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showSpoofRebootDialog by remember { mutableStateOf<String?>(null) }

    fun refreshAllData() {
        scope.launch {
            isInitialLoading = true
            val hasRoot = withContext(Dispatchers.IO) { checkRootAvailable() }
            if (!hasRoot) {
                isInitialLoading = false
                showRootDeniedDialog = true
                return@launch
            }
            showRootDeniedDialog = false
            val (installed, archived) = withContext(Dispatchers.IO) {
                loadInstalledAppsList(context) to loadArchivedBackupsList()
            }
            installedApps = installed
            archivedApps = archived
            isInitialLoading = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                    showStoragePermissionDialog = true
                } else {
                    showStoragePermissionDialog = false
                    refreshAllData()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeList = remember(isShowingArchived, installedApps, archivedApps, searchQuery) {
        val base = if (isShowingArchived) archivedApps else installedApps
        if (searchQuery.isBlank()) base
        else base.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSearchTopBar(
                    title = "Back-UP",
                    searchText = searchQuery,
                    onSearchTextChange = { searchQuery = it },
                    onClearClick = { searchQuery = "" },
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { refreshAllData() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = navBarPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NextBackupModeSelector(
                        isShowingArchived = isShowingArchived,
                        installedCount = installedApps.size,
                        archivedCount = archivedApps.size,
                        border = cardBorder,
                        onSelectMode = { archived ->
                            if (isShowingArchived != archived) {
                                isShowingArchived = archived
                                if (!archived) refreshAllData()
                            }
                        }
                    )
                }

                if (isInitialLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                } else if (activeList.isEmpty()) {
                    item {
                        NextCard(
                            cornerRadius = rememberNextCornerRadius(20.dp),
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isShowingArchived) Icons.Filled.FolderOpen else Icons.Filled.PhoneAndroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (isShowingArchived) "No Backup Archives Found" else "No User Apps Found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isShowingArchived) {
                                        "Backup files stored in $BACKUP_DIR will appear here."
                                    } else {
                                        "Installed user applications will appear here."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = activeList,
                        key = { "${isShowingArchived}_${it.packageName}" }
                    ) { app ->
                        NextBackupAppItemCard(
                            app = app,
                            isArchivedMode = isShowingArchived,
                            border = cardBorder,
                            onCardClick = {
                                if (!isShowingArchived) {
                                    selectedAppForBackup = app
                                } else {
                                    scope.launch {
                                        val entries = withContext(Dispatchers.IO) {
                                            loadHistoryEntriesForPackage(app.packageName)
                                        }
                                        if (entries.isEmpty()) {
                                            Toast.makeText(context, "No backup history files found.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            selectedPkgForHistory = app.packageName
                                            historyListForPkg = entries
                                        }
                                    }
                                }
                            },
                            onMenuAction = { action ->
                                val pkg = app.packageName
                                when (action) {
                                    "Delete All Backup Files" -> {
                                        scope.launch {
                                            loadingMessage = "Destroying all archives..."
                                            withContext(Dispatchers.IO) {
                                                deleteAllBackupsWithoutRoot(pkg)
                                            }
                                            loadingMessage = null
                                            Toast.makeText(
                                                context,
                                                "All backups for ${app.appName} successfully cleaned!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            refreshAllData()
                                        }
                                    }
                                    "Spoof Installer" -> {
                                        scope.launch {
                                            loadingMessage = "Spoofing installer for ${app.appName}..."
                                            val success = withContext(Dispatchers.IO) {
                                                spoofPlayStoreInstaller(pkg)
                                            }
                                            loadingMessage = null
                                            if (success) {
                                                showSpoofRebootDialog = app.appName
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Failed to spoof installer for ${app.appName}!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                    else -> {
                                        scope.launch {
                                            loadingMessage = "Executing action: $action..."
                                            val success = withContext(Dispatchers.IO) {
                                                executeSystemToolAction(context, action, pkg)
                                            }
                                            loadingMessage = null
                                            if (action != "App Info") {
                                                Toast.makeText(
                                                    context,
                                                    "$action ${app.appName}${if (success) " Success!" else " Failed!"}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            refreshAllData()
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showStoragePermissionDialog) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
            title = { Text("Storage Access Required", fontWeight = FontWeight.Bold) },
            text = {
                Text("This app requires All Files Access permission to manage backup archive files on your external storage.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                addCategory("android.intent.category.DEFAULT")
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    }
                ) {
                    Text("ALLOW", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onBack) {
                    Text("EXIT")
                }
            }
        )
    }

    if (showRootDeniedDialog) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Root Access Denied!", fontWeight = FontWeight.Bold) },
            text = {
                Text("ThRE Backup requires Root (SU) access to read system data and perform compression. Please grant root access in your Magisk/KSU/APatch manager.")
            },
            confirmButton = {
                TextButton(onClick = { refreshAllData() }) {
                    Text("RETRY", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onBack) {
                    Text("EXIT")
                }
            }
        )
    }

    selectedAppForBackup?.let { app ->
        val pkgName = app.packageName
        val hasMedia = remember(pkgName) {
            File("/sdcard/Android/data/$pkgName").let { it.exists() && it.isDirectory }
        }
        val hasObb = remember(pkgName) {
            File("/sdcard/Android/obb/$pkgName").let { it.exists() && it.isDirectory }
        }

        var checkApk by remember { mutableStateOf(true) }
        var checkData by remember { mutableStateOf(true) }
        var checkMedia by remember { mutableStateOf(hasMedia) }
        var checkObb by remember { mutableStateOf(hasObb) }

        AlertDialog(
            onDismissRequest = { selectedAppForBackup = null },
            title = {
                Text(
                    text = "Backup: ${app.appName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BackupCheckRow(
                        label = "APK (Includes Split APK)",
                        checked = checkApk,
                        enabled = true,
                        onCheckedChange = { checkApk = it }
                    )
                    BackupCheckRow(
                        label = "Primary Data (/data/data/)",
                        checked = checkData,
                        enabled = true,
                        onCheckedChange = { checkData = it }
                    )
                    BackupCheckRow(
                        label = "Internal Data ${if (hasMedia) "(Media/sdcard)" else "(Not Available)"}",
                        checked = checkMedia,
                        enabled = hasMedia,
                        onCheckedChange = {
                            if (!hasMedia) {
                                Toast.makeText(context, "This app does not have Internal Data!", Toast.LENGTH_SHORT).show()
                            } else {
                                checkMedia = it
                            }
                        }
                    )
                    BackupCheckRow(
                        label = "Game OBB Files ${if (hasObb) "(Available)" else "(Not Available)"}",
                        checked = checkObb,
                        enabled = hasObb,
                        onCheckedChange = {
                            if (!hasObb) {
                                Toast.makeText(context, "This app does not have Game OBB files!", Toast.LENGTH_SHORT).show()
                            } else {
                                checkObb = it
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedAppForBackup = null
                        scope.launch {
                            loadingMessage = "Backing up ${app.appName}..."
                            val success = withContext(Dispatchers.IO) {
                                BackupEngine.backupApp(context, pkgName, checkApk, checkData, checkMedia, checkObb)
                            }
                            loadingMessage = null
                            Toast.makeText(
                                context,
                                if (success) "Backup Successful!" else "Backup Failed!",
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshAllData()
                        }
                    }
                ) {
                    Text("START BACKUP", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAppForBackup = null }) {
                    Text("CANCEL")
                }
            }
        )
    }

    selectedPkgForHistory?.let { pkgName ->
        AlertDialog(
            onDismissRequest = { selectedPkgForHistory = null },
            title = {
                Text("Select Backup History", fontWeight = FontWeight.Bold)
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(historyListForPkg) { entry ->
                        val componentsInfo = buildString {
                            if (entry.hasApk) append("[APK] ")
                            if (entry.hasData) append("[Data] ")
                            if (entry.hasMedia) append("[Internal] ")
                            if (entry.hasObb) append("[OBB]")
                        }.trim()

                        Surface(
                            onClick = {
                                selectedPkgForHistory = null
                                selectedHistoryAction = pkgName to entry
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Date: ${entry.timeStamp}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Version: v${entry.versionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (componentsInfo.isNotEmpty()) {
                                    Text(
                                        text = "Components: $componentsInfo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedPkgForHistory = null }) {
                    Text("CANCEL")
                }
            }
        )
    }

    selectedHistoryAction?.let { (pkgName, entry) ->
        AlertDialog(
            onDismissRequest = { selectedHistoryAction = null },
            title = {
                Text(
                    text = "Date: ${entry.timeStamp}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = {
                            selectedHistoryAction = null
                            selectedRestoreEntry = pkgName to entry
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "1. Restore Components",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            selectedHistoryAction = null
                            selectedDeleteConfirm = pkgName to entry.timeStamp
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "2. Delete This Backup Archive",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedHistoryAction = null }) {
                    Text("CANCEL")
                }
            }
        )
    }

    selectedRestoreEntry?.let { (pkgName, entry) ->
        var restoreApk by remember { mutableStateOf(entry.hasApk) }
        var restoreData by remember { mutableStateOf(entry.hasData) }
        var restoreMedia by remember { mutableStateOf(entry.hasMedia) }
        var restoreObb by remember { mutableStateOf(entry.hasObb) }

        AlertDialog(
            onDismissRequest = { selectedRestoreEntry = null },
            title = {
                Text("Select Restore Components", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BackupCheckRow(
                        label = "Restore APK ${if (entry.hasApk) "(Available)" else "(Not Available)"}",
                        checked = restoreApk,
                        enabled = entry.hasApk,
                        onCheckedChange = { if (entry.hasApk) restoreApk = it }
                    )
                    BackupCheckRow(
                        label = "Restore Primary Data ${if (entry.hasData) "(Available)" else "(Not Available)"}",
                        checked = restoreData,
                        enabled = entry.hasData,
                        onCheckedChange = { if (entry.hasData) restoreData = it }
                    )
                    BackupCheckRow(
                        label = "Restore Internal Data ${if (entry.hasMedia) "(Available)" else "(Not Available)"}",
                        checked = restoreMedia,
                        enabled = entry.hasMedia,
                        onCheckedChange = { if (entry.hasMedia) restoreMedia = it }
                    )
                    BackupCheckRow(
                        label = "Restore OBB Files ${if (entry.hasObb) "(Available)" else "(Not Available)"}",
                        checked = restoreObb,
                        enabled = entry.hasObb,
                        onCheckedChange = { if (entry.hasObb) restoreObb = it }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedRestoreEntry = null
                        scope.launch {
                            loadingMessage = "Restoring selected components..."
                            val success = withContext(Dispatchers.IO) {
                                performRestoreWithPermissions(
                                    pkgName = pkgName,
                                    timeStamp = entry.timeStamp,
                                    restoreApk = restoreApk,
                                    restoreData = restoreData,
                                    restoreMedia = restoreMedia,
                                    restoreObb = restoreObb
                                )
                            }
                            loadingMessage = null
                            Toast.makeText(
                                context,
                                if (success) "Restore Components & Permissions Success!" else "Restore Failed!",
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshAllData()
                        }
                    }
                ) {
                    Text("START RESTORE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRestoreEntry = null }) {
                    Text("BACK")
                }
            }
        )
    }

    selectedDeleteConfirm?.let { (pkgName, timeStamp) ->
        AlertDialog(
            onDismissRequest = { selectedDeleteConfirm = null },
            title = { Text("Confirm Deletion", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to permanently delete the backup archive from $timeStamp?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDeleteConfirm = null
                        scope.launch {
                            loadingMessage = "Deleting backup archive..."
                            val success = withContext(Dispatchers.IO) {
                                BackupEngine.deleteBackup(pkgName, timeStamp)
                            }
                            loadingMessage = null
                            Toast.makeText(
                                context,
                                if (success) "Archive successfully deleted!" else "Failed to delete archive!",
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshAllData()
                        }
                    }
                ) {
                    Text("YES, DELETE", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDeleteConfirm = null }) {
                    Text("CANCEL")
                }
            }
        )
    }

    loadingMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(text = msg, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {}
        )
    }

    showSpoofRebootDialog?.let { appName ->
        AlertDialog(
            onDismissRequest = { showSpoofRebootDialog = null },
            title = { Text("Spoof Installer Applied", fontWeight = FontWeight.Bold) },
            text = {
                Text("Installer & initiator for $appName updated to Google Play Store. Reboot now so PackageManager reloads packages.xml cleanly?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSpoofRebootDialog = null
                        scope.launch(Dispatchers.IO) {
                            runCatching {
                                Runtime.getRuntime().exec(arrayOf("su", "-c", "reboot")).waitFor()
                            }
                        }
                    }
                ) {
                    Text("REBOOT NOW", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpoofRebootDialog = null }) {
                    Text("LATER")
                }
            }
        )
    }
}

@Composable
private fun NextBackupModeSelector(
    isShowingArchived: Boolean,
    installedCount: Int,
    archivedCount: Int,
    border: BorderStroke?,
    onSelectMode: (Boolean) -> Unit
) {
    val config = rememberNextVisualConfig()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NextCard(
            cornerRadius = rememberNextCornerRadius(20.dp),
            border = if (!isShowingArchived) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                border
            },
            containerColor = if (!isShowingArchived) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(rememberNextCornerRadius(20.dp)))
                .clickable { onSelectMode(false) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = null,
                        tint = if (!isShowingArchived) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (config.hasCustomBg) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "INSTALLED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (!isShowingArchived) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (config.hasCustomBg) {
                            Color.White.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Text(
                    text = "$installedCount Apps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (!isShowingArchived) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else if (config.hasCustomBg) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        NextCard(
            cornerRadius = rememberNextCornerRadius(20.dp),
            border = if (isShowingArchived) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                border
            },
            containerColor = if (isShowingArchived) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(rememberNextCornerRadius(20.dp)))
                .clickable { onSelectMode(true) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = null,
                        tint = if (isShowingArchived) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (config.hasCustomBg) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "ARCHIVES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (isShowingArchived) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (config.hasCustomBg) {
                            Color.White.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Text(
                    text = "$archivedCount Backups",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isShowingArchived) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else if (config.hasCustomBg) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
private fun NextBackupAppItemCard(
    app: AppModel,
    isArchivedMode: Boolean,
    border: BorderStroke?,
    onCardClick: () -> Unit,
    onMenuAction: (String) -> Unit
) {
    val context = LocalContext.current
    val config = rememberNextVisualConfig()
    var menuExpanded by remember { mutableStateOf(false) }

    val appIconBitmap = remember(app.packageName) {
        loadAppIconImageBitmap(context, app.packageName)
    }

    val isFrozen = app.appName.startsWith("[FROZEN] ")
    val cleanTitle = if (isFrozen) app.appName.removePrefix("[FROZEN] ") else app.appName

    NextCard(
        cornerRadius = rememberNextCornerRadius(20.dp),
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(rememberNextCornerRadius(20.dp)))
            .clickable { onCardClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (appIconBitmap != null) {
                Image(
                    bitmap = appIconBitmap,
                    contentDescription = cleanTitle,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isFrozen) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "FROZEN",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Version: v${app.versionName ?: "1.0"}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                )

                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (config.hasCustomBg) Color.White.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(6.dp))

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        tint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(16.dp),
                    border = border ?: BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    containerColor = if (config.hasCustomBg) {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity.coerceAtLeast(0.88f))
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    val menuItems = if (!isArchivedMode) {
                        listOf(
                            "App Info",
                            "Spoof Installer",
                            "Uninstall",
                            "Disable",
                            "Enable",
                            "Freeze",
                            "Unfreeze",
                            "Clear Cache",
                            "Clear Data",
                            "Kill Process"
                        )
                    } else {
                        listOf("Delete All Backup Files")
                    }

                    menuItems.forEach { label ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (label == "Spoof Installer") FontWeight.SemiBold else FontWeight.Normal,
                                    color = when (label) {
                                        "Uninstall", "Delete All Backup Files" -> MaterialTheme.colorScheme.error
                                        "Spoof Installer" -> MaterialTheme.colorScheme.primary
                                        else -> Color.Unspecified
                                    }
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onMenuAction(label)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupCheckRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onCheckedChange(it) },
            enabled = enabled
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            }
        )
    }
}

private object BackupEngine {
    private const val ROOT_BACKUP_DIR = "/sdcard/NextTerm/Back-UP"

    fun backupApp(
        context: Context,
        pkgName: String,
        backupApk: Boolean,
        backupData: Boolean,
        backupMedia: Boolean,
        backupObb: Boolean
    ): Boolean {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outDir = "$ROOT_BACKUP_DIR/$pkgName"
        val pm = context.packageManager
        val appLabel = runCatching {
            val info = pm.getApplicationInfo(pkgName, 0)
            info.loadLabel(pm).toString()
        }.getOrDefault(pkgName)
        val pInfo = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkgName, 0)
        }.getOrNull()
        val vName = pInfo?.versionName ?: "1.0"
        @Suppress("DEPRECATION")
        val vCode = pInfo?.versionCode ?: 1

        val cmds = mutableListOf(
            "mkdir -p '$outDir'",
            "TMP_DIR='/data/local/tmp/nextbackup_$pkgName'",
            "rm -rf \"\$TMP_DIR\" && mkdir -p \"\$TMP_DIR\""
        )

        var hasApk = false
        var hasData = false
        var hasMedia = false
        var hasObb = false

        if (backupApk) {
            cmds.add(
                "APK_DIRS=\$(pm path '$pkgName' | sed 's/^package://' | xargs -r -n1 dirname | sort -u); " +
                    "if [ -n \"\$APK_DIRS\" ]; then tar -cf \"\$TMP_DIR/apk.tar\" -C / \${APK_DIRS#/} 2>/dev/null || true; fi"
            )
            hasApk = true
        }
        if (backupData) {
            cmds.add(
                "if [ -d '/data/data/$pkgName' ]; then tar -cf \"\$TMP_DIR/data.tar\" -C /data/data '$pkgName' 2>/dev/null || true; fi"
            )
            hasData = true
        }
        if (backupMedia) {
            cmds.add(
                "if [ -d '/sdcard/Android/data/$pkgName' ]; then tar -cf \"\$TMP_DIR/media.tar\" -C /sdcard/Android/data '$pkgName' 2>/dev/null || true; fi"
            )
            hasMedia = true
        }
        if (backupObb) {
            cmds.add(
                "if [ -d '/sdcard/Android/obb/$pkgName' ]; then tar -cf \"\$TMP_DIR/obb.tar\" -C /sdcard/Android/obb '$pkgName' 2>/dev/null || true; fi"
            )
            hasObb = true
        }

        cmds.add("tar -czf '$outDir/backup_${stamp}.tar.gz' -C \"\$TMP_DIR\" . && rm -rf \"\$TMP_DIR\"")

        val ok = runSuCommands(cmds)
        if (!ok) return false

        return runCatching {
            val dirFile = File(outDir)
            if (!dirFile.exists()) dirFile.mkdirs()
            val json = JSONObject().apply {
                put("app_name", appLabel)
                put("package_name", pkgName)
                put("version_name", vName)
                put("version_code", vCode)
                put("backup_date", stamp)
                put("modules", JSONObject().apply {
                    put("apk", hasApk)
                    put("data", hasData)
                    put("media", hasMedia)
                    put("obb", hasObb)
                })
            }
            File(dirFile, "backup_${stamp}.json").writeText(json.toString(2), Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    fun restoreApp(
        pkgName: String,
        timeStamp: String,
        restoreApk: Boolean,
        restoreData: Boolean,
        restoreMedia: Boolean,
        restoreObb: Boolean
    ): Boolean {
        val archivePath = "$ROOT_BACKUP_DIR/$pkgName/backup_${timeStamp}.tar.gz"
        if (!File(archivePath).exists()) return false

        val cmds = mutableListOf(
            "TMP_DIR='/data/local/tmp/nextrestore_$pkgName'",
            "rm -rf \"\$TMP_DIR\" && mkdir -p \"\$TMP_DIR\"",
            "tar -xzf '$archivePath' -C \"\$TMP_DIR\"",
            "am force-stop '$pkgName' 2>/dev/null || true"
        )

        if (restoreApk) {
            cmds.add(
                "if [ -f \"\$TMP_DIR/apk.tar\" ]; then " +
                    "mkdir -p \"\$TMP_DIR/apk_extract\" && tar -xf \"\$TMP_DIR/apk.tar\" -C \"\$TMP_DIR/apk_extract\"; " +
                    "APKS=\$(find \"\$TMP_DIR/apk_extract\" -name '*.apk' -type f); " +
                    "if [ -n \"\$APKS\" ]; then pm install -r -d -g \$APKS; fi; " +
                    "fi"
            )
        }
        if (restoreData) {
            cmds.add(
                "if [ -f \"\$TMP_DIR/data.tar\" ]; then " +
                    "UID_VAL=\$(dumpsys package '$pkgName' | grep -m1 -E 'userId=|appId=' | grep -oE '[0-9]+'); " +
                    "DATA_DST='/data/user/0/$pkgName'; " +
                    "[ -d '/data/user/0' ] || DATA_DST='/data/data/$pkgName'; " +
                    "rm -rf \"\$DATA_DST/cache\" \"\$DATA_DST/code_cache\" 2>/dev/null || true; " +
                    "tar -xf \"\$TMP_DIR/data.tar\" -C \"\$(dirname \"\$DATA_DST\")\"; " +
                    "if [ -n \"\$UID_VAL\" ]; then " +
                        "chown -R \"\$UID_VAL:\$UID_VAL\" \"\$DATA_DST\"; " +
                        "chmod 700 \"\$DATA_DST\"; " +
                    "else " +
                        "chmod 771 \"\$DATA_DST\"; " +
                    "fi; " +
                    "restorecon -R \"\$DATA_DST\" 2>/dev/null || true; " +
                    "fi"
            )
        }
        if (restoreMedia) {
            cmds.add(
                "if [ -f \"\$TMP_DIR/media.tar\" ]; then " +
                    "mkdir -p '/sdcard/Android/data' && tar -xf \"\$TMP_DIR/media.tar\" -C /sdcard/Android/data; " +
                    "fi"
            )
        }
        if (restoreObb) {
            cmds.add(
                "if [ -f \"\$TMP_DIR/obb.tar\" ]; then " +
                    "mkdir -p '/sdcard/Android/obb' && tar -xf \"\$TMP_DIR/obb.tar\" -C /sdcard/Android/obb; " +
                    "fi"
            )
        }

        cmds.add("rm -rf \"\$TMP_DIR\"")
        return runSuCommands(cmds)
    }

    fun deleteBackup(pkgName: String, timeStamp: String): Boolean {
        val dir = File("$ROOT_BACKUP_DIR/$pkgName")
        val gz = File(dir, "backup_${timeStamp}.tar.gz")
        val json = File(dir, "backup_${timeStamp}.json")
        val delGz = if (gz.exists()) gz.delete() else true
        val delJson = if (json.exists()) json.delete() else true
        return delGz && delJson
    }

    private fun runSuCommands(commands: List<String>): Boolean {
        var process: Process? = null
        var os: DataOutputStream? = null
        return try {
            process = SuExecutor.openShell()
            os = DataOutputStream(process.outputStream)
            for (cmd in commands) {
                os.writeBytes("$cmd\n")
            }
            os.writeBytes("exit\n")
            os.flush()
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        } finally {
            try {
                os?.close()
                process?.destroy()
            } catch (_: Exception) {
            }
        }
    }
}

private fun loadAppIconImageBitmap(context: Context, packageName: String): ImageBitmap? {
    return try {
        val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            drawable.bitmap.asImageBitmap()
        } else {
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private fun checkRootAvailable(): Boolean {
    var process: Process? = null
    var os: DataOutputStream? = null
    return try {
        process = SuExecutor.openShell(forceRecheck = true)
        os = DataOutputStream(process.outputStream)
        os.writeBytes("id\n")
        os.writeBytes("exit\n")
        os.flush()
        process.waitFor() == 0
    } catch (_: Exception) {
        false
    } finally {
        try {
            os?.close()
            process?.destroy()
        } catch (_: Exception) {
        }
    }
}

private fun loadInstalledAppsList(context: Context): List<AppModel> {
    val result = mutableListOf<AppModel>()
    val pm = context.packageManager
    val flags = PackageManager.GET_META_DATA or 0x00002000
    val apps = pm.getInstalledApplications(flags)

    for (appInfo in apps) {
        if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
            var appName = appInfo.loadLabel(pm).toString()
            val pkgName = appInfo.packageName
            var versionName = "1.0"
            var versionCode = 1

            try {
                @Suppress("DEPRECATION")
                val pInfo = pm.getPackageInfo(pkgName, 0)
                versionName = pInfo.versionName ?: "1.0"
                @Suppress("DEPRECATION")
                versionCode = pInfo.versionCode
            } catch (_: Exception) {
            }

            if ((appInfo.flags and ApplicationInfo.FLAG_INSTALLED) == 0) {
                appName = "[FROZEN] $appName"
            }

            result.add(AppModel(appName, pkgName, versionName, versionCode))
        }
    }

    return result.sortedWith { a1, a2 -> a1.appName.compareTo(a2.appName, ignoreCase = true) }
}

private fun loadArchivedBackupsList(): List<AppModel> {
    val result = mutableListOf<AppModel>()
    val baseDir = File(BACKUP_DIR)
    if (!baseDir.exists()) return result

    val subFolders = baseDir.listFiles() ?: return result
    for (folder in subFolders) {
        if (folder.isDirectory) {
            val files = folder.listFiles() ?: continue
            for (file in files) {
                if (file.name.endsWith(".json")) {
                    try {
                        val json = readJsonObjectFromFile(file)
                        val appName = json.getString("app_name")
                        val pkgName = json.getString("package_name")
                        val vName = json.getString("version_name")
                        val vCode = json.getInt("version_code")

                        if (result.none { it.packageName == pkgName }) {
                            result.add(AppModel(appName, pkgName, vName, vCode))
                        }
                        break
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
    return result.sortedWith { a1, a2 -> a1.appName.compareTo(a2.appName, ignoreCase = true) }
}

private fun loadHistoryEntriesForPackage(pkgName: String): List<BackupHistoryEntry> {
    val appFolder = File("$BACKUP_DIR$pkgName/")
    if (!appFolder.exists()) return emptyList()

    val entries = mutableListOf<BackupHistoryEntry>()
    val files = appFolder.listFiles() ?: return emptyList()

    for (file in files) {
        if (file.name.endsWith(".json")) {
            try {
                val json = readJsonObjectFromFile(file)
                val ts = json.getString("backup_date")
                val vName = json.getString("version_name")
                val modules = json.getJSONObject("modules")
                entries.add(
                    BackupHistoryEntry(
                        timeStamp = ts,
                        versionName = vName,
                        hasApk = modules.optBoolean("apk"),
                        hasData = modules.optBoolean("data"),
                        hasMedia = modules.optBoolean("media"),
                        hasObb = modules.optBoolean("obb")
                    )
                )
            } catch (_: Exception) {
            }
        }
    }
    return entries.sortedByDescending { it.timeStamp }
}

private fun performRestoreWithPermissions(
    pkgName: String,
    timeStamp: String,
    restoreApk: Boolean,
    restoreData: Boolean,
    restoreMedia: Boolean,
    restoreObb: Boolean
): Boolean {
    val success = BackupEngine.restoreApp(pkgName, timeStamp, restoreApk, restoreData, restoreMedia, restoreObb)
    if (success) {
        try {
            val jsonFile = File("$BACKUP_DIR$pkgName/backup_$timeStamp.json")
            val json = readJsonObjectFromFile(jsonFile)
            if (json.has("granted_permissions")) {
                val permArray = json.getJSONArray("granted_permissions")
                val su = SuExecutor.openShell()
                val os = DataOutputStream(su.outputStream)
                for (i in 0 until permArray.length()) {
                    val permission = permArray.getString(i)
                    os.writeBytes("pm grant $pkgName $permission\n")
                }
                os.writeBytes("exit\n")
                os.flush()
                su.waitFor()
                os.close()
                su.destroy()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    return success
}

private fun spoofPlayStoreInstaller(pkgName: String): Boolean {
    var su: Process? = null
    var os: DataOutputStream? = null
    return try {
        su = SuExecutor.openShell()
        os = DataOutputStream(su.outputStream)

        val script = """
            PKG="$pkgName"
            VENDING="com.android.vending"
            SRC="/data/system/packages.xml"
            TMP_XML="/data/local/tmp/pkg_spoof.xml"
            TMP_ABX="/data/local/tmp/pkg_spoof.abx"

            V_UID=${'$'}(dumpsys package "${'$'}VENDING" | grep -m1 "userId=" | grep -oE '[0-9]+')
            [ -z "${'$'}V_UID" ] && V_UID="10391"

            if command -v abx2xml >/dev/null 2>&1 && command -v xml2abx >/dev/null 2>&1; then
                cp -f "${'$'}SRC" "${'$'}{SRC}.bak"
                abx2xml "${'$'}SRC" "${'$'}TMP_XML"

                awk -v pkg="name=\"${'$'}PKG\"" -v v="${'$'}VENDING" -v uid="${'$'}V_UID" '
                  { gsub(/\r/, "", ${'$'}0) }
                  ${'$'}0 ~ pkg {
                    in_pkg=1
                    has_inst=0; has_uid=0; has_ini=0; has_upd=0; has_src=0
                  }
                  in_pkg {
                    if (/installer="[^"]*"/) { sub(/installer="[^"]*"/, "installer=\"" v "\""); has_inst=1 }
                    if (/installerUid-int="[^"]*"/) { sub(/installerUid-int="[^"]*"/, "installerUid-int=\"" uid "\""); has_uid=1 }
                    if (/installInitiator="[^"]*"/) { sub(/installInitiator="[^"]*"/, "installInitiator=\"" v "\""); has_ini=1 }
                    if (/updateOwner="[^"]*"/) { sub(/updateOwner="[^"]*"/, "updateOwner=\"" v "\""); has_upd=1 }
                    if (/packageSource-int="[^"]*"/) { sub(/packageSource-int="[^"]*"/, "packageSource-int=\"1\""); has_src=1 }

                    if (/>/) {
                      extra=""
                      if (!has_inst) extra = extra " installer=\"" v "\""
                      if (!has_uid)  extra = extra " installerUid-int=\"" uid "\""
                      if (!has_ini)  extra = extra " installInitiator=\"" v "\""
                      if (!has_upd)  extra = extra " updateOwner=\"" v "\""
                      if (!has_src)  extra = extra " packageSource-int=\"1\""
                      sub(/>/, extra ">")
                      in_pkg=0
                    }
                  }
                  { print }
                ' "${'$'}TMP_XML" > "${'$'}{TMP_XML}.new"

                xml2abx "${'$'}{TMP_XML}.new" "${'$'}TMP_ABX"
                if [ -s "${'$'}TMP_ABX" ]; then
                    cp -f "${'$'}TMP_ABX" "${'$'}SRC"
                    chown 1000:1000 "${'$'}SRC"
                    chmod 640 "${'$'}SRC"
                    chcon u:object_r:system_data_file:s0 "${'$'}SRC" 2>/dev/null
                    rm -f "${'$'}TMP_XML" "${'$'}TMP_XML}.new" "${'$'}TMP_ABX"
                    exit 0
                else
                    cp -f "${'$'}{SRC}.bak" "${'$'}SRC"
                    rm -f "${'$'}TMP_XML" "${'$'}TMP_XML}.new" "${'$'}TMP_ABX"
                    exit 1
                fi
            else
                exit 1
            fi
        """.trimIndent()

        os.writeBytes(script + "\n")
        os.writeBytes("exit\n")
        os.flush()
        su.waitFor() == 0
    } catch (e: Exception) {
        e.printStackTrace()
        false
    } finally {
        try {
            os?.close()
            su?.destroy()
        } catch (_: Exception) {
        }
    }
}

private fun executeSystemToolAction(context: Context, action: String, pkgName: String): Boolean {
    if (action == "App Info") {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$pkgName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    var success = false
    var su: Process? = null
    var os: DataOutputStream? = null
    try {
        su = SuExecutor.openShell()
        os = DataOutputStream(su.outputStream)

        when (action) {
            "Uninstall" -> {
                os.writeBytes("pm uninstall $pkgName\n")
                success = true
            }
            "Disable" -> {
                os.writeBytes("pm disable $pkgName\n")
                success = true
            }
            "Enable" -> {
                os.writeBytes("pm enable $pkgName\n")
                success = true
            }
            "Freeze" -> {
                os.writeBytes("pm hide $pkgName\n")
                success = true
            }
            "Unfreeze" -> {
                os.writeBytes("pm unhide $pkgName\n")
                success = true
            }
            "Clear Cache" -> {
                os.writeBytes("rm -rf /data/data/$pkgName/cache/*\n")
                success = true
            }
            "Clear Data" -> {
                os.writeBytes("pm clear $pkgName\n")
                success = true
            }
            "Kill Process" -> {
                os.writeBytes("am force-stop $pkgName\n")
                success = true
            }
        }

        os.writeBytes("exit\n")
        os.flush()
        success = (su.waitFor() == 0) && success
    } catch (e: Exception) {
        e.printStackTrace()
        success = false
    } finally {
        try {
            os?.close()
            su?.destroy()
        } catch (_: Exception) {
        }
    }
    return success
}

private fun readJsonObjectFromFile(file: File): JSONObject {
    FileInputStream(file).use { fis ->
        val data = ByteArray(file.length().toInt())
        fis.read(data)
        return JSONObject(String(data, Charsets.UTF_8))
    }
}

private fun deleteAllBackupsWithoutRoot(pkgName: String): Boolean {
    return try {
        if (pkgName.trim().isEmpty()) return false
        val folderUtama = File("$BACKUP_DIR$pkgName")
        if (!folderUtama.exists()) return true
        folderUtama.deleteRecursively()
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
