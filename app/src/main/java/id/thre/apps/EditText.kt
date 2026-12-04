/*
 *  EditText - Integrated Text & Patch Editor with Root (su) Support
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val EDITOR_PREFS_NAME = "thre_text_editor_prefs"
private const val KEY_SHOW_LINE_NUMBERS = "show_line_numbers"
private const val KEY_WORD_WRAP = "word_wrap"
private const val KEY_FONT_SIZE = "font_size_sp"
private const val KEY_SELECT_BLOCK_MODE = "select_block_mode"
private const val DEFAULT_NEW_FILE_DIR = "/storage/emulated/0/NextTerm"

private val QuickEditorSymbols = listOf(
    "{" to "{",
    "}" to "}",
    "(" to "(",
    ")" to ")",
    "[" to "[",
    "]" to "]",
    "\"" to "\"",
    "'" to "'",
    "=" to "=",
    "+" to "+",
    "-" to "-",
    "@@" to "@@ ",
    "/" to "/",
    "\\" to "\\",
    ";" to ";"
)

private fun generateDefaultNoteName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return "note_$stamp.txt"
}

private fun sanitizeFileName(raw: String, fallback: String): String {
    val cleaned = raw.trim()
        .replace('/', '_')
        .replace('\\', '_')
        .trim('.')
    if (cleaned.isEmpty()) return fallback
    return if (cleaned.contains('.')) cleaned else "$cleaned.txt"
}

private fun shellSingleQuote(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

private fun writeTextFileWithSuFallback(
    path: String,
    content: String,
    preferRoot: Boolean
): Result<Pair<String, Boolean>> = runCatching {
    val target = File(path)
    val canDirectWrite = !preferRoot && (
        (target.exists() && target.canWrite()) ||
            (!target.exists() && (target.parentFile?.canWrite() == true || target.parentFile?.mkdirs() == true))
        )

    if (canDirectWrite) {
        val directOk = runCatching {
            target.parentFile?.mkdirs()
            target.writeText(content)
            true
        }.getOrDefault(false)
        if (directOk) {
            return@runCatching target.name to false
        }
    }

    val escapedPath = shellSingleQuote(path)
    val escapedParent = target.parentFile?.absolutePath?.let { shellSingleQuote(it) }
    val rootCmd = buildString {
        if (!escapedParent.isNullOrBlank()) {
            append("mkdir -p ")
            append(escapedParent)
            append(" && ")
        }
        append("cat > ")
        append(escapedPath)
    }

    val proc = ProcessBuilder("su", "-c", rootCmd)
        .redirectErrorStream(true)
        .start()
    proc.outputStream.bufferedWriter().use { writer ->
        writer.write(content)
    }
    val output = proc.inputStream.bufferedReader().readText().trim()
    val exitCode = proc.waitFor()
    if (exitCode != 0) {
        error(output.ifBlank { "Failed to save file with su (exit=$exitCode)" })
    }
    target.name to true
}

private fun readTextFileWithSuFallback(
    path: String,
    preferRoot: Boolean
): Result<Pair<String, Boolean>> = runCatching {
    val file = File(path)
    if (!preferRoot && file.exists() && file.canRead()) {
        return@runCatching file.readText(Charsets.UTF_8) to false
    }
    val proc = ProcessBuilder("su", "-c", "cat ${shellSingleQuote(path)}")
        .redirectErrorStream(true)
        .start()
    val out = proc.inputStream.bufferedReader().readText()
    val code = proc.waitFor()
    if (code != 0) {
        error(out.trim().ifBlank { "Failed to read file with su (exit=$code)" })
    }
    out to true
}

private fun insertAtSelection(
    current: TextFieldValue,
    insertion: String
): TextFieldValue {
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(0, current.text.length)
    val newText = StringBuilder(current.text)
        .replace(start, end, insertion)
        .toString()
    val newCursor = start + insertion.length
    return TextFieldValue(
        text = newText,
        selection = TextRange(newCursor)
    )
}

private fun applyBlockIndent(
    current: TextFieldValue,
    indent: String = "    "
): TextFieldValue {
    val text = current.text
    if (current.selection.collapsed) {
        return insertAtSelection(current, indent)
    }
    val selStart = current.selection.min.coerceIn(0, text.length)
    val selEnd = current.selection.max.coerceIn(0, text.length)
    val blockStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0)).let {
        if (it < 0) 0 else it + 1
    }
    val blockEnd = if (selEnd > blockStart && text.getOrNull(selEnd - 1) == '\n') {
        selEnd - 1
    } else {
        selEnd
    }
    val targetSlice = text.substring(blockStart, blockEnd)
    val lines = targetSlice.split('\n')
    val indentedLines = lines.map { line -> "$indent$line" }
    val replacement = indentedLines.joinToString("\n")
    val updatedText = text.replaceRange(blockStart, blockEnd, replacement)
    val delta = replacement.length - targetSlice.length
    val newEnd = (selEnd + delta).coerceIn(blockStart, updatedText.length)
    return TextFieldValue(
        text = updatedText,
        selection = TextRange(blockStart, newEnd)
    )
}

private fun applyBlockOutdent(
    current: TextFieldValue,
    indent: String = "    "
): TextFieldValue {
    val text = current.text
    if (text.isEmpty()) return current

    val selStart = current.selection.min.coerceIn(0, text.length)
    val selEnd = current.selection.max.coerceIn(0, text.length)
    val blockStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0)).let {
        if (it < 0) 0 else it + 1
    }
    val blockEnd = if (!current.selection.collapsed && selEnd > blockStart && text.getOrNull(selEnd - 1) == '\n') {
        selEnd - 1
    } else if (current.selection.collapsed) {
        text.indexOf('\n', selStart).let { if (it < 0) text.length else it }
    } else {
        selEnd
    }

    val targetSlice = text.substring(blockStart, blockEnd)
    var removedFromFirst = 0
    var totalRemoved = 0
    val outdentedLines = targetSlice.split('\n').mapIndexed { idx, line ->
        val removed = when {
            line.startsWith(indent) -> indent.length
            line.startsWith("\t") -> 1
            else -> line.takeWhile { it == ' ' }.length.coerceAtMost(indent.length)
        }
        if (idx == 0) removedFromFirst = removed
        totalRemoved += removed
        line.substring(removed)
    }

    val replacement = outdentedLines.joinToString("\n")
    val updatedText = text.replaceRange(blockStart, blockEnd, replacement)
    return if (current.selection.collapsed) {
        val newCursor = (selStart - removedFromFirst).coerceIn(blockStart, updatedText.length)
        TextFieldValue(text = updatedText, selection = TextRange(newCursor))
    } else {
        val newEnd = (selEnd - totalRemoved).coerceIn(blockStart, updatedText.length)
        TextFieldValue(text = updatedText, selection = TextRange(blockStart, newEnd))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EditTextScreen(
    filePath: String? = null,
    initialContent: String = "",
    isRoot: Boolean = false,
    onBack: () -> Unit,
    onSaved: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences(EDITOR_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val visualConfig = rememberNextVisualConfig()
    val cardBorder = rememberNextBorder()

    var showLineNumbers by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_LINE_NUMBERS, true))
    }
    var wordWrap by remember {
        mutableStateOf(prefs.getBoolean(KEY_WORD_WRAP, true))
    }
    var fontSizeSp by remember {
        mutableFloatStateOf(prefs.getFloat(KEY_FONT_SIZE, 13.5f).coerceIn(11f, 22f))
    }
    var selectMode by remember {
        mutableStateOf(
            SelectBlockMode.fromId(
                prefs.getString(KEY_SELECT_BLOCK_MODE, SelectBlockMode.AUTO.id)
            )
        )
    }
    var showSelectModeMenu by remember { mutableStateOf(false) }

    var usedRootAccess by remember(isRoot) { mutableStateOf(isRoot) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Track resolved file path once saved (for new files opened without filePath)
    var activeFilePath by remember(filePath) {
        mutableStateOf(filePath?.takeIf { it.isNotBlank() })
    }
    var draftNewFileName by remember(filePath) {
        mutableStateOf(generateDefaultNoteName())
    }
    var showNameInputDialog by remember { mutableStateOf(false) }
    var pendingExitAfterName by remember { mutableStateOf(false) }

    val fileName = remember(activeFilePath, draftNewFileName) {
        activeFilePath?.let { File(it).name }?.ifBlank { draftNewFileName } ?: draftNewFileName
    }

    var savedSnapshot by remember { mutableStateOf(initialContent) }
    var fieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialContent,
                selection = TextRange(initialContent.length)
            )
        )
    }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }

    LaunchedEffect(filePath, isRoot) {
        if (!filePath.isNullOrBlank()) {
            val readResult = withContext(Dispatchers.IO) {
                readTextFileWithSuFallback(filePath, preferRoot = isRoot)
            }
            readResult.onSuccess { (loaded, viaSu) ->
                usedRootAccess = usedRootAccess || viaSu
                activeFilePath = filePath
                savedSnapshot = loaded
                fieldValue = TextFieldValue(
                    text = loaded,
                    selection = TextRange(0)
                )
                undoStack.clear()
                redoStack.clear()
            }.onFailure { err ->
                if (initialContent.isEmpty()) {
                    Toast.makeText(
                        context,
                        "Failed to read file: ${err.message ?: "error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val isDirty = fieldValue.text != savedSnapshot
    val lineCount = remember(fieldValue.text) {
        if (fieldValue.text.isEmpty()) 1 else fieldValue.text.count { it == '\n' } + 1
    }

    fun performWriteToPath(targetPath: String, exitAfterSave: Boolean = false) {
        val contentToSave = fieldValue.text
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                writeTextFileWithSuFallback(
                    path = targetPath,
                    content = contentToSave,
                    preferRoot = usedRootAccess
                )
            }
            result.onSuccess { (savedName, viaSu) ->
                usedRootAccess = usedRootAccess || viaSu
                activeFilePath = targetPath
                savedSnapshot = contentToSave
                val modeBadge = if (viaSu) " [su]" else ""
                Toast.makeText(context, "Saved: $savedName$modeBadge", Toast.LENGTH_SHORT).show()
                onSaved?.invoke(targetPath)
                if (exitAfterSave) {
                    onBack()
                }
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Failed to save: ${err.message ?: "error"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun saveFile(exitAfterSave: Boolean = false) {
        val existingPath = activeFilePath
        if (!existingPath.isNullOrBlank()) {
            performWriteToPath(existingPath, exitAfterSave = exitAfterSave)
        } else {
            pendingExitAfterName = exitAfterSave
            showNameInputDialog = true
        }
    }

    fun handleBackPress() {
        if (isDirty) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler {
        handleBackPress()
    }

    fun updateTextWithHistory(next: TextFieldValue) {
        if (next.text != fieldValue.text) {
            undoStack.add(fieldValue)
            if (undoStack.size > 60) {
                undoStack.removeAt(0)
            }
            redoStack.clear()
        }
        fieldValue = next
    }

    if (showNameInputDialog) {
        var nameInput by remember(draftNewFileName) { mutableStateOf(draftNewFileName) }
        AlertDialog(
            onDismissRequest = {
                showNameInputDialog = false
                pendingExitAfterName = false
            },
            title = { Text("Save New File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Directory: $DEFAULT_NEW_FILE_DIR",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("File name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val fallback = generateDefaultNoteName()
                        val resolvedName = sanitizeFileName(nameInput, fallback)
                        draftNewFileName = resolvedName
                        val targetPath = "$DEFAULT_NEW_FILE_DIR/$resolvedName"
                        val shouldExit = pendingExitAfterName
                        showNameInputDialog = false
                        pendingExitAfterName = false
                        performWriteToPath(targetPath, exitAfterSave = shouldExit)
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNameInputDialog = false
                        pendingExitAfterName = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Unsaved Changes") },
            text = { Text("Save changes to $fileName before exiting?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        saveFile(exitAfterSave = true)
                    }
                ) {
                    Text("Save & Exit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text("Discard")
                }
            }
        )
    }

    val textColor = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subTextColor = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val editorSurfaceColor = if (visualConfig.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainer.copy(
            alpha = visualConfig.surfaceOpacity.coerceIn(0.65f, 0.92f)
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val gutterBgColor = if (visualConfig.hasCustomBg) {
        Color.Black.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
    }

    // Use system default font family
    val editorTextStyle = TextStyle(
        color = textColor,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
        fontFamily = FontFamily.Default,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    val subtitleText = buildString {
        if (usedRootAccess) append("[su] ")
        if (!activeFilePath.isNullOrBlank()) {
            append(activeFilePath)
        } else {
            append("$lineCount lines")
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
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (isDirty) "$fileName *" else fileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                            if (subtitleText.isNotEmpty()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { handleBackPress() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                showLineNumbers = !showLineNumbers
                                prefs.edit()
                                    .putBoolean(KEY_SHOW_LINE_NUMBERS, showLineNumbers)
                                    .apply()
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FormatListNumbered,
                                contentDescription = "Toggle Line Numbers",
                                tint = if (showLineNumbers) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    subTextColor
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = { saveFile() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = "Save File",
                                tint = if (isDirty) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    textColor
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    ),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NextCard(
                    cornerRadius = 18.dp,
                    border = cardBorder,
                    containerColor = editorSurfaceColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScrollState)
                    ) {
                        if (showLineNumbers) {
                            val layout = textLayoutResult
                            val visualLines = layout?.lineCount ?: lineCount
                            val digits = lineCount.toString().length.coerceAtLeast(2)

                            val visualToLogicalLine: Array<Int?> = remember(fieldValue.text, layout, lineCount) {
                                if (layout == null || layout.lineCount == 0) {
                                    Array(lineCount) { idx -> idx + 1 }
                                } else {
                                    val logicalLineStartOffsets = IntArray(lineCount)
                                    var currentLine = 0
                                    logicalLineStartOffsets[0] = 0
                                    for (i in fieldValue.text.indices) {
                                        if (fieldValue.text[i] == '\n' && currentLine + 1 < lineCount) {
                                            currentLine++
                                            logicalLineStartOffsets[currentLine] = i + 1
                                        }
                                    }
                                    val startVisualToLogical = mutableMapOf<Int, Int>()
                                    for (lIdx in 0 until lineCount) {
                                        val safeOffset = logicalLineStartOffsets[lIdx]
                                            .coerceIn(0, layout.layoutInput.text.length)
                                        val vLine = layout.getLineForOffset(safeOffset)
                                        if (!startVisualToLogical.containsKey(vLine)) {
                                            startVisualToLogical[vLine] = lIdx + 1
                                        }
                                    }
                                    Array(layout.lineCount) { vIdx -> startVisualToLogical[vIdx] }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(gutterBgColor)
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                for (vIdx in 0 until visualLines) {
                                    val rowHeightModifier = if (layout != null && vIdx < layout.lineCount) {
                                        val hPx = (layout.getLineBottom(vIdx) - layout.getLineTop(vIdx))
                                            .coerceAtLeast(0f)
                                        Modifier.height(with(density) { hPx.toDp() })
                                    } else {
                                        Modifier
                                    }
                                    val lineNumStr = visualToLogicalLine
                                        .getOrNull(vIdx)
                                        ?.toString()
                                        ?.padStart(digits, ' ')
                                        ?: ""

                                    Box(
                                        modifier = rowHeightModifier,
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = lineNumStr,
                                            style = editorTextStyle.copy(color = subTextColor),
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        val fieldModifier = if (wordWrap) {
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                        } else {
                            Modifier
                                .horizontalScroll(horizontalScrollState)
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                        }

                        BasicTextField(
                            value = fieldValue,
                            onValueChange = { updateTextWithHistory(it) },
                            onTextLayout = { textLayoutResult = it },
                            textStyle = editorTextStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = fieldModifier,
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (fieldValue.text.isEmpty()) {
                                        Text(
                                            text = "Write or edit text / patch here...",
                                            style = editorTextStyle.copy(color = subTextColor)
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }

                NextCard(
                    cornerRadius = 16.dp,
                    border = cardBorder,
                    containerColor = editorSurfaceColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (undoStack.isNotEmpty()) {
                                        val prev = undoStack.removeAt(undoStack.lastIndex)
                                        redoStack.add(fieldValue)
                                        fieldValue = prev
                                    }
                                },
                                enabled = undoStack.isNotEmpty(),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        val next = redoStack.removeAt(redoStack.lastIndex)
                                        undoStack.add(fieldValue)
                                        fieldValue = next
                                    }
                                },
                                enabled = redoStack.isNotEmpty(),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = "Redo",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    wordWrap = !wordWrap
                                    prefs.edit().putBoolean(KEY_WORD_WRAP, wordWrap).apply()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.WrapText,
                                    contentDescription = "Toggle Word Wrap",
                                    tint = if (wordWrap) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        subTextColor
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    fontSizeSp = (fontSizeSp - 1f).coerceIn(11f, 22f)
                                    prefs.edit().putFloat(KEY_FONT_SIZE, fontSizeSp).apply()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextDecrease,
                                    contentDescription = "Decrease Font Size",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    fontSizeSp = (fontSizeSp + 1f).coerceIn(11f, 22f)
                                    prefs.edit().putFloat(KEY_FONT_SIZE, fontSizeSp).apply()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextIncrease,
                                    contentDescription = "Increase Font Size",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            onClick = {
                                                fieldValue = smartSelectOrSelectAll(
                                                    current = fieldValue,
                                                    mode = selectMode,
                                                    fileName = fileName
                                                )
                                            },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showSelectModeMenu = true
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SelectAll,
                                        contentDescription = "Select All / Smart Block Select (${selectMode.label})",
                                        tint = if (!fieldValue.selection.collapsed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            textColor
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSelectModeMenu,
                                    onDismissRequest = { showSelectModeMenu = false },
                                    modifier = Modifier.heightIn(max = 320.dp)
                                ) {
                                    SelectBlockMode.entries.forEach { option ->
                                        val isSelected = option == selectMode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontFamily = FontFamily.Default,
                                                    fontWeight = if (isSelected) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Normal
                                                    },
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                selectMode = option
                                                prefs.edit()
                                                    .putString(KEY_SELECT_BLOCK_MODE, option.id)
                                                    .apply()
                                                showSelectModeMenu = false
                                                if (!fieldValue.selection.collapsed) {
                                                    fieldValue = smartSelectOrSelectAll(
                                                        current = fieldValue,
                                                        mode = option,
                                                        fileName = fileName
                                                    )
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Select mode: ${option.label}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // Tab & <-Tab placed right next to SelectAll
                            listOf(
                                "Tab" to { applyBlockIndent(fieldValue) },
                                "<-Tab" to { applyBlockOutdent(fieldValue) }
                            ).forEach { (tabLabel, transform) ->
                                TextButton(
                                    onClick = { updateTextWithHistory(transform()) },
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Default,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    val selectedText = if (!fieldValue.selection.collapsed) {
                                        val s = fieldValue.selection.min.coerceIn(0, fieldValue.text.length)
                                        val e = fieldValue.selection.max.coerceIn(0, fieldValue.text.length)
                                        fieldValue.text.substring(s, e)
                                    } else {
                                        fieldValue.text
                                    }
                                    clipboard.setText(AnnotatedString(selectedText))
                                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    val clipText = clipboard.getText()?.text.orEmpty()
                                    if (clipText.isNotEmpty()) {
                                        updateTextWithHistory(insertAtSelection(fieldValue, clipText))
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = "Paste",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickEditorSymbols.forEach { (label, symbol) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            updateTextWithHistory(insertAtSelection(fieldValue, symbol))
                                        }
                                        .then(
                                            if (cardBorder != null) {
                                                Modifier.border(
                                                    width = cardBorder.width,
                                                    brush = cardBorder.brush,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Default,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
