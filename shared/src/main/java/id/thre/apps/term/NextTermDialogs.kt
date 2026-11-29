/*
 * NextTerm - Integrated Root Terminal & Split File Manager
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps.term

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun NextTermDialogs(
    activeSession: TerminalSessionState,
    fmMode: Int,
    showCreateDialog: Boolean,
    onDismissCreateDialog: () -> Unit,
    renameTarget: NextTermFmEntry?,
    onDismissRenameTarget: () -> Unit,
    deleteTarget: NextTermFmEntry?,
    onDismissDeleteTarget: () -> Unit,
    flashRequest: FlashImageRequest?,
    onDismissFlashRequest: () -> Unit,
    editorRequest: TextEditorRequest?,
    onDismissEditorRequest: () -> Unit,
    onHideKeyboard: () -> Unit,
    onRefreshFm: (String, Boolean) -> Unit,
    onAppendFlashResult: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (showCreateDialog) {
        var newEntryName by remember { mutableStateOf("") }
        var isFolder by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = {
                onDismissCreateDialog()
                onHideKeyboard()
            },
            title = { Text(if (isFolder) "New Folder" else "New File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isFolder,
                            onClick = { isFolder = true },
                            label = { Text("Folder") }
                        )
                        FilterChip(
                            selected = !isFolder,
                            onClick = { isFolder = false },
                            label = { Text("File") }
                        )
                    }
                    OutlinedTextField(
                        value = newEntryName,
                        onValueChange = { newEntryName = it },
                        singleLine = true,
                        placeholder = { Text(if (isFolder) "folder_name" else "script.sh") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newEntryName.trim()
                        onDismissCreateDialog()
                        onHideKeyboard()
                        if (trimmed.isNotEmpty() && !trimmed.contains("/")) {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    createNewEntry(activeSession.currentDir, trimmed, isFolder, activeSession.isRootShell)
                                }
                                if (ok) {
                                    onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                                } else {
                                    Toast.makeText(context, "Failed to create $trimmed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDismissCreateDialog()
                        onHideKeyboard()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    renameTarget?.let { entry ->
        var newNameText by remember(entry) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = {
                onDismissRenameTarget()
                onHideKeyboard()
            },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = newNameText,
                    onValueChange = { newNameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmedName = newNameText.trim()
                        onDismissRenameTarget()
                        onHideKeyboard()
                        if (trimmedName.isNotEmpty() && trimmedName != entry.name && !trimmedName.contains("/")) {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    renameOrMoveEntry(entry, trimmedName, activeSession.isRootShell)
                                }
                                if (ok) {
                                    Toast.makeText(context, "Renamed to $trimmedName", Toast.LENGTH_SHORT).show()
                                    onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                                } else {
                                    Toast.makeText(context, "Failed to rename", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDismissRenameTarget()
                        onHideKeyboard()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = {
                onDismissDeleteTarget()
                onHideKeyboard()
            },
            title = { Text("Delete") },
            text = { Text("Delete ${entry.name}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDismissDeleteTarget()
                        onHideKeyboard()
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                deleteEntry(entry, activeSession.isRootShell)
                            }
                            if (ok) {
                                Toast.makeText(context, "${entry.name} deleted", Toast.LENGTH_SHORT).show()
                                onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                            } else {
                                Toast.makeText(context, "Failed to delete ${entry.name}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDismissDeleteTarget()
                        onHideKeyboard()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    flashRequest?.let { req ->
        var backupBeforeFlash by remember(req) { mutableStateOf(true) }
        var isFlashing by remember(req) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!isFlashing) {
                    onDismissFlashRequest()
                    onHideKeyboard()
                }
            },
            title = {
                Text("Flash ${req.partitionType.uppercase(Locale.US)} Image")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Image: ${req.entry.name} (${formatBytes(req.imageSizeBytes)})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Target: ${req.targetBlockPath}" +
                            if (req.slotSuffix.isNotEmpty()) " (Slot ${req.slotSuffix})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Default
                    )
                    if (req.blockSizeBytes > 0L) {
                        Text(
                            text = "Partition Capacity: ${formatBytes(req.blockSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isFlashing) {
                                backupBeforeFlash = !backupBeforeFlash
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = backupBeforeFlash,
                            onCheckedChange = if (!isFlashing) {
                                { backupBeforeFlash = it }
                            } else null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Backup existing ${req.partitionType} partition to $NEXTTERM_DIR before flashing",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        text = "Warning: Flashing an incompatible ${req.partitionType} image can prevent the device from booting.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isFlashing,
                    onClick = {
                        isFlashing = true
                        val currentReq = req
                        val shouldBackup = backupBeforeFlash
                        scope.launch {
                            val resultLog = withContext(Dispatchers.IO) {
                                executeImageFlash(currentReq, shouldBackup)
                            }
                            isFlashing = false
                            onDismissFlashRequest()
                            onHideKeyboard()
                            onAppendFlashResult(resultLog, resultLog.contains("SUCCESS"))
                            if (fmMode != FM_MODE_CLOSED && activeSession.currentDir == NEXTTERM_DIR) {
                                onRefreshFm(NEXTTERM_DIR, activeSession.isRootShell)
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isFlashing) "Flashing..." else "Flash Now",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isFlashing,
                    onClick = {
                        onDismissFlashRequest()
                        onHideKeyboard()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    editorRequest?.let { req ->
        var editedText by remember(req) { mutableStateOf(req.initialContent) }
        var isSaving by remember(req) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!isSaving) {
                    onDismissEditorRequest()
                    onHideKeyboard()
                }
            },
            title = {
                Text(
                    text = req.entry.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    textStyle = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Default,
                        fontSize = 12.5.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 380.dp)
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            val normalizedText = if (editedText.isNotEmpty() && !editedText.endsWith("\n")) {
                                "$editedText\n"
                            } else {
                                editedText
                            }
                            val saved = withContext(Dispatchers.IO) {
                                writeTextFileContent(req.entry.fullPath, normalizedText, activeSession.isRootShell)
                            }
                            isSaving = false
                            if (saved) {
                                onDismissEditorRequest()
                                onHideKeyboard()
                                Toast.makeText(context, "Saved ${req.entry.name}", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to save ${req.entry.name}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(if (isSaving) "Saving..." else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        onDismissEditorRequest()
                        onHideKeyboard()
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}
