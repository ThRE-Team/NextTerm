/*
 * EditText - Integrated Text & Patch Editor with Root (su) Support
 * Copyright (C) 2026 ThRE Team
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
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
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val EDITOR_PREFS_NAME = "thre_text_editor_prefs"
private const val KEY_SHOW_LINE_NUMBERS = "show_line_numbers"
private const val KEY_WORD_WRAP = "word_wrap"
private const val KEY_FONT_SIZE = "font_size_sp"
private const val KEY_SELECT_BLOCK_MODE = "select_block_mode"

private val QuickEditorSymbols = listOf(
    "Tab" to "    ",
    "<-Tab" to "",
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

private fun shellSingleQuote(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

private fun readTextFileWithSuFallback(
    path: String,
    preferRoot: Boolean
): Result<Pair<String, Boolean>> = runCatching {
    val target = File(path)
    if (!preferRoot && target.exists() && target.canRead()) {
        return@runCatching target.readText() to false
    }

    if (target.exists() && target.canRead()) {
        val direct = runCatching { target.readText() }.getOrNull()
        if (direct != null) {
            return@runCatching direct to false
        }
    }

    val escaped = shellSingleQuote(path)
    val proc = ProcessBuilder("su", "-c", "cat $escaped")
        .start()
    val stdout = proc.inputStream.bufferedReader().readText()
    val stderr = proc.errorStream.bufferedReader().readText().trim()
    val exitCode = proc.waitFor()
    if (exitCode != 0) {
        error(stderr.ifBlank { "Failed to read file with su (exit=$exitCode)" })
    }
    stdout to true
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

    val blockStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0))
        .let { if (selStart == 0 || it == -1) 0 else it + 1 }

    val effectiveEnd = if (selEnd > selStart && text.getOrNull(selEnd - 1) == '\n') {
        selEnd - 1
    } else {
        selEnd
    }
    val blockEnd = text.indexOf('\n', effectiveEnd)
        .let { if (it == -1) text.length else it }

    val selectedBlock = text.substring(blockStart, blockEnd)
    val indentedBlock = selectedBlock
        .split('\n')
        .joinToString("\n") { line -> indent + line }

    val newText = StringBuilder(text)
        .replace(blockStart, blockEnd, indentedBlock)
        .toString()

    return TextFieldValue(
        text = newText,
        selection = TextRange(blockStart, blockStart + indentedBlock.length)
    )
}

private fun applyBlockOutdent(
    current: TextFieldValue,
    indentWidth: Int = 4
): TextFieldValue {
    val text = current.text
    val selStart = current.selection.min.coerceIn(0, text.length)
    val selEnd = current.selection.max.coerceIn(0, text.length)

    val blockStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0))
        .let { if (selStart == 0 || it == -1) 0 else it + 1 }

    val effectiveEnd = if (selEnd > selStart && text.getOrNull(selEnd - 1) == '\n') {
        selEnd - 1
    } else {
        selEnd
    }
    val blockEnd = text.indexOf('\n', effectiveEnd)
        .let { if (it == -1) text.length else it }

    val selectedBlock = text.substring(blockStart, blockEnd)
    val outdentedBlock = selectedBlock
        .split('\n')
        .joinToString("\n") { line ->
            when {
                line.startsWith("\t") -> line.removePrefix("\t")
                else -> {
                    var removeCount = 0
                    while (removeCount < indentWidth &&
                        removeCount < line.length &&
                        line[removeCount] == ' '
                    ) {
                        removeCount++
                    }
                    line.substring(removeCount)
                }
            }
        }

    val newText = StringBuilder(text)
        .replace(blockStart, blockEnd, outdentedBlock)
        .toString()

    val newSelection = if (current.selection.collapsed) {
        val removed = (blockEnd - blockStart) - outdentedBlock.length
        TextRange((selStart - removed).coerceAtLeast(blockStart))
    } else {
        TextRange(blockStart, blockStart + outdentedBlock.length)
    }

    return TextFieldValue(
        text = newText,
        selection = newSelection
    )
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

    val fileName = remember(filePath) {
        filePath?.let { File(it).name }?.ifBlank { "untitled.txt" } ?: "untitled.txt"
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

    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }

    LaunchedEffect(filePath, isRoot) {
        if (!filePath.isNullOrBlank()) {
            val readResult = withContext(Dispatchers.IO) {
                readTextFileWithSuFallback(filePath, preferRoot = isRoot)
            }
            readResult.onSuccess { (loaded, viaSu) ->
                usedRootAccess = usedRootAccess || viaSu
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

    fun saveFile(exitAfterSave: Boolean = false) {
        val contentToSave = fieldValue.text
        val targetPath = if (!filePath.isNullOrBlank()) {
            filePath
        } else {
            "/storage/emulated/0/NextTerm/$fileName"
        }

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

    val editorTextStyle = TextStyle(
        color = textColor,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
        fontFamily = FontFamily.Monospace,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    val subtitleText = buildString {
        if (usedRootAccess) append("[su] ")
        if (!filePath.isNullOrBlank()) {
            append(filePath)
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
                NextSimpleTopBar(
                    title = if (isDirty) "$fileName *" else fileName,
                    subtitle = subtitleText,
                    pillBorder = cardBorder,
                    onBack = { handleBackPress() },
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
                    }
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
                            val digits = lineCount.toString().length.coerceAtLeast(2)
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(gutterBgColor)
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                for (line in 1..lineCount) {
                                    Text(
                                        text = line.toString().padStart(digits, ' '),
                                        style = editorTextStyle.copy(color = subTextColor),
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false
                                    )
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
                                                    fontFamily = if (option == SelectBlockMode.AUTO) {
                                                        FontFamily.Default
                                                    } else {
                                                        FontFamily.Monospace
                                                    },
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
                                            val updated = when (label) {
                                                "Tab" -> applyBlockIndent(fieldValue)
                                                "<-Tab" -> applyBlockOutdent(fieldValue)
                                                else -> insertAtSelection(fieldValue, symbol)
                                            }
                                            updateTextWithHistory(updated)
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
                                        fontFamily = FontFamily.Monospace,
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
