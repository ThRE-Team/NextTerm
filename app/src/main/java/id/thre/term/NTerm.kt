/*
 * NextTerm - Integrated Root Terminal & Split File Manager
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.term

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.StrictMode
import android.util.Base64
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.thre.apps.EditTextScreen
import id.thre.apps.NextExpandedMediaPlayer
import id.thre.apps.NextMediaController
import id.thre.apps.NextTabMiniMediaControl
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreTextPrimary
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
private val NoOpBringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float
    ): Float = 0f
}

@Composable
fun NTermScreen(
    initialFmMode: Int = FM_MODE_CLOSED,
    onBack: (() -> Unit)? = null
) {
    NTermScreenStandalone(
        initialFmMode = initialFmMode,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NTermScreenStandalone(
    initialFmMode: Int = FM_MODE_CLOSED,
    onBack: (() -> Unit)? = null
) {
    var editingEntry by remember { mutableStateOf<NextTermFmEntry?>(null) }
    val mediaController = remember { NextMediaController() }
    var isMediaExpanded by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? Activity

    DisposableEffect(lifecycleOwner, activity) {
        val window = activity?.window
        val originalSoftInputMode = window?.attributes?.softInputMode

        fun applyResizeMode() {
            @Suppress("DEPRECATION")
            window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
        }

        applyResizeMode()

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START,
                Lifecycle.Event.ON_RESUME -> applyResizeMode()
                Lifecycle.Event.ON_PAUSE -> {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (originalSoftInputMode != null) {
                window.setSoftInputMode(originalSoftInputMode)
            }
        }
    }

    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
    val fallbackMenuBorder = BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    val effectiveMenuBorder = cardBorder ?: fallbackMenuBorder

    val termPrefs = remember(context) {
        context.getSharedPreferences(NEXTTERM_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val apkScriptB64 = remember {
        Base64.encodeToString(UNIVERSAL_APK_SCRIPT.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    val navBarInsetDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val resolvedBottomPadding = maxOf(imeBottomDp, navBarInsetDp)

    val deviceCodename = remember { resolveDeviceCodename() }

    var nextTabNumber by remember { mutableIntStateOf(2) }
    val sessions = remember {
        mutableStateListOf(TerminalSessionState(id = 1, title = "Tab 1"))
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    val activeSession = sessions.getOrElse(activeTabIndex) { sessions.first() }

    // 3-Mode File Manager State: Closed -> Split -> Fullscreen
    var fmMode by remember { mutableIntStateOf(initialFmMode) }
    var isVerticalSplit by remember { mutableStateOf(false) }
    val fmEntries = remember { mutableStateListOf<NextTermFmEntry>() }
    val fmNavHistory = remember { mutableStateListOf<String>() }

    // Dialog & Bottom Menu States
    var renameTarget by remember { mutableStateOf<NextTermFmEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<NextTermFmEntry?>(null) }
    var flashRequest by remember { mutableStateOf<FlashImageRequest?>(null) }
    var editorRequest by remember { mutableStateOf<TextEditorRequest?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showHistoryMenu by remember { mutableStateOf(false) }
    var isHistoryLoadMode by remember { mutableStateOf(false) }
    val savedHistoryFiles = remember { mutableStateListOf<NextTermFmEntry>() }

    val terminalScrollState = rememberScrollState()

    LaunchedEffect(activeSession.scrollTrigger, activeTabIndex) {
        terminalScrollState.scrollTo(terminalScrollState.maxValue)
    }

    fun hideKeyboardCompletely() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun showTerminalKeyboard() {
        runCatching { inputFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    fun syncScreenText(session: TerminalSessionState, autoScroll: Boolean = true) {
        session.screenAnnotated = session.screenBuilder.toAnnotatedString()
        if (autoScroll) {
            session.scrollTrigger++
        }
    }

    fun trimBufferIfNeeded(session: TerminalSessionState) {
        if (session.screenBuilder.length > MAX_BUFFER_CHARS) {
            val current = session.screenBuilder.toAnnotatedString()
            var cut = TRIM_BUFFER_CHARS
            while (cut < current.length && current[cut] != '\n') {
                cut++
            }
            if (cut < current.length) cut++
            val kept = current.subSequence(cut, current.length)
            session.screenBuilder = AnnotatedString.Builder().apply {
                append(kept)
            }
        }
    }

    fun appendColored(session: TerminalSessionState, text: String, color: Color, bold: Boolean = false) {
        session.screenBuilder.withStyle(
            SpanStyle(
                color = color,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
            )
        ) {
            append(text)
        }
        if (session.captureLastOutput) {
            session.lastOutputBuffer.append(text)
        }
        trimBufferIfNeeded(session)
    }

    fun appendPromptHeaderToBuffer(session: TerminalSessionState) {
        val accent = if (session.isRootShell) KaliRootRed else KaliUserGreen
        appendColored(session, "┌──(", KaliLineBlue, false)
        appendColored(session, deviceCodename, accent, true)
        appendColored(session, ")—[", KaliLineBlue, false)
        appendColored(session, session.currentDir, KaliPathGray, false)
        appendColored(session, "]\n", KaliLineBlue, false)
        appendColored(session, "└─", KaliLineBlue, false)
        appendColored(session, if (session.isRootShell) "# " else "$ ", accent, true)
    }

    fun quoteShellPath(path: String): String {
        if (path.isEmpty()) return "'/'"
        return "'" + path.replace("'", "'\\''") + "'"
    }

    fun stopShellSession(session: TerminalSessionState) {
        session.sessionGeneration++
        try {
            session.shellWriter?.apply {
                write("exit\n")
                flush()
                close()
            }
        } catch (_: Exception) {
        }
        session.shellWriter = null
        try {
            session.shellProcess?.destroy()
        } catch (_: Exception) {
        }
        session.shellProcess = null
    }

    fun refreshFileManager(targetDir: String = activeSession.currentDir, rootActive: Boolean = activeSession.isRootShell) {
        if (fmMode == FM_MODE_CLOSED) return
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                loadDirectoryEntries(targetDir, rootActive)
            }
            fmEntries.clear()
            fmEntries.addAll(loaded)
        }
    }

    lateinit var startShellSession: (TerminalSessionState, Boolean, Boolean, Boolean) -> Unit

    fun isShellAlive(session: TerminalSessionState): Boolean {
        val proc = session.shellProcess ?: return false
        val writer = session.shellWriter ?: return false
        return try {
            proc.exitValue()
            false
        } catch (_: IllegalThreadStateException) {
            writer != null
        }
    }

    fun sendRawToShell(session: TerminalSessionState, command: String) {
        if (!isShellAlive(session)) {
            startShellSession(session, false, false, false)
        }
        val writer = session.shellWriter ?: return
        scope.launch(Dispatchers.IO) {
            try {
                writer.write("$command\n")
                writer.flush()
            } catch (e: Exception) {
                if (!session.isInitialRootAttempt) {
                    withContext(Dispatchers.Main) {
                        appendColored(session, "Shell write error: ${e.message}\n", KaliRootRed, false)
                        syncScreenText(session, true)
                    }
                }
            }
        }
    }

    fun sendPwdSync(session: TerminalSessionState) {
        sendRawToShell(session, "printf '${PWD_MARKER}%s\\n' \"\$PWD\"")
    }

    fun appendAnsiOrSmartLine(session: TerminalSessionState, line: String) {
        if (line.indexOf('\u001B') >= 0) {
            var currentColor = TermTextLight
            var currentBold = false
            var idx = 0
            val len = line.length

            while (idx < len) {
                val esc = line.indexOf('\u001B', idx)
                if (esc < 0) {
                    appendColored(session, line.substring(idx), currentColor, currentBold)
                    break
                }
                if (esc > idx) {
                    appendColored(session, line.substring(idx, esc), currentColor, currentBold)
                }
                if (esc + 1 < len && line[esc + 1] == '[') {
                    var mPos = esc + 2
                    while (mPos < len) {
                        val ch = line[mPos]
                        if ((ch in 'A'..'Z') || (ch in 'a'..'z')) break
                        mPos++
                    }
                    if (mPos < len && line[mPos] == 'm') {
                        val codeStr = line.substring(esc + 2, mPos)
                        val parsed = parseAnsiSgr(codeStr, currentColor, currentBold)
                        currentColor = parsed.first
                        currentBold = parsed.second
                    }
                    idx = mPos + 1
                } else {
                    idx = esc + 1
                }
            }
            return
        }

        val lower = line.lowercase(Locale.US)
        if (lower.contains("permission denied") || lower.contains("not found") ||
            lower.contains("inaccessible") || lower.contains("[error]") ||
            lower.contains("[flash failed]") || lower.contains("[flash aborted]")
        ) {
            appendColored(session, line, KaliRootRed, false)
            return
        }
        if (lower.contains("[backup ok]") || lower.contains("[flash success]") ||
            lower.startsWith("success") || lower.contains("[obb]")
        ) {
            appendColored(session, line, TermGeminiMint, true)
            return
        }

        if (session.isListingCommand) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("total ")) {
                if (isLongListingLine(trimmed)) {
                    val typeChar = trimmed[0]
                    val isDir = typeChar == 'd'
                    if (session.listingFilterMode == LIST_MODE_DIRS_ONLY && !isDir) return
                    if (session.listingFilterMode == LIST_MODE_FILES_ONLY && isDir) return

                    val lastSpace = line.lastIndexOf(' ')
                    if (lastSpace > 0 && lastSpace < line.length - 1) {
                        val prefix = line.substring(0, lastSpace + 1)
                        val fileName = line.substring(lastSpace + 1)
                        appendColored(session, prefix, KaliPathGray, false)
                        val style = classifyFileStyle(
                            fileName,
                            isDir,
                            typeChar == 'l',
                            trimmed.substring(1, 10).contains("x")
                        )
                        appendColored(session, fileName, style.first, style.second)
                        return
                    }
                } else {
                    val endsWithSlash = trimmed.endsWith("/")
                    val cleanName = if (endsWithSlash) trimmed.substring(0, trimmed.length - 1) else trimmed
                    val target = File(session.listingBaseDir, cleanName)
                    val isDir = endsWithSlash || target.isDirectory

                    if (session.listingFilterMode == LIST_MODE_DIRS_ONLY && !isDir) return
                    if (session.listingFilterMode == LIST_MODE_FILES_ONLY && isDir) return

                    val isExec = !isDir && target.canExecute()
                    val style = classifyFileStyle(cleanName, isDir, false, isExec)
                    appendColored(session, "$cleanName\n", style.first, style.second)
                    return
                }
            }
        }

        appendColored(session, line, TermTextLight, false)
    }

    startShellSession = { session: TerminalSessionState, asRoot: Boolean, isStartup: Boolean, goHomeOnSwitch: Boolean ->
        stopShellSession(session)
        val currentGen = session.sessionGeneration
        session.isInitialRootAttempt = asRoot && isStartup
        session.jumpHomeOnRootConfirm = asRoot && goHomeOnSwitch
        val homeDir = if (asRoot) "/sdcard" else "/storage/emulated/0"

        if (isStartup || (!asRoot && goHomeOnSwitch)) {
            session.currentDir = homeDir
        } else if (!asRoot && session.currentDir == "/sdcard") {
            session.currentDir = "/storage/emulated/0"
        }

        try {
            val cmd = if (asRoot) arrayOf("su") else arrayOf("/system/bin/sh")
            val pb = ProcessBuilder(*cmd).redirectErrorStream(true)
            val proc = pb.start()
            session.shellProcess = proc
            val writer = OutputStreamWriter(proc.outputStream, "UTF-8")
            session.shellWriter = writer
            session.isRootShell = asRoot

            Thread {
                var reader: BufferedReader? = null
                var rootConfirmed = false
                try {
                    val inputStream: InputStream = proc.inputStream
                    reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val currentLine = line ?: continue
                        val markerIdx = currentLine.indexOf(PWD_MARKER)
                        if (markerIdx >= 0) {
                            val prefixText = currentLine.substring(0, markerIdx)
                            val newPath = currentLine.substring(markerIdx + PWD_MARKER.length).trim()
                            val firstRootConfirm = asRoot && !rootConfirmed
                            if (firstRootConfirm) {
                                rootConfirmed = true
                                session.isInitialRootAttempt = false
                                termPrefs.edit { putBoolean(KEY_AUTO_SU, true) }
                            }
                            scope.launch(Dispatchers.Main) {
                                if (prefixText.isNotEmpty()) {
                                    appendAnsiOrSmartLine(session, "$prefixText\n")
                                }
                                if (newPath.isNotEmpty()) {
                                    session.currentDir = newPath
                                    if (sessions.getOrNull(activeTabIndex)?.id == session.id) {
                                        if (firstRootConfirm && session.jumpHomeOnRootConfirm) {
                                            fmNavHistory.clear()
                                        }
                                        refreshFileManager(newPath, session.isRootShell)
                                    }
                                }
                                syncScreenText(session, true)
                            }
                            continue
                        }

                        val rawLine = "$currentLine\n"
                        scope.launch(Dispatchers.Main) {
                            appendAnsiOrSmartLine(session, rawLine)
                            syncScreenText(session, true)
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    try {
                        reader?.close()
                    } catch (_: Exception) {
                    }
                    val confirmed = rootConfirmed
                    scope.launch(Dispatchers.Main) {
                        if (!session.isDisposed && session.sessionGeneration == currentGen && session.shellProcess === proc) {
                            if (asRoot) {
                                if (!confirmed && isStartup) {
                                    termPrefs.edit { putBoolean(KEY_AUTO_SU, false) }
                                    session.currentDir = "/storage/emulated/0"
                                } else {
                                    appendColored(session, "Root session ended, falling back to standard shell...\n", TermGeminiBlue, false)
                                }
                            }
                            startShellSession(session, false, false, false)
                            if (sessions.getOrNull(activeTabIndex)?.id == session.id) {
                                refreshFileManager(session.currentDir, false)
                            }
                            syncScreenText(session, true)
                        }
                    }
                }
            }.start()

            val fallbackDir = context.filesDir.absolutePath
            val initialTargetDir = if (asRoot && goHomeOnSwitch) "/sdcard" else session.currentDir
            sendRawToShell(session, "export PATH=/data/adb/ksu/bin/fe:/system/bin:/product/bin:/system_ext/bin:/vendor/bin:\$PATH")
            sendRawToShell(session, "export HOME=" + quoteShellPath(homeDir))
            sendRawToShell(session, "[ -d \"\$HOME\" ] || export HOME=" + quoteShellPath(fallbackDir))
            sendRawToShell(session, "ls() { command ls \"\$@\"; }")
            sendRawToShell(session, "ll() { command ls -la \"\$@\"; }")
            sendRawToShell(session, "la() { command ls -a \"\$@\"; }")
            sendRawToShell(session, "apk() { echo '$apkScriptB64' | base64 -d | sh -s -- \"\$@\"; }")
            sendRawToShell(session, "cd " + quoteShellPath(initialTargetDir) + " 2>/dev/null || cd \"\$HOME\"")
            sendPwdSync(session)

            if (!asRoot && goHomeOnSwitch && sessions.getOrNull(activeTabIndex)?.id == session.id) {
                fmNavHistory.clear()
                refreshFileManager(homeDir, false)
            }
        } catch (e: Exception) {
            if (!isStartup) {
                appendColored(session, "Failed to start shell (${if (asRoot) "su" else "sh"}): ${e.message}\n", KaliRootRed, false)
                syncScreenText(session, true)
            }
            if (asRoot) {
                startShellSession(session, false, isStartup, false)
            }
        }
    }

    DisposableEffect(Unit) {
        val autoSu = termPrefs.getBoolean(KEY_AUTO_SU, true)
        startShellSession(sessions.first(), autoSu, true, false)
        if (initialFmMode != FM_MODE_CLOSED) {
        refreshFileManager(sessions.first().currentDir, autoSu)
        }

        onDispose {
            mediaController.stopAndClose()
            sessions.forEach { s ->
                s.isDisposed = true
                stopShellSession(s)
            }
        }
    }

    fun changeDirectoryFromFm(session: TerminalSessionState, targetDir: String, recordHistory: Boolean = true) {
        if (targetDir == session.currentDir) return
        if (recordHistory) {
            if (fmNavHistory.lastOrNull() != session.currentDir) {
                fmNavHistory.add(session.currentDir)
            }
        }
        session.screenBuilder = AnnotatedString.Builder()
        session.currentDir = targetDir
        sendRawToShell(session, "cd " + quoteShellPath(targetDir))
        sendPwdSync(session)
        refreshFileManager(targetDir, session.isRootShell)
        syncScreenText(session, true)
    }

    fun navigateToParentDirectory(session: TerminalSessionState, recordHistory: Boolean = true) {
        val current = session.currentDir
        if (current == "/") return
        val targetParent = if (current == "/sdcard") {
            "/"
        } else {
            File(current).parentFile?.absolutePath ?: "/"
        }
        changeDirectoryFromFm(session, targetParent, recordHistory)
    }

    fun navigateToHomeDirectory(session: TerminalSessionState) {
        val homeDir = if (session.isRootShell) "/sdcard" else "/storage/emulated/0"
        changeDirectoryFromFm(session, homeDir, recordHistory = true)
    }

    fun createNewTab() {
        if (sessions.size >= MAX_TABS) {
            Toast.makeText(context, "Maximum $MAX_TABS tabs allowed", Toast.LENGTH_SHORT).show()
            return
        }
        val newSession = TerminalSessionState(id = nextTabNumber, title = "Tab $nextTabNumber")
        nextTabNumber++
        sessions.add(newSession)
        activeTabIndex = sessions.lastIndex
        fmNavHistory.clear()
        val autoSu = termPrefs.getBoolean(KEY_AUTO_SU, true)
        startShellSession(newSession, autoSu, true, false)
    }

    fun closeTab(index: Int) {
        if (sessions.size <= 1 || index !in sessions.indices) return
        val removed = sessions.removeAt(index)
        removed.isDisposed = true
        stopShellSession(removed)
        if (activeTabIndex >= sessions.size) {
            activeTabIndex = sessions.lastIndex
        }
        fmNavHistory.clear()
        refreshFileManager(activeSession.currentDir, activeSession.isRootShell)
    }

    fun exportBufferToNextTermDir(session: TerminalSessionState) {
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                exportTextToNextTermDir(
                    prefix = "nextterm",
                    content = session.screenBuilder.toAnnotatedString().text,
                    isRootShell = session.isRootShell
                )
            }
            if (savedPath != null) {
                appendColored(session, "Buffer exported to $savedPath\n", TermGeminiMint, false)
                syncScreenText(session, true)
                Toast.makeText(context, "Saved to $savedPath", Toast.LENGTH_SHORT).show()
                if (fmMode != FM_MODE_CLOSED && activeSession.currentDir == NEXTTERM_DIR) {
                    refreshFileManager(NEXTTERM_DIR, activeSession.isRootShell)
                }
            } else {
                Toast.makeText(context, "Failed to export buffer", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun saveHistoryToNextTermDir(session: TerminalSessionState) {
        if (session.history.isEmpty()) {
            Toast.makeText(context, "Command history is empty", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            val content = session.history.joinToString("\n") + "\n"
            val savedPath = withContext(Dispatchers.IO) {
                exportTextToNextTermDir(
                    prefix = "history",
                    content = content,
                    isRootShell = session.isRootShell
                )
            }
            if (savedPath != null) {
                Toast.makeText(context, "History saved to $savedPath", Toast.LENGTH_SHORT).show()
                if (fmMode != FM_MODE_CLOSED && activeSession.currentDir == NEXTTERM_DIR) {
                    refreshFileManager(NEXTTERM_DIR, activeSession.isRootShell)
                }
            } else {
                Toast.makeText(context, "Failed to save history", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun pasteFromClipboard(session: TerminalSessionState) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        if (!cm.hasPrimaryClip()) return
        val clip = cm.primaryClip ?: return
        if (clip.itemCount > 0) {
            val pasteText = clip.getItemAt(0).coerceToText(context)?.toString() ?: return
            val clean = pasteText.replace("\r\n", "\n").replace("\r", "\n")
            val cur = session.inputField.text
            val start = session.inputField.selection.min.coerceIn(0, cur.length)
            val end = session.inputField.selection.max.coerceIn(0, cur.length)
            val updated = cur.substring(0, start) + clean + cur.substring(end)
            val newCursor = start + clean.length
            session.inputField = TextFieldValue(text = updated, selection = TextRange(newCursor))
        }
    }

    fun insertTextAtCursor(session: TerminalSessionState, snippet: String) {
        val cur = session.inputField.text
        val start = session.inputField.selection.min.coerceIn(0, cur.length)
        val end = session.inputField.selection.max.coerceIn(0, cur.length)
        val prefix = if (start > 0 && cur[start - 1] != ' ') " " else ""
        val inserted = "$prefix$snippet "
        val updated = cur.substring(0, start) + inserted + cur.substring(end)
        val newCursor = start + inserted.length
        session.inputField = TextFieldValue(text = updated, selection = TextRange(newCursor))
        if (fmMode == FM_MODE_FULL) {
            fmMode = FM_MODE_SPLIT
        }
        showTerminalKeyboard()
    }

    fun cycleHistory(session: TerminalSessionState, delta: Int) {
        if (session.history.isEmpty()) return
        if (session.historyIndex < 0) session.historyIndex = session.history.size
        session.historyIndex += delta
        if (session.historyIndex < 0) {
            session.historyIndex = 0
        } else if (session.historyIndex >= session.history.size) {
            session.historyIndex = session.history.size
            session.inputField = TextFieldValue("")
            return
        }
        val cmd = session.history[session.historyIndex]
        session.inputField = TextFieldValue(text = cmd, selection = TextRange(cmd.length))
    }

    fun resolveListingTargetDir(session: TerminalSessionState, args: String): String {
        if (args.isEmpty()) return session.currentDir
        val tokens = args.split("\\s+".toRegex())
        for (i in tokens.indices.reversed()) {
            val t = tokens[i]
            if (!t.startsWith("-")) {
                val f = if (t.startsWith("/")) File(t) else File(session.currentDir, t)
                if (f.isDirectory) return f.absolutePath
                return f.parentFile?.absolutePath ?: session.currentDir
            }
        }
        return session.currentDir
    }

    fun viewTextFileInTerminal(entry: NextTermFmEntry, session: TerminalSessionState) {
        if (entry.isDir) return
        if (fmMode == FM_MODE_FULL) {
            fmMode = FM_MODE_SPLIT
        }
        val displayCmd = "cat ${quoteShellPath(entry.name)}"

        val promptStart = session.screenBuilder.length
        appendPromptHeaderToBuffer(session)
        appendColored(session, "$displayCmd\n", TermTextLight, false)
        val currentFull = session.screenBuilder.toAnnotatedString().text
        val promptAndInput = if (promptStart <= currentFull.length) {
            currentFull.substring(promptStart)
        } else {
            ""
        }

        if (session.history.isEmpty() || displayCmd != session.history.last()) {
            session.history.add(displayCmd)
        }
        session.historyIndex = session.history.size

        session.lastOutputBuffer.setLength(0)
        session.lastOutputBuffer.append(promptAndInput)
        session.captureLastOutput = true
        session.isListingCommand = false

        sendRawToShell(session, "cat ${quoteShellPath(entry.fullPath)}; printf '\\n'")
        sendPwdSync(session)
        syncScreenText(session, true)
        hideKeyboardCompletely()
    }

    fun openTextEditorForEntry(entry: NextTermFmEntry, session: TerminalSessionState) {
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                readTextFileContent(entry.fullPath, session.isRootShell)
            }
            if (content != null) {
                editorRequest = TextEditorRequest(entry = entry, initialContent = content)
            } else {
                Toast.makeText(context, "Unable to read ${entry.name}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun extractZipEntry(entry: NextTermFmEntry, session: TerminalSessionState) {
        scope.launch {
            val destFolder = withContext(Dispatchers.IO) {
                extractZipToFolder(entry, session.currentDir, session.isRootShell)
            }
            if (destFolder != null) {
                Toast.makeText(context, "Extracted to ${File(destFolder).name}", Toast.LENGTH_SHORT).show()
                refreshFileManager(session.currentDir, session.isRootShell)
            } else {
                Toast.makeText(context, "Failed to extract ${entry.name}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun runUniversalApkInstall(session: TerminalSessionState, targetPath: String, displayName: String) {
        if (!session.isRootShell) {
            Toast.makeText(context, "Root access (su) is required for universal APK installer", Toast.LENGTH_SHORT).show()
            return
        }
        if (fmMode == FM_MODE_FULL) {
            fmMode = FM_MODE_SPLIT
        }
        val cmdLine = "apk ${quoteShellPath(displayName)}"
        appendPromptHeaderToBuffer(session)
        appendColored(session, "$cmdLine\n", TermTextLight, false)
        if (session.history.isEmpty() || cmdLine != session.history.last()) {
            session.history.add(cmdLine)
        }
        session.historyIndex = session.history.size
        session.isListingCommand = false
        sendRawToShell(session, "apk ${quoteShellPath(targetPath)}")
        sendPwdSync(session)
        syncScreenText(session, true)
    }

    fun openFileWithSystem(session: TerminalSessionState, file: File) {
        var targetFile = file
        val path = targetFile.absolutePath
        if (path.startsWith("/sdcard/")) {
            targetFile = File("/storage/emulated/0/" + path.removePrefix("/sdcard/"))
        }
        val mime = resolveMimeType(targetFile.name)
        val oldPolicy = StrictMode.getVmPolicy()
        try {
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().build())
            val uri = Uri.fromFile(targetFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            appendColored(session, "Opening ${targetFile.name} ($mime)...\n", TermGeminiMint, false)
        } catch (_: ActivityNotFoundException) {
            try {
                val uri = Uri.fromFile(targetFile)
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "*/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(fallback, "Open ${targetFile.name}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {
                appendColored(session, "No application found to open ${targetFile.name}\n", KaliRootRed, false)
            }
        } catch (e: Exception) {
            appendColored(session, "Failed to open file: ${e.message}\n", KaliRootRed, false)
        } finally {
            StrictMode.setVmPolicy(oldPolicy)
        }
        syncScreenText(session, true)
    }

    fun prepareFlashImage(entry: NextTermFmEntry, partitionType: String, session: TerminalSessionState) {
        if (!session.isRootShell) {
            Toast.makeText(context, "Root access (su) is required to flash images", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            val req = withContext(Dispatchers.IO) {
                resolveFlashImageRequest(entry, partitionType)
            }
            if (req == null) {
                Toast.makeText(context, "Target partition '$partitionType' not found on this device", Toast.LENGTH_LONG).show()
            } else if (req.imageSizeBytes <= 0L) {
                Toast.makeText(context, "Image file is empty or unreadable", Toast.LENGTH_SHORT).show()
            } else if (req.blockSizeBytes > 0L && req.imageSizeBytes > req.blockSizeBytes) {
                Toast.makeText(
                    context,
                    "Image size (${formatBytes(req.imageSizeBytes)}) exceeds partition size (${formatBytes(req.blockSizeBytes)})",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                flashRequest = req
            }
        }
    }

    fun dispatchCommand(session: TerminalSessionState, line: String) {
        if (line.contains('\n')) {
            session.isListingCommand = false
            session.listingFilterMode = LIST_MODE_ALL
            sendRawToShell(session, line)
            sendPwdSync(session)
            return
        }
        val parts = line.split("\\s+".toRegex(), limit = 2)
        val cmd = parts[0].lowercase(Locale.US)
        val args = if (parts.size > 1) parts[1].trim() else ""

        session.isListingCommand = false
        session.listingFilterMode = LIST_MODE_ALL

        when (cmd) {
            "clear", "c" -> {
                session.screenBuilder = AnnotatedString.Builder()
                return
            }
            "paste" -> {
                pasteFromClipboard(session)
                return
            }
            "copy" -> {
                var result = session.lastOutputBuffer.toString()
                if (result.endsWith("\n")) {
                    result = result.dropLast(1)
                }
                if (result.isEmpty()) {
                    appendColored(session, "No previous command output to copy.\n", TermGeminiBlue, false)
                } else {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("nextterm_last_output", result))
                    appendColored(session, "Last command output copied to clipboard.\n", TermGeminiMint, false)
                }
                return
            }
            "copyall" -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("nextterm_screen", session.screenBuilder.toAnnotatedString().text))
                appendColored(session, "Full terminal buffer copied to clipboard.\n", TermGeminiMint, false)
                return
            }
            "export" -> {
                exportBufferToNextTermDir(session)
                return
            }
            "hstr" -> {
                if (session.history.isEmpty()) {
                    appendColored(session, "No command history.\n", TermGeminiBlue, false)
                } else {
                    val filter = args.lowercase(Locale.US)
                    var matched = 0
                    session.history.forEachIndexed { index, item ->
                        if (filter.isEmpty() || item.lowercase(Locale.US).contains(filter)) {
                            appendColored(session, "${index + 1}  $item\n", TermTextLight, false)
                            matched++
                        }
                    }
                    if (matched == 0) {
                        appendColored(session, "No matching history for '$args'.\n", TermGeminiBlue, false)
                    }
                }
                return
            }
            "autosu" -> {
                if (args.equals("off", ignoreCase = true) || args == "0") {
                    termPrefs.edit { putBoolean(KEY_AUTO_SU, false) }
                    appendColored(session, "Auto-su disabled.\n", TermGeminiBlue, false)
                } else {
                    termPrefs.edit { putBoolean(KEY_AUTO_SU, true) }
                    appendColored(session, "Auto-su enabled.\n", TermGeminiMint, false)
                    if (!session.isRootShell) {
                        startShellSession(session, true, false, false)
                    }
                }
                return
            }
            "su" -> {
                if (args.isEmpty()) {
                    if (session.isRootShell) {
                        appendColored(session, "Already in a root session.\n", TermGeminiMint, false)
                    } else {
                        appendColored(session, "Requesting superuser (su) access on $deviceCodename...\n", KaliRootRed, true)
                        startShellSession(session, true, false, false)
                    }
                    return
                }
            }
            "exit", "q" -> {
                if (session.isRootShell) {
                    appendColored(session, "Exiting root session to standard shell...\n", TermGeminiBlue, false)
                    startShellSession(session, false, false, false)
                } else if (sessions.size > 1) {
                    closeTab(activeTabIndex)
                } else if (onBack != null) {
                    onBack()
                } else {
                    activity?.finish()
                }
                return
            }
            "dir" -> {
                if (args.equals("off", ignoreCase = true) || args.equals("close", ignoreCase = true) || args == "0") {
                    fmMode = FM_MODE_CLOSED
                    fmNavHistory.clear()
                    appendColored(session, "File manager closed.\n", TermGeminiBlue, false)
                    return
                }
                if (args.isNotEmpty()) {
                    val cleanArg = stripOuterQuotes(args)
                    val target = if (cleanArg.startsWith("/")) File(cleanArg) else File(session.currentDir, cleanArg)
                    if (target.isDirectory) {
                        session.currentDir = target.absolutePath
                        sendRawToShell(session, "cd " + quoteShellPath(session.currentDir))
                        sendPwdSync(session)
                    }
                }
                fmMode = FM_MODE_SPLIT
                hideKeyboardCompletely()
                refreshFileManager(session.currentDir, session.isRootShell)
                return
            }
            "cd" -> {
                val targetDir = when {
                    args.isEmpty() || args == "~" -> if (session.isRootShell) "/sdcard" else "/storage/emulated/0"
                    args.startsWith("~/") -> (if (session.isRootShell) "/sdcard" else "/storage/emulated/0") + args.substring(1)
                    args == ".." && session.currentDir == "/sdcard" -> "/"
                    else -> {
                        sendRawToShell(session, line)
                        sendPwdSync(session)
                        return
                    }
                }
                val fallbackDir = context.filesDir.absolutePath
                sendRawToShell(session, "cd " + quoteShellPath(targetDir) + " 2>/dev/null || cd " + quoteShellPath(fallbackDir))
                sendPwdSync(session)
                return
            }
            "ld" -> {
                session.isListingCommand = true
                session.listingFilterMode = LIST_MODE_DIRS_ONLY
                session.listingBaseDir = resolveListingTargetDir(session, args)
                val lsCmd = if (args.isEmpty()) "command ls -1p" else "command ls -1p $args"
                sendRawToShell(session, lsCmd)
                sendPwdSync(session)
                return
            }
            "lf" -> {
                session.isListingCommand = true
                session.listingFilterMode = LIST_MODE_FILES_ONLY
                session.listingBaseDir = resolveListingTargetDir(session, args)
                val lsCmd = if (args.isEmpty()) "command ls -1p" else "command ls -1p $args"
                sendRawToShell(session, lsCmd)
                sendPwdSync(session)
                return
            }
            "ls", "ll", "la" -> {
                session.isListingCommand = true
                session.listingFilterMode = LIST_MODE_ALL
                session.listingBaseDir = resolveListingTargetDir(session, args)
                sendRawToShell(session, line)
                sendPwdSync(session)
                return
            }
        }

        val cleanTargetName = stripOuterQuotes(line)
        val localTarget = File(session.currentDir, cleanTargetName)
        if (localTarget.exists()) {
            if (localTarget.isDirectory) {
                sendRawToShell(session, "cd " + quoteShellPath(cleanTargetName))
                sendPwdSync(session)
                return
            } else if (localTarget.isFile) {
                openFileWithSystem(session, localTarget)
                return
            }
        }

        sendRawToShell(session, line)
        sendPwdSync(session)
    }

    fun submitCurrentLine(session: TerminalSessionState) {
        val raw = session.inputField.text
        session.inputField = TextFieldValue("")

        val promptStart = session.screenBuilder.length
        appendPromptHeaderToBuffer(session)
        appendColored(session, "$raw\n", TermTextLight, false)
        val currentFull = session.screenBuilder.toAnnotatedString().text
        val promptAndInput = if (promptStart <= currentFull.length) {
            currentFull.substring(promptStart)
        } else {
            ""
        }

        val trimmed = raw.trim()
        if (trimmed.isNotEmpty()) {
            if (session.history.isEmpty() || trimmed != session.history.last()) {
                session.history.add(trimmed)
            }
            session.historyIndex = session.history.size

            if (trimmed.equals("copy", ignoreCase = true)) {
                session.captureLastOutput = false
            } else {
                session.lastOutputBuffer.setLength(0)
                session.lastOutputBuffer.append(promptAndInput)
                session.captureLastOutput = true
            }

            dispatchCommand(session, trimmed)
        } else {
            session.captureLastOutput = false
            sendPwdSync(session)
        }

        syncScreenText(session, true)
    }

    fun executeFmEntry(session: TerminalSessionState, entry: NextTermFmEntry) {
        if (entry.isDir) return
        if (fmMode == FM_MODE_FULL) {
            fmMode = FM_MODE_SPLIT
        }
        val displayCmd = if (entry.name.contains(" ")) "./\"${entry.name}\"" else "./${entry.name}"

        val promptStart = session.screenBuilder.length
        appendPromptHeaderToBuffer(session)
        appendColored(session, "$displayCmd\n", TermTextLight, false)
        val currentFull = session.screenBuilder.toAnnotatedString().text
        val promptAndInput = if (promptStart <= currentFull.length) {
            currentFull.substring(promptStart)
        } else {
            ""
        }

        if (session.history.isEmpty() || displayCmd != session.history.last()) {
            session.history.add(displayCmd)
        }
        session.historyIndex = session.history.size

        session.lastOutputBuffer.setLength(0)
        session.lastOutputBuffer.append(promptAndInput)
        session.captureLastOutput = true
        session.isListingCommand = false

        val quotedName = quoteShellPath(entry.name)
        if (entry.name.lowercase(Locale.US).endsWith(".sh") && !File(entry.fullPath).canExecute()) {
            sendRawToShell(session, "chmod +x $quotedName 2>/dev/null; if [ -x $quotedName ]; then ./$quotedName; else sh $quotedName; fi")
        } else {
            sendRawToShell(session, "chmod +x $quotedName 2>/dev/null; ./$quotedName")
        }
        sendPwdSync(session)
        syncScreenText(session, true)
        hideKeyboardCompletely()
    }

    // System Back handling while File Manager is open
    BackHandler(enabled = fmMode != FM_MODE_CLOSED) {
        hideKeyboardCompletely()
        when {
            fmNavHistory.isNotEmpty() -> {
                val previousDir = fmNavHistory.removeAt(fmNavHistory.lastIndex)
                changeDirectoryFromFm(activeSession, previousDir, recordHistory = false)
            }
            activeSession.currentDir != "/" -> {
                navigateToParentDirectory(activeSession, recordHistory = false)
            }
        }
    }

    NextBackgroundBox { bgConfig ->
        val miniAudioBgColor = if (bgConfig.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgConfig.surfaceOpacity.coerceIn(0.45f, 0.92f))
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
        val expandedAudioBgColor = if (visualConfig.hasCustomBg) {
            TermFmPaneBg.copy(alpha = (visualConfig.surfaceOpacity * 0.55f).coerceIn(0.25f, 0.85f))
        } else {
            TermFmPaneBg
        }
        val menuContainerColor = if (visualConfig.hasCustomBg) {
            TermMenuBg.copy(alpha = visualConfig.surfaceOpacity.coerceIn(0.65f, 0.96f))
        } else {
            TermMenuBg
        }

        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "N-Term",
                    onBack = onBack,
                    actions = {
                        if (sessions.size < MAX_TABS) {
                            IconButton(
                                onClick = { createNewTab() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New Tab",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (fmMode == FM_MODE_SPLIT) {
                            IconButton(
                                onClick = {
                                    hideKeyboardCompletely()
                                    isVerticalSplit = !isVerticalSplit
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVerticalSplit) Icons.Filled.ViewColumn else Icons.Filled.Splitscreen,
                                    contentDescription = "Toggle Split Orientation",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // File Manager Mode Switch:
                        // - Tap: Toggle Split (Split <-> Closed / Full -> Split)
                        // - Long Tap: Toggle Single Fullscreen (FM Full <-> Term Only)
                        val haptics = LocalHapticFeedback.current
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        fmMode = if (fmMode == FM_MODE_SPLIT) {
                                            FM_MODE_CLOSED
                                        } else {
                                            FM_MODE_SPLIT
                                        }
                                        if (fmMode != FM_MODE_CLOSED) {
                                            hideKeyboardCompletely()
                                            refreshFileManager(activeSession.currentDir, activeSession.isRootShell)
                                        } else {
                                            fmNavHistory.clear()
                                        }
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        fmMode = if (fmMode == FM_MODE_FULL) {
                                            FM_MODE_CLOSED
                                        } else {
                                            FM_MODE_FULL
                                        }
                                        if (fmMode != FM_MODE_CLOSED) {
                                            hideKeyboardCompletely()
                                            refreshFileManager(activeSession.currentDir, activeSession.isRootShell)
                                        } else {
                                            fmNavHistory.clear()
                                        }
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = if (fmMode != FM_MODE_CLOSED) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                                contentDescription = "File Manager Mode (Tap: Split, Long Tap: Single FM/Term)",
                                tint = when (fmMode) {
                                    FM_MODE_SPLIT -> TermDirBlue
                                    FM_MODE_FULL -> TermGeminiMint
                                    else -> LocalContentColor.current
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Toggle Root / Standard User & Jump to Home
                        IconButton(
                            onClick = {
                                if (activeSession.isRootShell) {
                                    appendColored(activeSession, "Exiting root session to standard shell...\n", TermGeminiBlue, false)
                                    startShellSession(activeSession, false, false, true)
                                } else {
                                    appendColored(activeSession, "Requesting superuser (su) access on $deviceCodename...\n", KaliRootRed, true)
                                    startShellSession(activeSession, true, false, true)
                                }
                                syncScreenText(activeSession, true)
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Toggle Root",
                                tint = if (activeSession.isRootShell) KaliRootRed else KaliUserGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = 6.dp,
                        bottom = resolvedBottomPadding + 6.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Multi-Session Tabs Row + Mini Media Control
                if (sessions.size > 1 || mediaController.isVisible) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (sessions.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                sessions.forEachIndexed { index, session ->
                                    val selected = index == activeTabIndex
                                    val tabBorder = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        effectiveMenuBorder
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        border = tabBorder,
                                        color = if (selected) {
                                            if (bgConfig.hasCustomBg) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = bgConfig.surfaceOpacity.coerceIn(0.45f, 0.92f))
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                        } else {
                                            if (bgConfig.hasCustomBg) {
                                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = (bgConfig.surfaceOpacity * 0.65f).coerceIn(0.25f, 0.85f))
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            }
                                        },
                                        contentColor = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            ThreTextPrimary
                                        },
                                        modifier = Modifier.clickable {
                                            activeTabIndex = index
                                            fmNavHistory.clear()
                                            if (fmMode != FM_MODE_CLOSED) {
                                                refreshFileManager(session.currentDir, session.isRootShell)
                                            }
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(
                                                start = 12.dp,
                                                end = 6.dp,
                                                top = 5.dp,
                                                bottom = 5.dp
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (session.isRootShell) KaliRootRed else KaliUserGreen)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            IconButton(
                                                onClick = { closeTab(index) },
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Close Tab",
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        if (mediaController.isVisible) {
                            if (sessions.size > 1) {
                                Spacer(Modifier.width(8.dp))
                            }
                            NextTabMiniMediaControl(
                                controller = mediaController,
                                isExpanded = isMediaExpanded,
                                onToggleExpand = { isMediaExpanded = !isMediaExpanded },
                                onStop = {
                                    mediaController.stopAndClose()
                                    isMediaExpanded = true
                                },
                                border = effectiveMenuBorder,
                                containerColor = miniAudioBgColor,
                                accentMagenta = TermMediaMagenta,
                                accentMint = TermGeminiMint,
                                accentRed = KaliRootRed
                            )
                        }
                    }
                }

                // Terminal Card Composable (Transparent / Semi-Transparent when custom background active)
                val terminalCard: @Composable (Modifier) -> Unit = { paneModifier ->
                    val terminalPaneBg = if (visualConfig.hasCustomBg) {
                        TermBgDark.copy(alpha = (visualConfig.surfaceOpacity * 0.40f).coerceIn(0.10f, 0.72f))
                    } else {
                        TermBgDark
                    }

                    NextCard(
                        modifier = paneModifier,
                        border = cardBorder
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(terminalPaneBg)
                        ) {
                            CompositionLocalProvider(LocalBringIntoViewSpec provides NoOpBringIntoViewSpec) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            showTerminalKeyboard()
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(state = terminalScrollState)
                                            .padding(10.dp)
                                    ) {
                                        if (activeSession.screenAnnotated.isNotEmpty()) {
                                            val baseBuffer = remember(activeSession.screenAnnotated) {
                                                if (activeSession.screenAnnotated.endsWith("\n")) {
                                                    activeSession.screenAnnotated.subSequence(
                                                        0,
                                                        activeSession.screenAnnotated.length - 1
                                                    )
                                                } else {
                                                    activeSession.screenAnnotated
                                                }
                                            }

                                            SelectionContainer {
                                                Text(
                                                    text = baseBuffer,
                                                    style = TerminalMonoMetricsStyle,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }

                                        // Active Kali Prompt + Input Field
                                        val accentColor = if (activeSession.isRootShell) KaliRootRed else KaliUserGreen
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = KaliLineBlue)) { append("┌──(") }
                                                withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                                                    append(deviceCodename)
                                                }
                                                withStyle(SpanStyle(color = KaliLineBlue)) { append(")—[") }
                                                withStyle(SpanStyle(color = KaliPathGray)) { append(activeSession.currentDir) }
                                                withStyle(SpanStyle(color = KaliLineBlue)) { append("]") }
                                            },
                                            style = TerminalMonoMetricsStyle
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = buildAnnotatedString {
                                                    withStyle(SpanStyle(color = KaliLineBlue)) { append("└─") }
                                                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                                                        append(if (activeSession.isRootShell) "# " else "$ ")
                                                    }
                                                },
                                                style = TerminalMonoMetricsStyle,
                                                modifier = Modifier.alignByBaseline()
                                            )

                                            BasicTextField(
                                                value = activeSession.inputField,
                                                onValueChange = { newValue ->
                                                    val normalized = newValue.text.replace("\r\n", "\n").replace("\r", "\n")
                                                    activeSession.inputField = if (normalized == newValue.text) {
                                                        newValue
                                                    } else {
                                                        newValue.copy(text = normalized)
                                                    }
                                                },
                                                singleLine = false,
                                                maxLines = 1,
                                                visualTransformation = VisualTransformation { text ->
                                                    TransformedText(
                                                        AnnotatedString(text.text.replace('\n', '↵')),
                                                        OffsetMapping.Identity
                                                    )
                                                },
                                                textStyle = TerminalMonoMetricsStyle,
                                                cursorBrush = SolidColor(accentColor),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Ascii,
                                                    autoCorrectEnabled = false,
                                                    imeAction = ImeAction.Send
                                                ),
                                                keyboardActions = KeyboardActions(
                                                    onSend = { submitCurrentLine(activeSession) },
                                                    onDone = { submitCurrentLine(activeSession) },
                                                    onGo = { submitCurrentLine(activeSession) }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .alignByBaseline()
                                                    .defaultMinSize(minWidth = 1.dp, minHeight = 0.dp)
                                                    .focusRequester(inputFocusRequester)
                                                    .onPreviewKeyEvent { keyEvent ->
                                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                                            when {
                                                                keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter -> {
                                                                    submitCurrentLine(activeSession)
                                                                    true
                                                                }
                                                                keyEvent.key == Key.DirectionUp -> {
                                                                    cycleHistory(activeSession, -1)
                                                                    true
                                                                }
                                                                keyEvent.key == Key.DirectionDown -> {
                                                                    cycleHistory(activeSession, 1)
                                                                    true
                                                                }
                                                                keyEvent.key == Key.PageUp -> {
                                                                    scope.launch {
                                                                        val step = terminalScrollState.viewportSize.coerceAtLeast(120)
                                                                        terminalScrollState.scrollTo(
                                                                            (terminalScrollState.value - step).coerceAtLeast(0)
                                                                        )
                                                                    }
                                                                    true
                                                                }
                                                                keyEvent.key == Key.PageDown -> {
                                                                    scope.launch {
                                                                        val step = terminalScrollState.viewportSize.coerceAtLeast(120)
                                                                        terminalScrollState.scrollTo(
                                                                            (terminalScrollState.value + step).coerceAtMost(terminalScrollState.maxValue)
                                                                        )
                                                                    }
                                                                    true
                                                                }
                                                                keyEvent.key == Key.MoveHome -> {
                                                                    scope.launch {
                                                                        terminalScrollState.scrollTo(0)
                                                                    }
                                                                    true
                                                                }
                                                                keyEvent.key == Key.MoveEnd -> {
                                                                    scope.launch {
                                                                        terminalScrollState.scrollTo(terminalScrollState.maxValue)
                                                                    }
                                                                    true
                                                                }
                                                                keyEvent.key == Key.V && keyEvent.isCtrlPressed -> {
                                                                    pasteFromClipboard(activeSession)
                                                                    true
                                                                }
                                                                else -> false
                                                            }
                                                        } else {
                                                            false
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

                // File Manager Card Composable
                val fileManagerCard: @Composable (Modifier) -> Unit = { paneModifier ->
                    NFileManagerCard(
                        activeSession = activeSession,
                        fmEntries = fmEntries,
                        cardBorder = cardBorder,
                        modifier = paneModifier,
                        onHideKeyboard = { hideKeyboardCompletely() },
                        onNavigateParent = { navigateToParentDirectory(activeSession) },
                        onNavigateHome = { navigateToHomeDirectory(activeSession) },
                        onNavigateDir = { dirPath -> changeDirectoryFromFm(activeSession, dirPath) },
                        onOpenCreateDialog = { showCreateDialog = true },
                        onCloseFm = {
                            fmMode = FM_MODE_CLOSED
                            fmNavHistory.clear()
                        },
                        onRefreshFm = { dir, root -> refreshFileManager(dir, root) },
                        onPrepareFlashImage = { entry, partType -> prepareFlashImage(entry, partType, activeSession) },
                        onRunUniversalApkInstall = { path, name -> runUniversalApkInstall(activeSession, path, name) },
                        onExtractZipEntry = { entry -> extractZipEntry(entry, activeSession) },
                        onViewTextFile = { entry -> viewTextFileInTerminal(entry, activeSession) },
                        onEditTextFile = { entry -> editingEntry = entry },
                        onExecuteEntry = { entry -> executeFmEntry(activeSession, entry) },
                        onOpenWithSystem = { file -> openFileWithSystem(activeSession, file) },
                        onPlayMedia = { entry ->
                            isMediaExpanded = true
                            mediaController.playFromTarget(entry.fullPath)
                        },
                        onRequestRename = { entry -> renameTarget = entry },
                        onRequestDelete = { entry -> deleteTarget = entry },
                        onInsertPath = { fullPath -> insertTextAtCursor(activeSession, quoteShellPath(fullPath)) }
                    )
                }

                // 3-Mode Layout Container: Closed (Term Only), Split (Row/Column), or FM Fullscreen
                when (fmMode) {
                    FM_MODE_CLOSED -> {
                        terminalCard(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    FM_MODE_FULL -> {
                        fileManagerCard(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    else -> {
                        if (isVerticalSplit) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                terminalCard(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                                fileManagerCard(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                terminalCard(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                AnimatedVisibility(
                                    visible = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    fileManagerCard(Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }

                // Expanded Media Player Panel above Bottom Action Bar
                NextExpandedMediaPlayer(
                    controller = mediaController,
                    isExpanded = isMediaExpanded,
                    cardBorder = cardBorder,
                    menuBorder = effectiveMenuBorder,
                    containerColor = expandedAudioBgColor,
                    menuBgColor = menuContainerColor,
                    accentMagenta = TermMediaMagenta,
                    accentMint = TermGeminiMint,
                    accentBlue = TermGeminiBlue,
                    accentRed = KaliRootRed,
                    textLight = TermTextLight,
                    textMuted = KaliPathGray
                )

                // Bottom Action Bar: Paste | Copy | History | Clear | Send
                if (fmMode != FM_MODE_FULL) {
                Surface(
                    shape = CircleShape,
                    border = effectiveMenuBorder,
                    color = if (bgConfig.hasCustomBg) {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgConfig.surfaceOpacity)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = ThreTextPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = { pasteFromClipboard(activeSession) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Paste",
                                tint = ThreTextPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                var result = activeSession.lastOutputBuffer.toString()
                                if (result.endsWith("\n")) result = result.dropLast(1)
                                val toCopy = result.ifEmpty { activeSession.screenBuilder.toAnnotatedString().text }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("nextterm_copy", toCopy))
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Output",
                                tint = ThreTextPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = {
                                    isHistoryLoadMode = false
                                    showHistoryMenu = true
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Command History",
                                    tint = ThreTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showHistoryMenu,
                                onDismissRequest = {
                                    showHistoryMenu = false
                                    isHistoryLoadMode = false
                                    hideKeyboardCompletely()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = effectiveMenuBorder,
                                containerColor = menuContainerColor,
                                modifier = Modifier.widthIn(min = 240.dp, max = 310.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF181C24))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    if (isHistoryLoadMode) {
                                        IconButton(
                                            onClick = { isHistoryLoadMode = false },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back to History",
                                                tint = TermGeminiBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (isHistoryLoadMode) {
                                            "Load History"
                                        } else {
                                            "History (${activeSession.history.size})"
                                        },
                                        color = KaliPathGray,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp)
                                    )

                                    if (!isHistoryLoadMode) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    val entries = withContext(Dispatchers.IO) {
                                                        loadDirectoryEntries(NEXTTERM_DIR, activeSession.isRootShell)
                                                    }
                                                    val files = entries.filter {
                                                        !it.isDir && !it.isParentNav &&
                                                            it.name.startsWith("history_") &&
                                                            it.name.endsWith(".txt")
                                                    }.sortedByDescending { it.name }
                                                    savedHistoryFiles.clear()
                                                    savedHistoryFiles.addAll(files)
                                                    isHistoryLoadMode = true
                                                }
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FolderOpen,
                                                contentDescription = "Load History",
                                                tint = TermGeminiBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                showHistoryMenu = false
                                                saveHistoryToNextTermDir(activeSession)
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Save,
                                                contentDescription = "Save History",
                                                tint = TermGeminiMint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                activeSession.history.clear()
                                                activeSession.historyIndex = -1
                                                Toast.makeText(context, "Command history cleared", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteSweep,
                                                contentDescription = "Clear History",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            showHistoryMenu = false
                                            isHistoryLoadMode = false
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close History",
                                            tint = KaliRootRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color(0xFF2A303C), thickness = 1.dp)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    if (isHistoryLoadMode) {
                                        if (savedHistoryFiles.isEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "No saved history in $NEXTTERM_DIR",
                                                        color = KaliPathGray,
                                                        fontSize = 12.sp
                                                    )
                                                },
                                                onClick = { isHistoryLoadMode = false }
                                            )
                                        } else {
                                            savedHistoryFiles.forEach { fileEntry ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = fileEntry.name,
                                                            color = TermTextLight,
                                                            fontSize = 12.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    onClick = {
                                                        scope.launch {
                                                            val rawText = withContext(Dispatchers.IO) {
                                                                readTextFileContent(
                                                                    fileEntry.fullPath,
                                                                    activeSession.isRootShell
                                                                )
                                                            }
                                                            if (rawText != null) {
                                                                val lines = rawText.lines()
                                                                    .map { it.trim() }
                                                                    .filter { it.isNotEmpty() }
                                                                var loadedCount = 0
                                                                lines.forEach { cmdLine ->
                                                                    if (activeSession.history.isEmpty() ||
                                                                        activeSession.history.last() != cmdLine
                                                                    ) {
                                                                        activeSession.history.add(cmdLine)
                                                                        loadedCount++
                                                                    }
                                                                }
                                                                activeSession.historyIndex = activeSession.history.size
                                                                isHistoryLoadMode = false
                                                                Toast.makeText(
                                                                    context,
                                                                    "Loaded $loadedCount commands",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            } else {
                                                                Toast.makeText(
                                                                    context,
                                                                    "Failed to read ${fileEntry.name}",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        if (activeSession.history.isEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "No command history",
                                                        color = KaliPathGray,
                                                        fontSize = 12.5.sp
                                                    )
                                                },
                                                onClick = { showHistoryMenu = false }
                                            )
                                        } else {
                                            val reversedHistory = activeSession.history.asReversed()
                                            reversedHistory.forEach { cmdItem ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = cmdItem.replace("\n", " ↵ "),
                                                            color = TermTextLight,
                                                            fontSize = 12.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    onClick = {
                                                        showHistoryMenu = false
                                                        activeSession.inputField = TextFieldValue(
                                                            text = cmdItem,
                                                            selection = TextRange(cmdItem.length)
                                                        )
                                                        showTerminalKeyboard()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                activeSession.screenBuilder = AnnotatedString.Builder()
                                syncScreenText(activeSession, true)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CleaningServices,
                                contentDescription = "Clear",
                                tint = ThreTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { submitCurrentLine(activeSession) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Run Command",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }}
            }
        }
    }

    NDialogs(
        activeSession = activeSession,
        fmMode = fmMode,
        showCreateDialog = showCreateDialog,
        onDismissCreateDialog = { showCreateDialog = false },
        renameTarget = renameTarget,
        onDismissRenameTarget = { renameTarget = null },
        deleteTarget = deleteTarget,
        onDismissDeleteTarget = { deleteTarget = null },
        flashRequest = flashRequest,
        onDismissFlashRequest = { flashRequest = null },
        editorRequest = editorRequest,
        onDismissEditorRequest = { editorRequest = null },
        onHideKeyboard = { hideKeyboardCompletely() },
        onRefreshFm = { dir, root -> refreshFileManager(dir, root) },
        onAppendFlashResult = { log, isSuccess ->
            appendColored(activeSession, log + "\n", if (isSuccess) TermGeminiMint else KaliRootRed, true)
            syncScreenText(activeSession, true)
        }
    )

    editingEntry?.let { entry ->
        EditTextScreen(
            filePath = entry.fullPath,
            isRoot = activeSession.isRootShell,
            onBack = { editingEntry = null },
            onSaved = {
                refreshFileManager(activeSession.currentDir, activeSession.isRootShell)
            }
        )
    }
}
