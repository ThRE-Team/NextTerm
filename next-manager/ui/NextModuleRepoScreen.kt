/*
 * NextModuleRepoScreen - KernelSU Next Module Repo sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import coil.compose.AsyncImage
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextSearchTopBar
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextIconColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

private const val NEXT_REPO_PREFS_NAME = "module_repo_prefs"
private const val NEXT_REPO_KEY_JSON_URLS = "json_urls"
private const val NEXT_REPO_KEY_NON_FREE_ENABLED = "non_free_enabled"
private val NEXT_REPO_DEFAULT_JSON_URLS = listOf(
    "https://raw.githubusercontent.com/KernelSU-Next/KernelSU-Next-Modules-Repo/refs/heads/main/modules.json",
    "https://raw.githubusercontent.com/ThRE-Team/Next-Manager-Modules-Repo/refs/heads/main/modules.json"
)
private const val NEXT_REPO_NON_FREE_JSON_URL = "https://raw.githubusercontent.com/KernelSU-Next/KernelSU-Next-Modules-Repo/refs/heads/main/non_free_modules.json"
private const val NEXT_REPO_URL_SEPARATOR = "|||"
private const val NEXT_REPO_CONNECT_TIMEOUT_MS = 15_000
private const val NEXT_REPO_READ_TIMEOUT_MS = 15_000
private const val NEXT_REPO_MAX_PARALLEL_FETCHES = 4

private fun getNextRepoPrefs(context: Context): SharedPreferences =
    context.getSharedPreferences(NEXT_REPO_PREFS_NAME, Context.MODE_PRIVATE)

private fun saveNextRepoJsonUrls(context: Context, urls: List<String>) {
    getNextRepoPrefs(context).edit()
        .putString(NEXT_REPO_KEY_JSON_URLS, urls.joinToString(NEXT_REPO_URL_SEPARATOR))
        .apply()
}

private fun loadNextRepoJsonUrls(context: Context): List<String> {
    val raw = getNextRepoPrefs(context).getString(NEXT_REPO_KEY_JSON_URLS, null)
    return if (raw.isNullOrBlank()) {
        NEXT_REPO_DEFAULT_JSON_URLS
    } else {
        raw.split(NEXT_REPO_URL_SEPARATOR).filter { it.isNotBlank() }
    }
}

private fun saveNextRepoNonFreeEnabled(context: Context, enabled: Boolean) {
    getNextRepoPrefs(context).edit()
        .putBoolean(NEXT_REPO_KEY_NON_FREE_ENABLED, enabled)
        .apply()
}

private fun loadNextRepoNonFreeEnabled(context: Context): Boolean =
    getNextRepoPrefs(context).getBoolean(NEXT_REPO_KEY_NON_FREE_ENABLED, false)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NextModuleRepoScreen(navigator: DestinationsNavigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val bottomBarScrollState = LocalScrollState.current
    val bottomBarScrollConnection = if (bottomBarScrollState != null) {
        rememberScrollConnection(
            isScrollingDown = bottomBarScrollState.isScrollingDown,
            scrollOffset = bottomBarScrollState.scrollOffset,
            previousScrollOffset = bottomBarScrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null
    val snackBarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val border = rememberNextBorder()
    val iconColor = rememberNextIconColor()

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    var jsonUrls by remember { mutableStateOf(loadNextRepoJsonUrls(context)) }
    var nonFreeEnabled by remember { mutableStateOf(loadNextRepoNonFreeEnabled(context)) }

    var showRepoManagerDialog by remember { mutableStateOf(false) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var pendingUrl by remember { mutableStateOf("") }

    var searchText by remember { mutableStateOf("") }
    var moduleState by remember { mutableStateOf<ModuleRepoState>(ModuleRepoState.Loading) }
    var isRefreshing by remember { mutableStateOf(false) }
    var loadJob by remember { mutableStateOf<Job?>(null) }
    var loadVersion by remember { mutableIntStateOf(0) }
    var downloadingModuleName by remember { mutableStateOf<String?>(null) }
    var activeDownloadId by remember { mutableStateOf<Long?>(null) }
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var expandedRepoUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val developerOptionsEnabled = prefs.getBoolean("enable_developer_options", false)
    var sortAToZ by remember { mutableStateOf(prefs.getBoolean("module_sort_a_to_z", true)) }
    var sortZToA by remember { mutableStateOf(prefs.getBoolean("module_sort_z_to_a", false)) }
    var sortStarsLowToHigh by remember { mutableStateOf(prefs.getBoolean("module_sort_stars_low_to_high", false)) }
    var sortStarsHighToLow by remember { mutableStateOf(prefs.getBoolean("module_sort_stars_high_to_low", false)) }

    val onModuleDownloaded: (Uri) -> Unit = { uri ->
        downloadingModuleName = null
        activeDownloadId = null
        navigator.navigate(
            FlashScreenDestination(FlashIt.FlashModules(listOf(uri)))
        )
    }

    if (LocalNavigationTabActive.current) {
        DownloadListener(
            context,
            downloadId = activeDownloadId,
            onFailure = {
                downloadingModuleName = null
                activeDownloadId = null
            },
            onDownloaded = onModuleDownloaded
        )
    }

    suspend fun fetchModuleReposFromJson(jsonUrl: String): List<ModuleRepo>? {
        return withContext(Dispatchers.IO) {
            try {
                val conn = URL(jsonUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = NEXT_REPO_CONNECT_TIMEOUT_MS
                conn.readTimeout = NEXT_REPO_READ_TIMEOUT_MS
                conn.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")
                val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                conn.disconnect()

                val arr = JSONArray(text)
                val out = mutableListOf<ModuleRepo>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    out += ModuleRepo(
                        name = obj.optString("name"),
                        description = obj.optString("description"),
                        author = obj.optString("author"),
                        repoUrl = obj.optString("repoUrl"),
                        bannerLink = obj.optString("bannerUrl", ""),
                        license = obj.optString("license", ""),
                        visibility = obj.optInt("visibility", 1)
                    )
                }
                out
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    suspend fun loadModules(keepContent: Boolean = false) {
        try {
            if (!keepContent) moduleState = ModuleRepoState.Loading
            val effectiveUrls = if (nonFreeEnabled) jsonUrls + NEXT_REPO_NON_FREE_JSON_URL else jsonUrls
            val repoResults = withContext(Dispatchers.IO) {
                effectiveUrls.map { url -> async { fetchModuleReposFromJson(url) } }
                    .awaitAll()
            }
            val allModules = repoResults.filterNotNull().flatten()

            val seen = mutableSetOf<String>()
            val visibleModules = allModules
                .filter { it.visibility == 1 }
                .filter { module -> seen.add("${module.name}||${module.repoUrl}") }

            if (visibleModules.isEmpty()) {
                moduleState = if (repoResults.any { it == null }) {
                    ModuleRepoState.Error(context.getString(R.string.unknown_error))
                } else {
                    ModuleRepoState.Success(emptyList())
                }
                return
            }

            moduleState = ModuleRepoState.Success(
                visibleModules.map { it.copy(latestVersion = "", downloadUrl = "", stars = -1, isLoading = true) }
            )

            val fetchLimit = Semaphore(NEXT_REPO_MAX_PARALLEL_FETCHES)
            coroutineScope {
                visibleModules.forEach { baseModule ->
                    launch {
                        try {
                            val releaseInfo = fetchLimit.withPermit { fetchNextRepoReleaseInfo(baseModule.repoUrl) }
                            val updated = baseModule.copy(
                                latestVersion = releaseInfo?.version ?: "null",
                                downloadUrl = releaseInfo?.zipUrl ?: "",
                                stars = releaseInfo?.stars ?: -1,
                                isLoading = false
                            )
                            val current = moduleState
                            if (current is ModuleRepoState.Success) {
                                val mutable = current.modules.toMutableList()
                                val idx = mutable.indexOfFirst { it.name == baseModule.name && it.repoUrl == baseModule.repoUrl }
                                if (idx >= 0) mutable[idx] = updated else mutable.add(updated)
                                moduleState = ModuleRepoState.Success(mutable)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val updated = baseModule.copy(latestVersion = "null", downloadUrl = "", stars = -1, isLoading = false)
                            val current = moduleState
                            if (current is ModuleRepoState.Success) {
                                val mutable = current.modules.toMutableList()
                                val idx = mutable.indexOfFirst { it.name == baseModule.name && it.repoUrl == baseModule.repoUrl }
                                if (idx >= 0) mutable[idx] = updated else mutable.add(updated)
                                moduleState = ModuleRepoState.Success(mutable)
                            }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            moduleState = ModuleRepoState.Error(e.message ?: context.getString(R.string.unknown_error))
        }
    }

    fun requestLoad(keepContent: Boolean = false) {
        val version = ++loadVersion
        loadJob?.cancel()
        isRefreshing = true
        if (!keepContent) moduleState = ModuleRepoState.Loading
        loadJob = scope.launch {
            try {
                loadModules(keepContent)
            } finally {
                if (loadVersion == version) isRefreshing = false
            }
        }
    }

    LaunchedEffect(jsonUrls, nonFreeEnabled) {
        requestLoad()
    }

    if (showRepoManagerDialog) {
        AlertDialog(
            onDismissRequest = { showRepoManagerDialog = false },
            title = { Text(stringResource(R.string.manage_repositories)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.non_free_repo),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.non_free_repo_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ExpressiveSwitch(
                            checked = nonFreeEnabled,
                            onCheckedChange = { enabled ->
                                nonFreeEnabled = enabled
                                saveNextRepoNonFreeEnabled(context, enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    if (jsonUrls.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_repositories_configured),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    } else {
                        jsonUrls.forEachIndexed { index, url ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = {
                                        editingIndex = index
                                        pendingUrl = url
                                        showAddEditDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                                IconButton(
                                    onClick = {
                                        val updated = jsonUrls.toMutableList().also { it.removeAt(index) }
                                        jsonUrls = updated
                                        saveNextRepoJsonUrls(context, updated)
                                    },
                                    enabled = jsonUrls.size > 1
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            }
                            if (index < jsonUrls.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            editingIndex = null
                            pendingUrl = ""
                            showAddEditDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.add_repository))
                    }

                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.TextButtonContentPadding,
                        onClick = {
                            jsonUrls = NEXT_REPO_DEFAULT_JSON_URLS
                            saveNextRepoJsonUrls(context, NEXT_REPO_DEFAULT_JSON_URLS)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.reset_to_default))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showRepoManagerDialog = false },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.TextButtonContentPadding
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showAddEditDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddEditDialog = false
                pendingUrl = ""
            },
            title = { Text(stringResource(if (editingIndex == null) R.string.add_repository else R.string.repo_edit_title)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.repo_enter_json_url),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = pendingUrl,
                        onValueChange = { pendingUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 3,
                        shape = MaterialTheme.shapes.large,
                        placeholder = { Text("https://...") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                    onClick = {
                        val trimmed = pendingUrl.trim()
                        if (trimmed.isNotBlank()) {
                            val updated = jsonUrls.toMutableList()
                            val idx = editingIndex
                            if (idx == null) updated.add(trimmed) else updated[idx] = trimmed
                            jsonUrls = updated
                            saveNextRepoJsonUrls(context, updated)
                            showAddEditDialog = false
                            pendingUrl = ""
                        }
                    }
                ) {
                    Text(stringResource(if (editingIndex == null) R.string.add_repository else R.string.repo_apply))
                }
            },
            dismissButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                    onClick = {
                        showAddEditDialog = false
                        pendingUrl = ""
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    NextBackgroundBox { config ->
        val errorTextColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextSearchTopBar(
                    title = stringResource(R.string.module_repo_screen),
                    searchText = searchText,
                    onSearchTextChange = { searchText = it },
                    onClearClick = { searchText = "" },
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    actions = {
                        IconButton(onClick = { showRepoManagerDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                        }
                        IconButton(onClick = { navigator.navigate(MetaModuleScreenDestination) }) {
                            Icon(
                                imageVector = Icons.Filled.SettingsSuggest,
                                contentDescription = stringResource(id = R.string.module_repo_screen),
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                        }
                    },
                    dropdownContent = {
                        var showDropdown by remember { mutableStateOf(false) }
                        IconButton(onClick = { showDropdown = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(id = R.string.settings),
                                tint = iconColor,
                                modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                            )
                            DropdownMenu(
                                expanded = showDropdown,
                                onDismissRequest = { showDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.module_sort_a_to_z)) },
                                    trailingIcon = { Checkbox(checked = sortAToZ, onCheckedChange = null) },
                                    onClick = {
                                        sortAToZ = !sortAToZ
                                        sortZToA = false
                                        sortStarsLowToHigh = false
                                        sortStarsHighToLow = false
                                        prefs.edit()
                                            .putBoolean("module_sort_a_to_z", sortAToZ)
                                            .putBoolean("module_sort_z_to_a", false)
                                            .putBoolean("module_sort_stars_low_to_high", false)
                                            .putBoolean("module_sort_stars_high_to_low", false)
                                            .apply()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.module_sort_z_to_a)) },
                                    trailingIcon = { Checkbox(checked = sortZToA, onCheckedChange = null) },
                                    onClick = {
                                        sortZToA = !sortZToA
                                        sortAToZ = false
                                        sortStarsLowToHigh = false
                                        sortStarsHighToLow = false
                                        prefs.edit()
                                            .putBoolean("module_sort_z_to_a", sortZToA)
                                            .putBoolean("module_sort_a_to_z", false)
                                            .putBoolean("module_sort_stars_low_to_high", false)
                                            .putBoolean("module_sort_stars_high_to_low", false)
                                            .apply()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.module_sort_stars_low_to_high)) },
                                    trailingIcon = { Checkbox(checked = sortStarsLowToHigh, onCheckedChange = null) },
                                    onClick = {
                                        sortStarsLowToHigh = !sortStarsLowToHigh
                                        sortStarsHighToLow = false
                                        sortAToZ = false
                                        sortZToA = false
                                        prefs.edit()
                                            .putBoolean("module_sort_stars_low_to_high", sortStarsLowToHigh)
                                            .putBoolean("module_sort_stars_high_to_low", false)
                                            .putBoolean("module_sort_a_to_z", false)
                                            .putBoolean("module_sort_z_to_a", false)
                                            .apply()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.module_sort_stars_high_to_low)) },
                                    trailingIcon = { Checkbox(checked = sortStarsHighToLow, onCheckedChange = null) },
                                    onClick = {
                                        sortStarsHighToLow = !sortStarsHighToLow
                                        sortStarsLowToHigh = false
                                        sortAToZ = false
                                        sortZToA = false
                                        prefs.edit()
                                            .putBoolean("module_sort_stars_high_to_low", sortStarsHighToLow)
                                            .putBoolean("module_sort_stars_low_to_high", false)
                                            .putBoolean("module_sort_a_to_z", false)
                                            .putBoolean("module_sort_z_to_a", false)
                                            .apply()
                                    }
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = { ExpressiveSnackbarHost(snackBarHost, modifier = Modifier.padding(bottom = navBarPadding)) },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { paddingValues ->
            ExpressivePullToRefreshBox(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                isRefreshing = isRefreshing || moduleState is ModuleRepoState.Loading,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    requestLoad(keepContent = moduleState is ModuleRepoState.Success)
                }
            ) {
                when (val state = moduleState) {
                    is ModuleRepoState.Loading -> Unit
                    is ModuleRepoState.Success -> {
                        val filteredModules = if (searchText.isBlank()) {
                            state.modules
                        } else {
                            state.modules.filter { module ->
                                module.name.contains(searchText, ignoreCase = true) ||
                                    module.description.contains(searchText, ignoreCase = true) ||
                                    module.author.contains(searchText, ignoreCase = true)
                            }
                        }

                        val sortedModules = when {
                            sortAToZ -> filteredModules.sortedBy { it.name.lowercase() }
                            sortZToA -> filteredModules.sortedByDescending { it.name.lowercase() }
                            sortStarsLowToHigh -> filteredModules.sortedWith(compareBy { if (it.stars < 0) Int.MAX_VALUE else it.stars })
                            sortStarsHighToLow -> filteredModules.sortedWith(compareByDescending { if (it.stars < 0) Int.MIN_VALUE else it.stars })
                            else -> filteredModules
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .let { modifier ->
                                    if (bottomBarScrollConnection != null) {
                                        modifier
                                            .nestedScroll(bottomBarScrollConnection)
                                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                                    } else {
                                        modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                    }
                                },
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 16.dp + navBarPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (sortedModules.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillParentMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.module_list_empty),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            itemsIndexed(sortedModules) { index, module ->
                                val isThisModuleDownloading = downloadingModuleName == module.name
                                val isInstallEnabled = downloadingModuleName == null || isThisModuleDownloading

                                NextModuleRepoCard(
                                    module = module,
                                    shape = stackShape(index, sortedModules.size),
                                    config = config,
                                    border = border,
                                    isInstallEnabled = isInstallEnabled,
                                    isDownloading = isThisModuleDownloading,
                                    expanded = developerOptionsEnabled || expandedRepoUrl == module.repoUrl,
                                    onExpandToggle = {
                                        if (!developerOptionsEnabled) {
                                            expandedRepoUrl = if (expandedRepoUrl == module.repoUrl) null else module.repoUrl
                                        }
                                    },
                                    onOpenRepo = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(module.repoUrl))
                                        context.startActivity(intent)
                                    },
                                    onDownload = { selectedModule ->
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                R.string.module_start_downloading,
                                                selectedModule.name
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        downloadingModuleName = selectedModule.name
                                        scope.launch {
                                            try {
                                                val fileName = "${selectedModule.name.replace(" ", "_")}_${selectedModule.latestVersion.replace("/", "_")}.zip"
                                                download(
                                                    context,
                                                    selectedModule.downloadUrl,
                                                    fileName,
                                                    context.getString(R.string.repo_download_progress, selectedModule.name),
                                                    onDownloadStarted = { activeDownloadId = it }
                                                )
                                            } catch (e: Exception) {
                                                snackBarHost.showSnackbar(
                                                    context.getString(R.string.repo_download_error, e.message.orEmpty())
                                                )
                                                downloadingModuleName = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    is ModuleRepoState.Error -> {
                        LazyColumn(Modifier.fillMaxSize()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.error_loading_modules),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = errorTextColor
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextModuleRepoCard(
    module: ModuleRepo,
    config: NextVisualConfig,
    border: BorderStroke?,
    isInstallEnabled: Boolean = true,
    isDownloading: Boolean = false,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    onOpenRepo: () -> Unit,
    onDownload: (ModuleRepo) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = stackShape(isFirst = true, isLast = true)
) {
    val containerColor = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val headlineColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onExpandToggle() }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val context = LocalContext.current
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val useBanner = prefs.getBoolean("use_banner", true)

            if (useBanner && module.bannerLink.isNotEmpty()) {
                val fadeColor = containerColor

                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (module.bannerLink.startsWith("http", true)) {
                        AsyncImage(
                            model = module.bannerLink,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.18f
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        fadeColor.copy(alpha = 0.0f),
                                        fadeColor.copy(alpha = 0.8f)
                                    ),
                                    startY = 0f,
                                    endY = Float.POSITIVE_INFINITY
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp, 18.dp, 22.dp, 12.dp)
            ) {
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = headlineColor
                )
                val version = module.latestVersion.ifEmpty { stringResource(R.string.loading) }
                Text(
                    text = "${stringResource(R.string.module_version)}: $version",
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor
                )
                Text(
                    text = "${stringResource(R.string.module_author)}: ${module.author}",
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor
                )

                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 3,
                    modifier = Modifier.padding(top = 12.dp)
                )

                val hasLicense = module.license.isNotEmpty()
                val hasStars = !module.isLoading && module.stars >= 0

                if (hasLicense || hasStars) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasLicense) {
                            val badgeBg = if (config.hasCustomBg) Color.White.copy(alpha = 0.14f) else LabelItemDefaults.style.containerColor
                            val badgeFg = if (config.hasCustomBg) Color.White else LabelItemDefaults.style.contentColor
                            LabelItem(
                                icon = {
                                    Icon(
                                        tint = badgeFg,
                                        imageVector = Icons.Filled.LocalOffer,
                                        contentDescription = null,
                                        modifier = if (config.hasCustomBg) Modifier.enjoyIconBrush(border) else Modifier
                                    )
                                },
                                text = {
                                    Text(
                                        text = module.license,
                                        style = LabelItemDefaults.style.textStyle.copy(color = badgeFg)
                                    )
                                },
                                style = LabelItemDefaults.style.copy(containerColor = badgeBg)
                            )
                        }
                        if (hasStars) {
                            val starsText = when {
                                module.stars >= 1_000 -> "${"%.1f".format(module.stars / 1000.0)}k"
                                else -> "${module.stars}"
                            }
                            val badgeBg = if (config.hasCustomBg) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                            val badgeFg = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
                            LabelItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        tint = badgeFg,
                                        contentDescription = null
                                    )
                                },
                                text = {
                                    Text(
                                        text = starsText,
                                        style = LabelItemDefaults.style.textStyle.copy(color = badgeFg)
                                    )
                                },
                                style = LabelItemDefaults.style.copy(containerColor = badgeBg)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (expanded) 12.dp else 2.dp))

                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn() + expandVertically(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onDownload(module) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            enabled = module.downloadUrl.isNotEmpty() && isInstallEnabled,
                            shapes = ButtonDefaults.shapes(shape = ButtonDefaults.textShape),
                            contentPadding = ButtonDefaults.TextButtonContentPadding
                        ) {
                            if (isDownloading) {
                                LoadingIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = LocalContentColor.current
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                modifier = Modifier.padding(start = 7.dp),
                                text = stringResource(R.string.install)
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenRepo,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = ButtonDefaults.TextButtonContentPadding,
                            colors = if (config.hasCustomBg) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.filledTonalButtonColors()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                modifier = Modifier.padding(start = 7.dp),
                                text = stringResource(R.string.open)
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchNextRepoReleaseInfo(repoUrl: String): ReleaseInfoModuleRepo? {
    return withContext(Dispatchers.IO) {
        try {
            val stars = try {
                val htmlConn = URL(repoUrl).openConnection() as HttpURLConnection
                htmlConn.connectTimeout = NEXT_REPO_CONNECT_TIMEOUT_MS
                htmlConn.readTimeout = NEXT_REPO_READ_TIMEOUT_MS
                htmlConn.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")
                htmlConn.setRequestProperty("Accept", "text/html")
                val starsRegex = """"stargazerCount":(\d+)""".toRegex()
                val match = htmlConn.inputStream.bufferedReader().useLines { lines ->
                    lines.firstNotNullOfOrNull { starsRegex.find(it) }
                }
                htmlConn.disconnect()
                match?.groupValues?.get(1)?.toIntOrNull() ?: -1
            } catch (e: Exception) {
                e.printStackTrace()
                -1
            }

            val latestUrl = "$repoUrl/releases/latest"
            val connection = URL(latestUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = NEXT_REPO_CONNECT_TIMEOUT_MS
            connection.readTimeout = NEXT_REPO_READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")

            val redirectUrl = connection.getHeaderField("Location")
            connection.disconnect()

            if (redirectUrl == null) return@withContext ReleaseInfoModuleRepo(
                version = "null",
                zipUrl = "",
                stars = stars
            )

            val tagMatch = """/tag/([^/?\s]+)""".toRegex()
                .find(redirectUrl)?.groupValues?.get(1)
                ?: return@withContext ReleaseInfoModuleRepo(version = "null", zipUrl = "", stars = stars)

            val releasePageUrl = "$repoUrl/releases/expanded_assets/$tagMatch"
            val pageConnection = URL(releasePageUrl).openConnection()
            pageConnection.connectTimeout = NEXT_REPO_CONNECT_TIMEOUT_MS
            pageConnection.readTimeout = NEXT_REPO_READ_TIMEOUT_MS
            pageConnection.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")

            val pageHtml = BufferedReader(InputStreamReader(pageConnection.getInputStream())).use {
                it.readText()
            }

            val zipUrlMatch = """href="(/[^"]+/releases/download/[^"]+\.zip)"""".toRegex()
                .find(pageHtml)?.groupValues?.get(1)

            ReleaseInfoModuleRepo(
                version = tagMatch,
                zipUrl = if (zipUrlMatch != null) "https://github.com$zipUrlMatch" else "",
                stars = stars
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}