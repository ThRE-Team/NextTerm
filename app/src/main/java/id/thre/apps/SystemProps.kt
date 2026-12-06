/*
 *  NextTerm - System Props Inspector & resetprop Tweaker
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSearchTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PROPS_BOOT_SCRIPT = "/data/adb/service.d/n_props.sh"

private data class SysPropEntry(
    val key: String,
    val value: String,
    val isPersistedOnBoot: Boolean = false
)

private data class SystemPropsSnapshot(
    val hasRoot: Boolean = false,
    val resetpropBin: String? = null,
    val entries: List<SysPropEntry> = emptyList(),
    val persistedKeys: Set<String> = emptySet()
)

private enum class PropPrefixFilter(val label: String, val prefix: String) {
    ALL("All", ""),
    BOOT_PERSIST("Boot Saved", "__BOOT__"),
    RO("ro.*", "ro."),
    PERSIST("persist.*", "persist."),
    VENDOR("vendor.*", "vendor."),
    SYS("sys.*", "sys."),
    DEBUG("debug.*", "debug.")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SystemPropsScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var isLoading by remember { mutableStateOf(true) }
    var snapshot by remember { mutableStateOf(SystemPropsSnapshot()) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(PropPrefixFilter.ALL) }

    var editingEntry by remember { mutableStateOf<SysPropEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun reloadProps() {
        scope.launch {
            isLoading = true
            val loaded = withContext(Dispatchers.IO) { loadSystemPropsSnapshot() }
            snapshot = loaded
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadProps()
    }

    val filteredProps by remember(snapshot.entries, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            snapshot.entries.filter { entry ->
                val matchesPrefix = when (activeFilter) {
                    PropPrefixFilter.ALL -> true
                    PropPrefixFilter.BOOT_PERSIST -> entry.isPersistedOnBoot
                    else -> entry.key.startsWith(activeFilter.prefix)
                }
                val matchesQuery = q.isEmpty() ||
                    entry.key.lowercase().contains(q) ||
                    entry.value.lowercase().contains(q)
                matchesPrefix && matchesQuery
            }
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSearchTopBar(
                    title = "System Props",
                    searchText = searchQuery,
                    onSearchTextChange = { searchQuery = it },
                    onClearClick = { searchQuery = "" },
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        if (snapshot.hasRoot) {
                            IconButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add Property",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { reloadProps() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (!snapshot.hasRoot) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Root Access Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "System Props inspector and resetprop tweaker require superuser (su) access to modify system and read-only properties.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { reloadProps() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Status Engine + Filter Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (snapshot.resetpropBin != null) {
                                ThreAccentMint.copy(alpha = 0.16f)
                            } else {
                                ThreAccentOrange.copy(alpha = 0.16f)
                            }
                        ) {
                            Text(
                                text = if (snapshot.resetpropBin != null) {
                                    "resetprop (${filteredProps.size})"
                                } else {
                                    "setprop (${filteredProps.size})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (snapshot.resetpropBin != null) ThreAccentMint else ThreAccentOrange,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        PropPrefixFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                label = {
                                    Text(
                                        text = filter.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = contentTint
                                )
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = navBarPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = filteredProps,
                            key = { it.key }
                        ) { entry ->
                            NextCard(
                                cornerRadius = 16.dp,
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { editingEntry = entry },
                                        onLongClick = {
                                            copyPropToClipboard(context, "${entry.key}=${entry.value}")
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = entry.key,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (entry.key.startsWith("ro.")) ThreAccentBlue else contentTint,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (entry.isPersistedOnBoot) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = ThreAccentMint.copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        text = "BOOT",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ThreAccentMint,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = entry.value.ifEmpty { "(empty)" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = subTint,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                copyPropToClipboard(context, "${entry.key}=${entry.value}")
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy Property",
                                                tint = subTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingEntry = entry },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit Property",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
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
    }

    // Dialog Edit Prop
    editingEntry?.let { target ->
        PropEditorDialog(
            title = "Edit System Property",
            initialKey = target.key,
            initialValue = target.value,
            isKeyEditable = false,
            initialPersistBoot = target.isPersistedOnBoot,
            canDelete = snapshot.resetpropBin != null,
            onDismiss = { editingEntry = null },
            onSave = { key, newVal, persistBoot ->
                editingEntry = null
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        applySystemProperty(
                            resetpropBin = snapshot.resetpropBin,
                            key = key,
                            value = newVal,
                            persistOnBoot = persistBoot
                        )
                    }
                    Toast.makeText(
                        context,
                        if (ok) "Applied $key" else "Failed to set $key",
                        Toast.LENGTH_SHORT
                    ).show()
                    reloadProps()
                }
            },
            onDelete = { key ->
                editingEntry = null
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        deleteSystemProperty(snapshot.resetpropBin, key)
                    }
                    Toast.makeText(
                        context,
                        if (ok) "Deleted $key" else "Failed to delete $key",
                        Toast.LENGTH_SHORT
                    ).show()
                    reloadProps()
                }
            }
        )
    }

    // Dialog Tambah / Override Prop Baru
    if (showAddDialog) {
        PropEditorDialog(
            title = "Set / Add System Property",
            initialKey = "",
            initialValue = "",
            isKeyEditable = true,
            initialPersistBoot = true,
            canDelete = false,
            onDismiss = { showAddDialog = false },
            onSave = { key, newVal, persistBoot ->
                showAddDialog = false
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        applySystemProperty(
                            resetpropBin = snapshot.resetpropBin,
                            key = key,
                            value = newVal,
                            persistOnBoot = persistBoot
                        )
                    }
                    Toast.makeText(
                        context,
                        if (ok) "Set $key=$newVal" else "Failed to set $key",
                        Toast.LENGTH_SHORT
                    ).show()
                    reloadProps()
                }
            }
        )
    }
}

@Composable
private fun PropEditorDialog(
    title: String,
    initialKey: String,
    initialValue: String,
    isKeyEditable: Boolean,
    initialPersistBoot: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (key: String, value: String, persistOnBoot: Boolean) -> Unit,
    onDelete: ((key: String) -> Unit)? = null
) {
    var keyInput by remember(initialKey) { mutableStateOf(initialKey) }
    var valInput by remember(initialValue) { mutableStateOf(initialValue) }
    var persistBoot by remember(initialPersistBoot) { mutableStateOf(initialPersistBoot) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    enabled = isKeyEditable,
                    singleLine = true,
                    label = { Text("Property Key (e.g. ro.build.tags)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valInput,
                    onValueChange = { valInput = it },
                    singleLine = false,
                    maxLines = 3,
                    label = { Text("Value") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = persistBoot,
                        onCheckedChange = { persistBoot = it }
                    )
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Persist on Boot",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Save to $PROPS_BOOT_SCRIPT",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canDelete && onDelete != null && initialKey.isNotBlank()) {
                    TextButton(
                        onClick = { onDelete(initialKey) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Property", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanKey = keyInput.trim()
                    if (cleanKey.isNotEmpty()) {
                        onSave(cleanKey, valInput.trim(), persistBoot)
                    }
                },
                enabled = keyInput.trim().isNotEmpty()
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun copyPropToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("system_prop", text))
    Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
}

private fun quotePropShellArg(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

private fun loadSystemPropsSnapshot(): SystemPropsSnapshot {
    val idOut = execPropRootOut("id")
    if (idOut == null || !idOut.contains("uid=0")) {
        return SystemPropsSnapshot(hasRoot = false)
    }

    val binDetect = execPropRootOut(
        "for B in /data/adb/magisk/magisk /data/adb/ksu/bin/resetprop /data/adb/ap/bin/resetprop \$(command -v resetprop 2>/dev/null); do " +
            "if [ -x \"\$B\" ]; then echo \"\$B\"; break; fi; done"
    )?.trim()?.takeIf { it.isNotBlank() }

    val resetpropCmd = when {
        binDetect == null -> null
        binDetect.endsWith("/magisk") -> "$binDetect resetprop"
        else -> binDetect
    }

    val persistedKeys = parseBootPersistedPropKeys()
    val rawProps = execPropRootOut("getprop").orEmpty()
    val regex = Regex("^\\[([^\\]]+)\\]: \\[(.*)\\]$")

    val list = ArrayList<SysPropEntry>(512)
    val lines = rawProps.lines()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val match = regex.matchEntire(line)
        if (match != null) {
            val k = match.groupValues[1]
            val v = match.groupValues[2]
            list.add(SysPropEntry(key = k, value = v, isPersistedOnBoot = persistedKeys.contains(k)))
        }
        i++
    }

    list.sortWith(compareByDescending<SysPropEntry> { it.isPersistedOnBoot }.thenBy { it.key })

    return SystemPropsSnapshot(
        hasRoot = true,
        resetpropBin = resetpropCmd,
        entries = list,
        persistedKeys = persistedKeys
    )
}

private fun parseBootPersistedPropKeys(): Set<String> {
    val content = execPropRootOut("[ -f $PROPS_BOOT_SCRIPT ] && cat $PROPS_BOOT_SCRIPT") ?: return emptySet()
    val keys = mutableSetOf<String>()
    content.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.startsWith("#NEXTTERM_PROP ")) {
            val k = trimmed.removePrefix("#NEXTTERM_PROP ").trim()
            if (k.isNotEmpty()) keys.add(k)
        }
    }
    return keys
}

private fun applySystemProperty(
    resetpropBin: String?,
    key: String,
    value: String,
    persistOnBoot: Boolean
): Boolean {
    val qKey = quotePropShellArg(key)
    val qVal = quotePropShellArg(value)

    val applyCmd = if (resetpropBin != null) {
        "$resetpropBin -n $qKey $qVal"
    } else {
        "setprop $qKey $qVal"
    }

    val ok = execPropRootCmd(applyCmd)
    updateBootPropEntry(key = key, value = value, persistOnBoot = persistOnBoot)
    return ok
}

private fun deleteSystemProperty(resetpropBin: String?, key: String): Boolean {
    val qKey = quotePropShellArg(key)
    val ok = if (resetpropBin != null) {
        execPropRootCmd("$resetpropBin --delete $qKey")
    } else {
        false
    }
    updateBootPropEntry(key = key, value = "", persistOnBoot = false)
    return ok
}

private fun updateBootPropEntry(key: String, value: String, persistOnBoot: Boolean) {
    val existing = execPropRootOut("[ -f $PROPS_BOOT_SCRIPT ] && cat $PROPS_BOOT_SCRIPT").orEmpty()
    val entries = linkedMapOf<String, String>()

    // Parse entri tersimpan sebelumnya
    val lines = existing.lines()
    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx].trim()
        if (line.startsWith("#NEXTTERM_PROP ")) {
            val k = line.removePrefix("#NEXTTERM_PROP ").trim()
            val nextLine = lines.getOrNull(idx + 1)?.trim().orEmpty()
            val storedVal = nextLine.substringAfter("#VAL=", "")
            if (k.isNotEmpty()) {
                entries[k] = storedVal
            }
            idx += 2
            continue
        }
        idx++
    }

    if (persistOnBoot) {
        entries[key] = value
    } else {
        entries.remove(key)
    }

    if (entries.isEmpty()) {
        execPropRootCmd("rm -f $PROPS_BOOT_SCRIPT")
        return
    }

    val sb = StringBuilder()
    sb.appendLine("#!/system/bin/sh")
    sb.appendLine("sleep 3")
    sb.appendLine("RP=\"\"")
    sb.appendLine("for B in /data/adb/magisk/magisk /data/adb/ksu/bin/resetprop /data/adb/ap/bin/resetprop \$(command -v resetprop 2>/dev/null); do")
    sb.appendLine("  if [ -x \"\$B\" ]; then RP=\"\$B\"; break; fi")
    sb.appendLine("done")
    sb.appendLine("case \"\$RP\" in */magisk) RP=\"\$RP resetprop\" ;; esac")
    sb.appendLine()

    entries.forEach { (k, v) ->
        val qK = quotePropShellArg(k)
        val qV = quotePropShellArg(v)
        sb.appendLine("#NEXTTERM_PROP $k")
        sb.appendLine("#VAL=$v")
        sb.appendLine("if [ -n \"\$RP\" ]; then \$RP -n $qK $qV; else setprop $qK $qV; fi")
    }

    execPropRootCmd(
        "mkdir -p /data/adb/service.d && cat << 'EOF' > $PROPS_BOOT_SCRIPT\n${sb.toString().trimEnd()}\nEOF\nchmod 0755 $PROPS_BOOT_SCRIPT"
    )
}

private fun execPropRootCmd(cmd: String): Boolean {
    var p: Process? = null
    return try {
        p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        p.waitFor() == 0
    } catch (_: Exception) {
        false
    } finally {
        p?.destroy()
    }
}

private fun execPropRootOut(cmd: String): String? {
    var p: Process? = null
    return try {
        p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (p.waitFor() == 0) out else null
    } catch (_: Exception) {
        null
    } finally {
        p?.destroy()
    }
}
