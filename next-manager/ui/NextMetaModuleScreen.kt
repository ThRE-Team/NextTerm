/*
 * NextMetaModuleScreen - KernelSU Next Meta Module sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.*
import com.rifsxd.ksunext.ui.viewmodel.ModuleViewModel
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.enjoyIconBrush
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

private const val NEXT_META_CONNECT_TIMEOUT_MS = 15_000
private const val NEXT_META_READ_TIMEOUT_MS = 15_000
private const val NEXT_META_MAX_PARALLEL_FETCHES = 4

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NextMetaModuleScreen(navigator: DestinationsNavigator) {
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

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp
    val modulesJsonUrl = "https://raw.githubusercontent.com/KernelSU-Next/KernelSU-Next-Modules-Repo/refs/heads/main/meta_modules.json"

    var moduleState by remember { mutableStateOf<MetaModuleState>(MetaModuleState.Loading) }
    var isRefreshing by remember { mutableStateOf(false) }
    var loadJob by remember { mutableStateOf<Job?>(null) }
    var loadVersion by remember { mutableIntStateOf(0) }
    var downloadingModuleId by remember { mutableStateOf<String?>(null) }
    var activeDownloadId by remember { mutableStateOf<Long?>(null) }
    var expandedModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    val developerOptionsEnabled = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        .getBoolean("enable_developer_options", false)

    val onModuleDownloaded: (Uri) -> Unit = { uri ->
        downloadingModuleId = null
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
                downloadingModuleId = null
                activeDownloadId = null
            },
            onDownloaded = onModuleDownloaded
        )
    }

    val moduleViewModel = viewModel<ModuleViewModel>()

    suspend fun fetchMetaModulesFromJson(jsonUrl: String): List<MetaModule>? {
        return withContext(Dispatchers.IO) {
            try {
                val conn = URL(jsonUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = NEXT_META_CONNECT_TIMEOUT_MS
                conn.readTimeout = NEXT_META_READ_TIMEOUT_MS
                conn.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")
                val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                conn.disconnect()

                val arr = JSONArray(text)
                val out = mutableListOf<MetaModule>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    out += MetaModule(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        description = obj.optString("description"),
                        author = obj.optString("author"),
                        repoUrl = obj.optString("repoUrl"),
                        bannerLink = obj.optString("bannerUrl"),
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
            if (!keepContent) moduleState = MetaModuleState.Loading
            val baseList = withContext(Dispatchers.IO) { fetchMetaModulesFromJson(modulesJsonUrl) }

            if (baseList == null) {
                moduleState = MetaModuleState.Error(context.getString(R.string.metamodule_load_failed))
                return
            }

            val visibleModules = baseList.filter { it.visibility == 1 }

            moduleState = MetaModuleState.Success(
                visibleModules.map { it.copy(latestVersion = "", downloadUrl = "", stars = -1, isLoading = true) }
            )

            val fetchLimit = Semaphore(NEXT_META_MAX_PARALLEL_FETCHES)
            coroutineScope {
                visibleModules.forEach { baseModule ->
                    launch {
                        try {
                            val releaseInfo = fetchLimit.withPermit { fetchNextMetaReleaseInfo(baseModule.repoUrl) }
                            val updated = baseModule.copy(
                                latestVersion = releaseInfo?.version ?: "null",
                                downloadUrl = releaseInfo?.zipUrl ?: "",
                                stars = releaseInfo?.stars ?: -1,
                                isLoading = false
                            )

                            val current = moduleState
                            if (current is MetaModuleState.Success) {
                                val mutable = current.modules.toMutableList()
                                val idx = mutable.indexOfFirst { it.id == baseModule.id }
                                if (idx >= 0) mutable[idx] = updated else mutable.add(updated)
                                moduleState = MetaModuleState.Success(mutable)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val updated = baseModule.copy(latestVersion = "null", downloadUrl = "", stars = -1, isLoading = false)
                            val current = moduleState
                            if (current is MetaModuleState.Success) {
                                val mutable = current.modules.toMutableList()
                                val idx = mutable.indexOfFirst { it.id == baseModule.id }
                                if (idx >= 0) mutable[idx] = updated else mutable.add(updated)
                                moduleState = MetaModuleState.Success(mutable)
                            }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            moduleState = MetaModuleState.Error(e.message ?: context.getString(R.string.unknown_error))
        }
    }

    fun requestLoad(keepContent: Boolean = false) {
        val version = ++loadVersion
        loadJob?.cancel()
        isRefreshing = true
        if (!keepContent) moduleState = MetaModuleState.Loading
        loadJob = scope.launch {
            try {
                loadModules(keepContent)
            } finally {
                if (loadVersion == version) isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        requestLoad()
    }

    NextBackgroundBox { config ->
        val errorTextColor = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.meta_module_screen),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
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
                isRefreshing = isRefreshing || moduleState is MetaModuleState.Loading,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    requestLoad(keepContent = moduleState is MetaModuleState.Success)
                }
            ) {
                when (val state = moduleState) {
                    is MetaModuleState.Loading -> Unit
                    is MetaModuleState.Success -> {
                        val installedIds = moduleViewModel.moduleList.map { it.id }
                        val hasInstalledMetaModule = state.modules.any { installedIds.contains(it.id) }
                        val sortedModules = state.modules.sortedBy { it.name.lowercase() }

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
                                val isInstalled = installedIds.contains(module.id)
                                val isThisModuleDownloading = downloadingModuleId == module.id

                                val isInstallEnabled = when {
                                    downloadingModuleId != null && !isThisModuleDownloading -> false
                                    isInstalled -> true
                                    hasInstalledMetaModule -> false
                                    else -> true
                                }

                                NextMetaModuleCard(
                                    module = module,
                                    shape = stackShape(index, sortedModules.size),
                                    config = config,
                                    border = border,
                                    isInstalled = isInstalled,
                                    isInstallEnabled = isInstallEnabled,
                                    isDownloading = isThisModuleDownloading,
                                    expanded = developerOptionsEnabled || expandedModuleId == module.id,
                                    onExpandToggle = {
                                        if (!developerOptionsEnabled) {
                                            expandedModuleId = if (expandedModuleId == module.id) null else module.id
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
                                        downloadingModuleId = selectedModule.id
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
                                                downloadingModuleId = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    is MetaModuleState.Error -> {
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
private fun NextMetaModuleCard(
    module: MetaModule,
    config: NextVisualConfig,
    border: BorderStroke?,
    isInstalled: Boolean = false,
    isInstallEnabled: Boolean = true,
    isDownloading: Boolean = false,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    onOpenRepo: () -> Unit,
    onDownload: (MetaModule) -> Unit,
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
                val hasLicense = module.license.isNotEmpty()
                val hasStars = !module.isLoading && module.stars >= 0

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

                if (hasLicense || hasStars || isInstalled) {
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
                        if (isInstalled) {
                            val badgeBg = if (config.hasCustomBg) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                            val badgeFg = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                            LabelItem(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        tint = badgeFg,
                                        contentDescription = null
                                    )
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.installed),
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
                                text = if (isInstalled) stringResource(R.string.reinstall) else stringResource(R.string.install)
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

private suspend fun fetchNextMetaReleaseInfo(repoUrl: String): ReleaseInfo? {
    return withContext(Dispatchers.IO) {
        try {
            val stars = try {
                val htmlConn = URL(repoUrl).openConnection() as HttpURLConnection
                htmlConn.connectTimeout = NEXT_META_CONNECT_TIMEOUT_MS
                htmlConn.readTimeout = NEXT_META_READ_TIMEOUT_MS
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
            connection.connectTimeout = NEXT_META_CONNECT_TIMEOUT_MS
            connection.readTimeout = NEXT_META_READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")

            val redirectUrl = connection.getHeaderField("Location")
            connection.disconnect()

            if (redirectUrl == null) return@withContext ReleaseInfo(
                version = "null",
                zipUrl = "",
                stars = stars
            )

            val tagMatch = """/tag/([^/?\s]+)""".toRegex()
                .find(redirectUrl)?.groupValues?.get(1)
                ?: return@withContext ReleaseInfo(version = "null", zipUrl = "", stars = stars)

            val releasePageUrl = "$repoUrl/releases/expanded_assets/$tagMatch"
            val pageConnection = URL(releasePageUrl).openConnection()
            pageConnection.connectTimeout = NEXT_META_CONNECT_TIMEOUT_MS
            pageConnection.readTimeout = NEXT_META_READ_TIMEOUT_MS
            pageConnection.setRequestProperty("User-Agent", "KernelSU-Next/${BuildConfig.VERSION_CODE}")

            val pageHtml = BufferedReader(InputStreamReader(pageConnection.getInputStream())).use {
                it.readText()
            }

            val zipUrlMatch = """href="(/[^"]+/releases/download/[^"]+\.zip)"""".toRegex()
                .find(pageHtml)?.groupValues?.get(1)

            ReleaseInfo(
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