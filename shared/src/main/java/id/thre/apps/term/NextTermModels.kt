/*
 * NextTerm - Integrated Root Terminal & Split File Manager
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps.term

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.OutputStreamWriter

internal val TermBgDark = Color(0xFF14171C)
internal val TermFmPaneBg = Color(0xFF101318)
internal val TermMenuBg = Color(0xFF161B22)
internal val KaliLineBlue = Color(0xFF3B82F6)
internal val KaliRootRed = Color(0xFFF01E1E)
internal val KaliUserGreen = Color(0xFF2EC27E)
internal val KaliPathGray = Color(0xFFC8CDD5)

internal val TermGeminiBlue = Color(0xFF6EA8FF)
internal val TermGeminiMint = Color(0xFF4CE0B3)
internal val TermTextLight = Color(0xFFE6EDF7)

internal val TermDirBlue = Color(0xFF3B82F6)
internal val TermArchiveRed = Color(0xFFEF4444)
internal val TermExecGreen = Color(0xFF22C55E)
internal val TermLinkCyan = Color(0xFF06B6D4)
internal val TermMediaMagenta = Color(0xFFD946EF)
internal val TermCodeYellow = Color(0xFFFACC15)
internal val TermConfigOrange = Color(0xFFFB923C)

internal const val LIST_MODE_ALL = 0
internal const val LIST_MODE_DIRS_ONLY = 1
internal const val LIST_MODE_FILES_ONLY = 2

internal const val FM_MODE_CLOSED = 0
internal const val FM_MODE_SPLIT = 1
internal const val FM_MODE_FULL = 2

internal const val MAX_BUFFER_CHARS = 32000
internal const val TRIM_BUFFER_CHARS = 8000
internal const val MAX_TABS = 3
internal const val NEXTTERM_DIR = "/sdcard/NextTerm"
internal const val NEXTTERM_PREFS_NAME = "nextterm_prefs"
internal const val KEY_AUTO_SU = "auto_su"
internal const val PWD_MARKER = "__NEXTTERM_PWD__:"

internal val TerminalMonoMetricsStyle = TextStyle(
    color = TermTextLight,
    fontSize = 13.5.sp,
    fontFamily = FontFamily.Default,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

internal val UNIVERSAL_APK_SCRIPT = """
TARGET="$1"
if [ -z "${'$'}TARGET" ] || [ "${'$'}TARGET" = "-h" ] || [ "${'$'}TARGET" = "--help" ]; then
    echo "Universal APK / Split / OBB Installer (NextTerm)"
    echo "Usage:"
    echo "  apk <file.apk>              Install single APK"
    echo "  apk <bundle.apks|xapk|apkm> Extract & install split APKs + OBB"
    echo "  apk <folder>                Batch install all APKs & OBBs in folder"
    echo "  apk .                       Batch install APKs & OBBs in current directory"
    exit 0
fi

if [ "${'$'}(id -u)" != "0" ]; then
    echo "[ERROR] Root access (su) is required for universal APK/Split/OBB installation."
    exit 1
fi

TMP_DIR="/data/local/tmp/nextterm_apk_${'$'}$"
rm -rf "${'$'}TMP_DIR"
mkdir -p "${'$'}TMP_DIR"

PREV_ENFORCE="${'$'}(getenforce 2>/dev/null)"
if [ "${'$'}PREV_ENFORCE" = "Enforcing" ]; then
    setenforce 0 2>/dev/null
fi

cleanup() {
    rm -rf "${'$'}TMP_DIR"
    if [ "${'$'}PREV_ENFORCE" = "Enforcing" ]; then
        setenforce 1 2>/dev/null
    fi
}
trap cleanup EXIT

install_apk_set() {
    SEARCH_DIR="$1"
    TOTAL_SIZE=0
    COUNT=0
    for f in "${'$'}SEARCH_DIR"/*.apk; do
        [ -f "${'$'}f" ] || continue
        SZ=${'$'}(stat -c %s "${'$'}f" 2>/dev/null || wc -c < "${'$'}f")
        TOTAL_SIZE=${'$'}((TOTAL_SIZE + SZ))
        COUNT=${'$'}((COUNT + 1))
    done

    if [ "${'$'}COUNT" -eq 0 ]; then
        echo "[ERROR] No .apk files found in ${'$'}SEARCH_DIR"
        return 1
    fi

    echo "[INFO] Found ${'$'}COUNT APK(s), total size: ${'$'}TOTAL_SIZE bytes"
    SID_OUT=${'$'}(pm install-create -r -d -g -S "${'$'}TOTAL_SIZE" 2>&1)
    SID=${'$'}(echo "${'$'}SID_OUT" | grep -oE '[0-9]+' | head -n 1)
    if [ -z "${'$'}SID" ]; then
        echo "[ERROR] Failed to create install session: ${'$'}SID_OUT"
        return 1
    fi

    IDX=0
    for f in "${'$'}SEARCH_DIR"/*.apk; do
        [ -f "${'$'}f" ] || continue
        SZ=${'$'}(stat -c %s "${'$'}f" 2>/dev/null || wc -c < "${'$'}f")
        BNAME=${'$'}(basename "${'$'}f")
        echo "[WRITE] (${'$'}((IDX + 1))/${'$'}COUNT) ${'$'}BNAME"
        pm install-write -S "${'$'}SZ" "${'$'}SID" "split_${'$'}IDX.apk" "${'$'}f" >/dev/null || {
            pm install-abandon "${'$'}SID" >/dev/null 2>&1
            echo "[ERROR] Failed writing ${'$'}BNAME"
            return 1
        }
        IDX=${'$'}((IDX + 1))
    done

    echo "[COMMIT] Finalizing installation..."
    COMMIT_OUT=${'$'}(pm install-commit "${'$'}SID" 2>&1)
    echo "${'$'}COMMIT_OUT"
    echo "${'$'}COMMIT_OUT" | grep -qi "Success"
}

copy_obb_if_present() {
    ROOT_SEARCH="$1"
    OBB_FOUND=0
    for obb in "${'$'}ROOT_SEARCH"/*.obb "${'$'}ROOT_SEARCH"/Android/obb/*/*.obb "${'$'}ROOT_SEARCH"/obb/*/*.obb; do
        [ -f "${'$'}obb" ] || continue
        OBB_FOUND=1
        OBB_NAME=${'$'}(basename "${'$'}obb")
        PKG_DIR=${'$'}(echo "${'$'}OBB_NAME" | sed -E 's/^(main|patch)\.[0-9]+\.(.+)\.obb$/\2/')
        if [ -n "${'$'}PKG_DIR" ] && [ "${'$'}PKG_DIR" != "${'$'}OBB_NAME" ]; then
            DEST_OBB="/sdcard/Android/obb/${'$'}PKG_DIR"
            mkdir -p "${'$'}DEST_OBB"
            cp -f "${'$'}obb" "${'$'}DEST_OBB/${'$'}OBB_NAME"
            echo "[OBB] Copied ${'$'}OBB_NAME -> ${'$'}DEST_OBB/"
        fi
    done
    [ "${'$'}OBB_FOUND" -eq 1 ] && echo "[OBB] OBB assets processed."
}

if [ -d "${'$'}TARGET" ]; then
    echo "[MODE] Installing split/bundle directory: ${'$'}TARGET"
    copy_obb_if_present "${'$'}TARGET"
    install_apk_set "${'$'}TARGET"
elif [ -f "${'$'}TARGET" ]; then
    LOWER=${'$'}(echo "${'$'}TARGET" | tr 'A-Z' 'a-z')
    case "${'$'}LOWER" in
        *.apk)
            echo "[MODE] Installing single APK: ${'$'}(basename "${'$'}TARGET")"
            OUT=${'$'}(pm install -r -d -g "${'$'}TARGET" 2>&1)
            echo "${'$'}OUT"
            ;;
        *.apks|*.xapk|*.apkm|*.zip)
            echo "[MODE] Extracting archive bundle: ${'$'}TARGET"
            unzip -oq "${'$'}TARGET" -d "${'$'}TMP_DIR" || {
                echo "[ERROR] Failed to extract ${'$'}TARGET"
                exit 1
            }
            copy_obb_if_present "${'$'}TMP_DIR"
            install_apk_set "${'$'}TMP_DIR"
            ;;
        *)
            echo "[ERROR] Unsupported file format: ${'$'}TARGET"
            exit 1
            ;;
    esac
else
    echo "[ERROR] Target not found: ${'$'}TARGET"
    exit 1
fi
""".trimIndent()

internal data class NextTermFmEntry(
    val name: String,
    val fullPath: String,
    val isDir: Boolean,
    val isExec: Boolean,
    val isParentNav: Boolean
)

internal data class FlashImageRequest(
    val entry: NextTermFmEntry,
    val partitionType: String,
    val targetBlockPath: String,
    val slotSuffix: String,
    val imageSizeBytes: Long,
    val blockSizeBytes: Long
)

internal data class TextEditorRequest(
    val entry: NextTermFmEntry,
    val initialContent: String
)

internal class TerminalSessionState(
    val id: Int,
    val title: String
) {
    var isRootShell by mutableStateOf(false)
    var currentDir by mutableStateOf("/storage/emulated/0")
    var inputField by mutableStateOf(TextFieldValue(""))
    var screenAnnotated by mutableStateOf(AnnotatedString(""))
    var screenBuilder: AnnotatedString.Builder = AnnotatedString.Builder()
    val lastOutputBuffer = StringBuilder()
    val history = mutableStateListOf<String>()
    var historyIndex by mutableIntStateOf(-1)

    var captureLastOutput by mutableStateOf(false)
    var isListingCommand by mutableStateOf(false)
    var listingFilterMode by mutableIntStateOf(LIST_MODE_ALL)
    var listingBaseDir by mutableStateOf("/storage/emulated/0")
    var isInitialRootAttempt by mutableStateOf(false)
    var jumpHomeOnRootConfirm by mutableStateOf(false)
    var scrollTrigger by mutableIntStateOf(0)

    var shellProcess: Process? = null
    var shellWriter: OutputStreamWriter? = null
    var sessionGeneration: Int = 0
    var isDisposed: Boolean = false
}

// --- Standalone Theme & UI Helpers for id.thre.apps ---

@Composable
internal fun rememberNextBorder(): BorderStroke {
    val primaryColor = MaterialTheme.colorScheme.primary
    val brush = remember(primaryColor) {
        Brush.linearGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.75f),
                Color(0xFF9B72CB).copy(alpha = 0.75f),
                Color(0xFFD96570).copy(alpha = 0.65f)
            )
        )
    }
    return remember(brush) { BorderStroke(1.dp, brush) }
}

@Composable
internal fun NextCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    border: BorderStroke? = rememberNextBorder(),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = border,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NextSimpleTopBar(
    title: String,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val pillColor = MaterialTheme.colorScheme.surfaceContainer
    val pillContentColor = contentColorFor(pillColor)

    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                Surface(
                    shape = CircleShape,
                    color = pillColor,
                    contentColor = pillContentColor,
                    border = pillBorder,
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        actions = {
            if (actions != null) {
                Surface(
                    shape = CircleShape,
                    color = pillColor,
                    contentColor = pillContentColor,
                    border = pillBorder,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp),
                        content = actions
                    )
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
