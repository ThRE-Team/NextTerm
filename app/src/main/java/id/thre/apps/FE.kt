/*
 *  FE Binary Manager - Bundled Assets & /data/adb/ksu/bin Manager
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.Locale

private const val ASSET_BIN_DIR = "bin"
private const val TARGET_ADB_BIN_DIR = "/data/adb/ksu/bin"

private enum class FEFilterTab(val label: String) {
    ALL("All"),
    BUNDLED("Bundled"),
    EXPORTED("Installed"),
    IMPORTED("External")
}

private enum class FEEntryStatus {
    NOT_EXPORTED,
    SYNCED,
    UPDATE_AVAILABLE,
    EXTERNAL
}

private data class FEBinaryItem(
    val name: String,
    val isBundled: Boolean,
    val isExported: Boolean,
    val assetSizeBytes: Long,
    val targetSizeBytes: Long,
    val isExecutable: Boolean,
    val status: FEEntryStatus
) {
    val targetPath: String get() = "$TARGET_ADB_BIN_DIR/$name"
    val isScript: Boolean get() = name.lowercase(Locale.US).endsWith(".sh")
    val isImportedOnly: Boolean get() = !isBundled && isExported
}

private data class InstalledBinMeta(
    val sizeBytes: Long,
    val isExecutable: Boolean,
    val sha256: String
)

private data class FEExecutionResult(
    val fileName: String,
    val exitCode: Int,
    val output: String
)

private data class PendingImportItem(
    val uri: Uri,
    val suggestedName: String
)

/**
 * Optional standalone Activity if launched via Intent.
 */
class FEActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                FEScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FEScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var hasRoot by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(FEFilterTab.ALL) }
    var items by remember { mutableStateOf<List<FEBinaryItem>>(emptyList()) }

    var deleteTarget by remember { mutableStateOf<FEBinaryItem?>(null) }
    var showDeleteAllExportedDialog by remember { mutableStateOf(false) }
    var executionResult by remember { mutableStateOf<FEExecutionResult?>(null) }
    var pendingSingleImport by remember { mutableStateOf<PendingImportItem?>(null) }
    var pendingBatchImports by remember { mutableStateOf<List<PendingImportItem>>(emptyList()) }
    var editingTargetPath by remember { mutableStateOf<String?>(null) }

    fun refreshItems() {
        scope.launch {
            isLoading = true
            val (rootOk, loadedItems) = withContext(Dispatchers.IO) {
                val suAvailable = checkSuAvailable()
                val list = loadFEBinaryItems(context, suAvailable)
                suAvailable to list
            }
            hasRoot = rootOk
            items = loadedItems
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshItems()
    }

    // Inline editor route for exported/imported shell scripts
    val activeEditPath = editingTargetPath
    if (activeEditPath != null) {
        BackHandler {
            editingTargetPath = null
            refreshItems()
        }
        EditTextScreen(
            filePath = activeEditPath,
            isRoot = true,
            onBack = {
                editingTargetPath = null
                refreshItems()
            }
        )
        return
    }

    // Multi-file picker for importing one or multiple binaries/scripts at once
    val importPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        if (uris.size == 1) {
            val uri = uris.first()
            pendingSingleImport = PendingImportItem(
                uri = uri,
                suggestedName = resolveDisplayName(context, uri)
            )
        } else {
            pendingBatchImports = uris.map { uri ->
                PendingImportItem(
                    uri = uri,
                    suggestedName = resolveDisplayName(context, uri)
                )
            }
        }
    }

    // Single-file import confirmation & rename dialog
    pendingSingleImport?.let { req ->
        var importFileName by remember(req) { mutableStateOf(req.suggestedName) }
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingSingleImport = null },
            title = { Text("Import to $TARGET_ADB_BIN_DIR") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "The imported file will be installed to $TARGET_ADB_BIN_DIR with executable permissions (0755).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importFileName,
                        onValueChange = { importFileName = it },
                        singleLine = true,
                        label = { Text("Target file name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        val safeName = sanitizeBinaryFileName(importFileName)
                        if (safeName.isEmpty()) {
                            Toast.makeText(context, "Invalid file name", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        pendingSingleImport = null
                        isBusy = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                importUriToTargetBin(context, req.uri, safeName)
                            }
                            isBusy = false
                            Toast.makeText(
                                context,
                                if (ok) "Imported $safeName" else "Failed to import $safeName (root required)",
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshItems()
                        }
                    }
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { pendingSingleImport = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Batch multi-file import confirmation dialog
    if (pendingBatchImports.isNotEmpty()) {
        val batchList = pendingBatchImports
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingBatchImports = emptyList() },
            title = { Text("Import ${batchList.size} Files") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Install the following files to $TARGET_ADB_BIN_DIR (0755)?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            batchList.forEach { item ->
                                Text(
                                    text = "• ${item.suggestedName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        pendingBatchImports = emptyList()
                        isBusy = true
                        scope.launch {
                            val importedCount = withContext(Dispatchers.IO) {
                                var count = 0
                                for (item in batchList) {
                                    if (importUriToTargetBin(context, item.uri, item.suggestedName)) {
                                        count++
                                    }
                                }
                                count
                            }
                            isBusy = false
                            Toast.makeText(
                                context,
                                if (importedCount > 0) {
                                    "Imported $importedCount of ${batchList.size} file(s)"
                                } else {
                                    "Failed to import files (root required)"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshItems()
                        }
                    }
                ) {
                    Text("Import All (${batchList.size})")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { pendingBatchImports = emptyList() }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Single-file delete confirmation dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) deleteTarget = null },
            title = { Text("Delete Installed File") },
            text = {
                Text(
                    text = if (target.isBundled) {
                        "Remove ${target.name} from $TARGET_ADB_BIN_DIR? The bundled asset inside the app will remain intact."
                    } else {
                        "Permanently delete ${target.name} from $TARGET_ADB_BIN_DIR?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        deleteTarget = null
                        isBusy = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                deleteTargetBinFile(target.name)
                            }
                            isBusy = false
                            Toast.makeText(
                                context,
                                if (ok) "Deleted ${target.name}" else "Failed to delete ${target.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshItems()
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { deleteTarget = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val exportedItems = remember(items) { items.filter { it.isBundled && it.isExported } }

    // Delete All Installed confirmation dialog (bundled assets inside APK remain untouched)
    if (showDeleteAllExportedDialog && exportedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showDeleteAllExportedDialog = false },
            title = { Text("Delete All Installed (${exportedItems.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Remove ${exportedItems.size} app-bundled binary file(s) from $TARGET_ADB_BIN_DIR? KernelSU system binaries and imported files will remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            exportedItems.forEach { item ->
                                Text(
                                    text = "• ${item.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        val targets = exportedItems.map { it.name }
                        showDeleteAllExportedDialog = false
                        isBusy = true
                        scope.launch {
                            val deletedCount = withContext(Dispatchers.IO) {
                                var count = 0
                                for (name in targets) {
                                    if (deleteTargetBinFile(name)) {
                                        count++
                                    }
                                }
                                count
                            }
                            isBusy = false
                            Toast.makeText(
                                context,
                                if (deletedCount > 0) {
                                    "Deleted $deletedCount exported file(s)"
                                } else {
                                    "Failed to delete exported files"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                            refreshItems()
                        }
                    }
                ) {
                    Text("Delete All Installed", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { showDeleteAllExportedDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Execution output dialog
    executionResult?.let { result ->
        AlertDialog(
            onDismissRequest = { executionResult = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = result.fileName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (result.exitCode == 0) {
                            ThreAccentMint.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Text(
                            text = "exit ${result.exitCode}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (result.exitCode == 0) {
                                ThreAccentMint
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 340.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = result.output.ifBlank { "(No output)" },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("fe_exec_output", result.output))
                        Toast.makeText(context, "Output copied", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Copy Output")
                }
            },
            dismissButton = {
                TextButton(onClick = { executionResult = null }) {
                    Text("Close")
                }
            }
        )
    }

    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            FEFilterTab.ALL -> items
            FEFilterTab.BUNDLED -> items.filter { it.isBundled }
            FEFilterTab.EXPORTED -> items.filter { it.isBundled && it.isExported }
            FEFilterTab.IMPORTED -> items.filter { it.isImportedOnly }
        }
    }

    val bundledCount = remember(items) { items.count { it.isBundled } }
    val exportedCount = exportedItems.size
    val importedCount = remember(items) { items.count { it.isImportedOnly } }
    val pendingExportCount = remember(items) {
        items.count {
            it.isBundled && (it.status == FEEntryStatus.NOT_EXPORTED || it.status == FEEntryStatus.UPDATE_AVAILABLE)
        }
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
                    title = "FE Binary",
                    subtitle = TARGET_ADB_BIN_DIR,
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { importPickerLauncher.launch(arrayOf("*/*")) },
                            enabled = !isBusy,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileUpload,
                                contentDescription = "Import Binaries or Scripts",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { refreshItems() },
                            enabled = !isLoading && !isBusy,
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
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary & Primary Actions Card
                item(key = "header_summary") {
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Binary & Script Manager",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "Bundled ($bundledCount) • Installed ($exportedCount)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (hasRoot) {
                                        ThreAccentMint.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                                    }
                                ) {
                                    Text(
                                        text = if (hasRoot) "Root Ready" else "No Root",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasRoot) {
                                            ThreAccentMint
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        isBusy = true
                                        scope.launch {
                                            val exported = withContext(Dispatchers.IO) {
                                                exportAllBundledAssets(context)
                                            }
                                            isBusy = false
                                            Toast.makeText(
                                                context,
                                                if (exported > 0) {
                                                    "Installed $exported file(s) to $TARGET_ADB_BIN_DIR"
                                                } else {
                                                    "Export failed or no bundled files found"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            refreshItems()
                                        }
                                    },
                                    enabled = !isBusy && bundledCount > 0,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (pendingExportCount > 0) {
                                            "Install All ($pendingExportCount)"
                                        } else {
                                            "Sync All"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { importPickerLauncher.launch(arrayOf("*/*")) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = !isBusy),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FileUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Import Files",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val canDeleteExported = !isBusy && exportedCount > 0
                            OutlinedButton(
                                onClick = { showDeleteAllExportedDialog = true },
                                enabled = canDeleteExported,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                    disabledContentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.error.copy(
                                        alpha = if (canDeleteExported) 0.55f else 0.22f
                                    )
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delete All Installed ($exportedCount)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Filter Chips Row
                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FEFilterTab.entries.forEach { tab ->
                            val count = when (tab) {
                                FEFilterTab.ALL -> items.size
                                FEFilterTab.BUNDLED -> bundledCount
                                FEFilterTab.EXPORTED -> exportedCount
                                FEFilterTab.IMPORTED -> importedCount
                            }
                            FilterChip(
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                label = {
                                    Text(
                                        text = "${tab.label} ($count)",
                                        fontWeight = if (selectedFilter == tab) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }

                if (isLoading) {
                    item(key = "loading_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (filteredItems.isEmpty()) {
                    item(key = "empty_state") {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = subTint,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No binaries or scripts found",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Text(
                                    text = "Place files inside assets/bin or import them from storage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }
                    }
                } else {
                    items(filteredItems, key = { it.name }) { entry ->
                        FEBinaryEntryCard(
                            entry = entry,
                            isBusy = isBusy,
                            cardBorder = cardBorder,
                            contentTint = contentTint,
                            subTint = subTint,
                            onExport = {
                                isBusy = true
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        exportSingleBundledAsset(context, entry.name)
                                    }
                                    isBusy = false
                                    Toast.makeText(
                                        context,
                                        if (ok) "Installed ${entry.name}" else "Failed to export ${entry.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    refreshItems()
                                }
                            },
                            onRun = {
                                isBusy = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        executeTargetBinary(entry.name)
                                    }
                                    isBusy = false
                                    executionResult = res
                                }
                            },
                            onEdit = {
                                editingTargetPath = entry.targetPath
                            },
                            onCopyPath = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("fe_bin_path", entry.targetPath))
                                Toast.makeText(context, "Copied: ${entry.targetPath}", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = {
                                deleteTarget = entry
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FEBinaryEntryCard(
    entry: FEBinaryItem,
    isBusy: Boolean,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onExport: () -> Unit,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onCopyPath: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusLabel, statusColor) = when (entry.status) {
        FEEntryStatus.SYNCED -> "Active" to ThreAccentMint
        FEEntryStatus.UPDATE_AVAILABLE -> "Update Available" to ThreAccentOrange
        FEEntryStatus.NOT_EXPORTED -> "Not Installed" to subTint
        FEEntryStatus.EXTERNAL -> "External" to ThreAccentBlue
    }

    val sizeInfo = buildString {
        if (entry.isExported) {
            append(formatFEBytes(entry.targetSizeBytes))
            append(if (entry.isExecutable) " • 0755" else " • 0644")
        } else {
            append("Asset: ${formatFEBytes(entry.assetSizeBytes)}")
        }
        if (entry.isBundled && entry.isExported) {
            append(" • Bundled")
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (entry.isScript) Icons.Filled.Code else Icons.Filled.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = sizeInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        if (entry.status == FEEntryStatus.SYNCED) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.isBundled) {
                    val exportLabel = when (entry.status) {
                        FEEntryStatus.NOT_EXPORTED -> "Export"
                        FEEntryStatus.UPDATE_AVAILABLE -> "Update"
                        else -> "Re-export"
                    }
                    Surface(
                        onClick = onExport,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = exportLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (entry.isExported) {
                    Surface(
                        onClick = onRun,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        color = ThreAccentMint.copy(alpha = 0.16f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = ThreAccentMint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Run",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ThreAccentMint
                            )
                        }
                    }

                    if (entry.isScript) {
                        Surface(
                            onClick = onEdit,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    tint = contentTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentTint
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onCopyPath,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Copy Path",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        }
                    }

                    Surface(
                        onClick = onDelete,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shellQuote(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

private fun sanitizeBinaryFileName(raw: String): String {
    val cleaned = raw.trim()
        .replace('/', '_')
        .replace('\\', '_')
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") return ""
    return cleaned
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    val queried = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()

    val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "imported_bin"
    return sanitizeBinaryFileName(queried ?: fallback).ifEmpty { "imported_bin" }
}

private fun checkSuAvailable(): Boolean {
    return runCatching {
        val proc = ProcessBuilder("su", "-c", "id -u")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().trim() }
        proc.waitFor() == 0 && out == "0"
    }.getOrDefault(false)
}

private fun readAssetMeta(context: Context, assetPath: String): Pair<Long, String>? {
    return runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        var totalBytes = 0L
        context.assets.open(assetPath).use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                totalBytes += read
                digest.update(buf, 0, read)
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        totalBytes to hex
    }.getOrNull()
}

private fun queryInstalledBinFiles(hasRoot: Boolean): Map<String, InstalledBinMeta> {
    if (!hasRoot) return emptyMap()
    val script = """
        if [ -d '$TARGET_ADB_BIN_DIR' ]; then
          for f in '$TARGET_ADB_BIN_DIR'/*; do
            [ -f "${'$'}f" ] || continue
            name=${'$'}(basename "${'$'}f")
            size=${'$'}(wc -c < "${'$'}f" 2>/dev/null | tr -d ' ')
            [ -x "${'$'}f" ] && exec_flag=1 || exec_flag=0
            hash=${'$'}(sha256sum "${'$'}f" 2>/dev/null | cut -d' ' -f1)
            printf '%s\t%s\t%s\t%s\n' "${'$'}name" "${'$'}{size:-0}" "${'$'}exec_flag" "${'$'}{hash:-}"
          done
        fi
    """.trimIndent()

    return runCatching {
        val proc = ProcessBuilder("su", "-c", script)
            .redirectErrorStream(true)
            .start()
        val lines = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readLines() }
        proc.waitFor()

        val result = linkedMapOf<String, InstalledBinMeta>()
        for (line in lines) {
            val parts = line.split('\t')
            if (parts.size >= 4) {
                val name = parts[0].trim()
                if (name.isEmpty()) continue
                val size = parts[1].trim().toLongOrNull() ?: 0L
                val isExec = parts[2].trim() == "1"
                val hash = parts[3].trim().lowercase(Locale.US)
                result[name] = InstalledBinMeta(
                    sizeBytes = size,
                    isExecutable = isExec,
                    sha256 = hash
                )
            }
        }
        result
    }.getOrDefault(emptyMap())
}

private fun loadFEBinaryItems(context: Context, hasRoot: Boolean): List<FEBinaryItem> {
    val assetNames = runCatching {
        context.assets.list(ASSET_BIN_DIR)?.toList().orEmpty()
    }.getOrDefault(emptyList())

    val assetMap = linkedMapOf<String, Pair<Long, String>>()
    for (name in assetNames) {
        val meta = readAssetMeta(context, "$ASSET_BIN_DIR/$name")
        if (meta != null) {
            assetMap[name] = meta
        }
    }

    val installedMap = queryInstalledBinFiles(hasRoot)
    val allNames = (assetMap.keys + installedMap.keys).distinct()
        .sortedWith(String.CASE_INSENSITIVE_ORDER)

    return allNames.map { name ->
        val assetMeta = assetMap[name]
        val installedMeta = installedMap[name]
        val isBundled = assetMeta != null
        val isExported = installedMeta != null

        val status = when {
            isBundled && !isExported -> FEEntryStatus.NOT_EXPORTED
            !isBundled && isExported -> FEEntryStatus.EXTERNAL
            isBundled && isExported -> {
                val assetHash = assetMeta!!.second
                val targetHash = installedMeta!!.sha256
                val sameContent = if (targetHash.isNotEmpty()) {
                    assetHash == targetHash
                } else {
                    assetMeta.first == installedMeta.sizeBytes
                }
                if (sameContent) FEEntryStatus.SYNCED else FEEntryStatus.UPDATE_AVAILABLE
            }
            else -> FEEntryStatus.NOT_EXPORTED
        }

        FEBinaryItem(
            name = name,
            isBundled = isBundled,
            isExported = isExported,
            assetSizeBytes = assetMeta?.first ?: 0L,
            targetSizeBytes = installedMeta?.sizeBytes ?: 0L,
            isExecutable = installedMeta?.isExecutable ?: false,
            status = status
        )
    }
}

private fun installStagedFileToTargetBin(stagedFile: File, targetFileName: String): Boolean {
    val qStage = shellQuote(stagedFile.absolutePath)
    val qDir = shellQuote(TARGET_ADB_BIN_DIR)
    val qDest = shellQuote("$TARGET_ADB_BIN_DIR/$targetFileName")
    val cmd = "mkdir -p $qDir && cp -f $qStage $qDest && chown 0:0 $qDest && chmod 0755 $qDest && (chcon u:object_r:system_file:s0 $qDest 2>/dev/null || true)"
    return runCatching {
        val proc = ProcessBuilder("su", "-c", cmd)
            .redirectErrorStream(true)
            .start()
        proc.waitFor() == 0
    }.getOrDefault(false)
}

private fun exportSingleBundledAsset(context: Context, fileName: String): Boolean {
    val safeName = sanitizeBinaryFileName(fileName)
    if (safeName.isEmpty()) return false
    val stageDir = File(context.cacheDir, "fe_stage").apply { mkdirs() }
    val stagedFile = File(stageDir, safeName)
    return try {
        context.assets.open("$ASSET_BIN_DIR/$safeName").use { input ->
            FileOutputStream(stagedFile).use { output ->
                input.copyTo(output)
            }
        }
        installStagedFileToTargetBin(stagedFile, safeName)
    } catch (_: Exception) {
        false
    } finally {
        runCatching { stagedFile.delete() }
    }
}

private fun exportAllBundledAssets(context: Context): Int {
    val assetNames = runCatching {
        context.assets.list(ASSET_BIN_DIR)?.toList().orEmpty()
    }.getOrDefault(emptyList())

    var successCount = 0
    for (name in assetNames) {
        if (exportSingleBundledAsset(context, name)) {
            successCount++
        }
    }
    return successCount
}

private fun importUriToTargetBin(context: Context, uri: Uri, targetFileName: String): Boolean {
    val safeName = sanitizeBinaryFileName(targetFileName)
    if (safeName.isEmpty()) return false
    val stageDir = File(context.cacheDir, "fe_stage").apply { mkdirs() }
    val stagedFile = File(stageDir, safeName)
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return false
        input.use { stream ->
            FileOutputStream(stagedFile).use { output ->
                stream.copyTo(output)
            }
        }
        installStagedFileToTargetBin(stagedFile, safeName)
    } catch (_: Exception) {
        false
    } finally {
        runCatching { stagedFile.delete() }
    }
}

private fun deleteTargetBinFile(fileName: String): Boolean {
    val safeName = sanitizeBinaryFileName(fileName)
    if (safeName.isEmpty()) return false
    val qDest = shellQuote("$TARGET_ADB_BIN_DIR/$safeName")
    return runCatching {
        val proc = ProcessBuilder("su", "-c", "rm -f $qDest")
            .redirectErrorStream(true)
            .start()
        proc.waitFor() == 0
    }.getOrDefault(false)
}

private fun executeTargetBinary(fileName: String): FEExecutionResult {
    val safeName = sanitizeBinaryFileName(fileName)
    if (safeName.isEmpty()) {
        return FEExecutionResult(fileName, -1, "Invalid file name")
    }
    val targetPath = "$TARGET_ADB_BIN_DIR/$safeName"
    val qTarget = shellQuote(targetPath)
    val cmd = "chmod 0755 $qTarget 2>/dev/null; PATH=\"$TARGET_ADB_BIN_DIR:\$PATH\" $qTarget"
    return try {
        val proc = ProcessBuilder("su", "-c", cmd)
            .redirectErrorStream(true)
            .start()
        val finished = proc.waitFor(15, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroyForcibly()
            return FEExecutionResult(safeName, -1, "Execution timed out (15s)")
        }
        val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        FEExecutionResult(
            fileName = safeName,
            exitCode = proc.exitValue(),
            output = output.trimEnd()
        )
    } catch (e: Exception) {
        FEExecutionResult(
            fileName = safeName,
            exitCode = -1,
            output = e.message ?: "Execution failed"
        )
    }
}

private fun formatFEBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
