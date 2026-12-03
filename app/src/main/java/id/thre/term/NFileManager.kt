/*
 * NextTerm - Integrated Root Terminal & Split File Manager
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.term

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.apps.NextAudioController
import id.thre.apps.NextAudioPlayerBar
import id.thre.apps.isSupportedAudioFile
import id.thre.ui.NextCard
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NFileManagerCard(
    activeSession: TerminalSessionState,
    fmEntries: List<NextTermFmEntry>,
    cardBorder: BorderStroke?,
    modifier: Modifier = Modifier,
    audioController: NextAudioController? = null,
    onHideKeyboard: () -> Unit,
    onNavigateParent: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateDir: (String) -> Unit,
    onOpenCreateDialog: () -> Unit,
    onCloseFm: () -> Unit,
    onRefreshFm: (String, Boolean) -> Unit,
    onPrepareFlashImage: (NextTermFmEntry, String) -> Unit,
    onRunUniversalApkInstall: (String, String) -> Unit,
    onExtractZipEntry: (NextTermFmEntry) -> Unit,
    onViewTextFile: (NextTermFmEntry) -> Unit,
    onEditTextFile: (NextTermFmEntry) -> Unit,
    onExecuteEntry: (NextTermFmEntry) -> Unit,
    onOpenWithSystem: (File) -> Unit,
    onRequestRename: (NextTermFmEntry) -> Unit,
    onRequestDelete: (NextTermFmEntry) -> Unit,
    onInsertPath: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val visualConfig = rememberNextVisualConfig()

    val resolvedAudioController = audioController ?: remember { NextAudioController() }
    if (audioController == null) {
        DisposableEffect(resolvedAudioController) {
            onDispose { resolvedAudioController.stopAndClose() }
        }
    }

    val effectiveBorder = cardBorder ?: BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    val fmContainerColor = if (visualConfig.hasCustomBg) {
        TermFmPaneBg.copy(alpha = (visualConfig.surfaceOpacity * 0.40f).coerceIn(0.10f, 0.72f))
    } else {
        TermFmPaneBg
    }
    val fmHeaderColor = if (visualConfig.hasCustomBg) {
        Color(0xFF181C24).copy(alpha = (visualConfig.surfaceOpacity * 0.55f).coerceIn(0.18f, 0.80f))
    } else {
        Color(0xFF181C24)
    }
    val menuContainerColor = if (visualConfig.hasCustomBg) {
        TermMenuBg.copy(alpha = visualConfig.surfaceOpacity.coerceIn(0.65f, 0.96f))
    } else {
        TermMenuBg
    }
    val dividerColor = if (visualConfig.hasCustomBg) {
        Color(0xFF2A303C).copy(alpha = 0.55f)
    } else {
        Color(0xFF2A303C)
    }

    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        containerColor = fmContainerColor,
        contentColor = TermTextLight,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // File Manager Header: Parent | Path | Home | New | Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(fmHeaderColor)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = {
                        onHideKeyboard()
                        onNavigateParent()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = "Parent Directory",
                        tint = TermGeminiBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = activeSession.currentDir,
                    color = KaliPathGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                IconButton(
                    onClick = {
                        onHideKeyboard()
                        onNavigateHome()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = "Home Directory",
                        tint = TermGeminiBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onHideKeyboard()
                        onOpenCreateDialog()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = "Create File or Folder",
                        tint = TermGeminiMint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onHideKeyboard()
                        onCloseFm()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close File Manager",
                        tint = KaliRootRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(
                color = dividerColor,
                thickness = 1.dp
            )

            // Directory & File List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(fmEntries, key = { "${it.fullPath}_${it.isParentNav}" }) { entry ->
                    var showTapMenu by remember { mutableStateOf(false) }
                    var showLongTapMenu by remember { mutableStateOf(false) }

                    val isHidden = entry.name.startsWith(".") && !entry.isParentNav
                    val lowerName = entry.name.lowercase(Locale.US)
                    val isAudioFile = !entry.isDir && isSupportedAudioFile(entry.name)
                    val isApkOrBundle = !entry.isDir && (
                        lowerName.endsWith(".apk") ||
                            lowerName.endsWith(".apks") ||
                            lowerName.endsWith(".xapk") ||
                            lowerName.endsWith(".apkm")
                        )
                    val isImageFile = !entry.isDir && lowerName.endsWith(".img")
                    val isZipFile = !entry.isDir && lowerName.endsWith(".zip")
                    val isScriptFile = !entry.isDir && (lowerName.endsWith(".sh") || entry.isExec)
                    val isTextEditable = !entry.isDir && isEditableTextFile(entry.name)
                    val hasSpecializedTapAction = isAudioFile || isApkOrBundle || isImageFile || isZipFile || isScriptFile || isTextEditable
                    val currentlyHidden = entry.name.startsWith(".")

                    val (labelText, textColor, isBold) = when {
                        entry.isParentNav -> Triple("📁 ..", TermGeminiBlue, true)
                        entry.isDir -> Triple(
                            (if (isHidden) "🔒 " else "📁 ") + entry.name,
                            if (isHidden) Color(0xFF60A5FA) else TermDirBlue,
                            true
                        )
                        else -> {
                            val style = classifyFileStyle(entry.name, false, false, entry.isExec)
                            Triple("${getFileEmoji(entry.name)} ${entry.name}", style.first, style.second)
                        }
                    }

                    Box {
                        Text(
                            text = labelText,
                            color = textColor,
                            fontSize = 12.5.sp,
                            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        onHideKeyboard()
                                        if (entry.isParentNav) {
                                            onNavigateParent()
                                        } else if (entry.isDir) {
                                            onNavigateDir(entry.fullPath)
                                        } else {
                                            showTapMenu = true
                                        }
                                    },
                                    onLongClick = {
                                        onHideKeyboard()
                                        if (!entry.isParentNav) {
                                            showLongTapMenu = true
                                        }
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )

                        DropdownMenu(
                            expanded = showTapMenu,
                            onDismissRequest = {
                                showTapMenu = false
                                onHideKeyboard()
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = menuContainerColor,
                            border = effectiveBorder
                        ) {
                            if (isAudioFile) {
                                DropdownMenuItem(
                                    text = { Text("Play Audio", color = TermMediaMagenta, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.PlayArrow, null, tint = TermMediaMagenta) },
                                    onClick = {
                                        showTapMenu = false
                                        resolvedAudioController.playFromTarget(entry.fullPath)
                                    }
                                )
                            }
                            if (isImageFile) {
                                DropdownMenuItem(
                                    text = { Text("Flash to Boot", color = TermArchiveRed, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.SystemUpdate, null, tint = TermArchiveRed) },
                                    onClick = {
                                        showTapMenu = false
                                        onPrepareFlashImage(entry, "boot")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Flash to Recovery", color = TermConfigOrange, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.Memory, null, tint = TermConfigOrange) },
                                    onClick = {
                                        showTapMenu = false
                                        onPrepareFlashImage(entry, "recovery")
                                    }
                                )
                            }
                            if (isApkOrBundle) {
                                DropdownMenuItem(
                                    text = { Text("Install APK / Split", color = TermExecGreen, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.Android, null, tint = TermExecGreen) },
                                    onClick = {
                                        showTapMenu = false
                                        onRunUniversalApkInstall(entry.fullPath, entry.name)
                                    }
                                )
                            }
                            if (isZipFile) {
                                DropdownMenuItem(
                                    text = { Text("Extract", color = TermGeminiMint, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.FolderZip, null, tint = TermGeminiMint) },
                                    onClick = {
                                        showTapMenu = false
                                        onExtractZipEntry(entry)
                                    }
                                )
                            }
                            if (isTextEditable) {
                                DropdownMenuItem(
                                    text = { Text("View", color = TermGeminiMint, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Filled.Terminal, null, tint = TermGeminiMint) },
                                    onClick = {
                                        showTapMenu = false
                                        onViewTextFile(entry)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit Text", color = TermTextLight, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null, tint = TermGeminiBlue) },
                                    onClick = {
                                        showTapMenu = false
                                        onEditTextFile(entry)
                                    }
                                )
                            }
                            if (isScriptFile) {
                                DropdownMenuItem(
                                    text = { Text("Run Script / Binary", color = TermExecGreen, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Filled.PlayArrow, null, tint = TermExecGreen) },
                                    onClick = {
                                        showTapMenu = false
                                        onExecuteEntry(entry)
                                    }
                                )
                            }
                            if (!hasSpecializedTapAction) {
                                DropdownMenuItem(
                                    text = { Text("Open With System", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = TermGeminiBlue) },
                                    onClick = {
                                        showTapMenu = false
                                        onOpenWithSystem(File(entry.fullPath))
                                    }
                                )
                            }

                            HorizontalDivider(color = Color(0xFF2A303C), thickness = 0.5.dp)

                            DropdownMenuItem(
                                text = { Text("Rename", color = TermTextLight) },
                                leadingIcon = { Icon(Icons.Filled.Edit, null, tint = KaliPathGray) },
                                onClick = {
                                    showTapMenu = false
                                    onRequestRename(entry)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (currentlyHidden) "Show" else "Hide", color = TermTextLight) },
                                leadingIcon = {
                                    Icon(
                                        if (currentlyHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        null,
                                        tint = KaliPathGray
                                    )
                                },
                                onClick = {
                                    showTapMenu = false
                                    val newName = if (currentlyHidden) entry.name.removePrefix(".") else ".${entry.name}"
                                    if (newName.isNotEmpty()) {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                renameOrMoveEntry(entry, newName, activeSession.isRootShell)
                                            }
                                            if (ok) {
                                                Toast.makeText(context, "Renamed to $newName", Toast.LENGTH_SHORT).show()
                                                onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                                            } else {
                                                Toast.makeText(context, "Failed to rename", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    showTapMenu = false
                                    onRequestDelete(entry)
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = showLongTapMenu,
                            onDismissRequest = {
                                showLongTapMenu = false
                                onHideKeyboard()
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = menuContainerColor,
                            border = effectiveBorder
                        ) {
                            if (entry.isDir) {
                                DropdownMenuItem(
                                    text = { Text("Insert Path", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Input, null, tint = TermGeminiBlue) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onInsertPath(entry.fullPath)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy Path", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, null, tint = KaliPathGray) },
                                    onClick = {
                                        showLongTapMenu = false
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("nextterm_path", entry.fullPath))
                                        Toast.makeText(context, "Copied: ${entry.fullPath}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null, tint = KaliPathGray) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onRequestRename(entry)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (currentlyHidden) "Show" else "Hide", color = TermTextLight) },
                                    leadingIcon = {
                                        Icon(
                                            if (currentlyHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            null,
                                            tint = KaliPathGray
                                        )
                                    },
                                    onClick = {
                                        showLongTapMenu = false
                                        val newName = if (currentlyHidden) entry.name.removePrefix(".") else ".${entry.name}"
                                        if (newName.isNotEmpty()) {
                                            scope.launch {
                                                val ok = withContext(Dispatchers.IO) {
                                                    renameOrMoveEntry(entry, newName, activeSession.isRootShell)
                                                }
                                                if (ok) {
                                                    Toast.makeText(context, "Renamed to $newName", Toast.LENGTH_SHORT).show()
                                                    onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                                                } else {
                                                    Toast.makeText(context, "Failed to rename", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = {
                                        showLongTapMenu = false
                                        onRequestDelete(entry)
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Open With System", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = TermGeminiBlue) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onOpenWithSystem(File(entry.fullPath))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Run", color = TermExecGreen, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Filled.PlayArrow, null, tint = TermExecGreen) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onExecuteEntry(entry)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null, tint = TermGeminiBlue) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onEditTextFile(entry)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Insert Path", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Input, null, tint = TermGeminiMint) },
                                    onClick = {
                                        showLongTapMenu = false
                                        onInsertPath(entry.fullPath)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy Path", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, null, tint = KaliPathGray) },
                                    onClick = {
                                        showLongTapMenu = false
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("nextterm_path", entry.fullPath))
                                        Toast.makeText(context, "Copied: ${entry.fullPath}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Chmod 755 (+x)", color = TermTextLight) },
                                    leadingIcon = { Icon(Icons.Filled.LockOpen, null, tint = TermConfigOrange) },
                                    onClick = {
                                        showLongTapMenu = false
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                chmodEntry(entry.fullPath, "755", activeSession.isRootShell)
                                            }
                                            Toast.makeText(
                                                context,
                                                if (ok) "chmod 755 ${entry.name}" else "Failed chmod",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onRefreshFm(activeSession.currentDir, activeSession.isRootShell)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = if (visualConfig.hasCustomBg) Color(0xFF1F242D).copy(alpha = 0.45f) else Color(0xFF1F242D),
                        thickness = 0.5.dp
                    )
                }
            }

            // Integrated Audio Player Footer: Prev | Play/Pause | Next | List | Stop
            NextAudioPlayerBar(
                controller = resolvedAudioController,
                headerBgColor = fmHeaderColor,
                menuBgColor = menuContainerColor,
                border = effectiveBorder,
                accentMagenta = TermMediaMagenta,
                accentMint = TermGeminiMint,
                accentBlue = TermGeminiBlue,
                accentRed = KaliRootRed,
                textLight = TermTextLight,
                textMuted = KaliPathGray,
                dividerColor = dividerColor
            )
        }
    }
}
