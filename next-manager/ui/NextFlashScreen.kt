/*
 * NextFlashScreen - KernelSU Next Flash console sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.text.BidiFormatter
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.util.*
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextCornerRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextFlashScreen(
    navigator: DestinationsNavigator,
    flashIt: FlashIt,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var tempText: String
    val logContent = rememberSaveable { StringBuilder() }
    var showFloatAction by rememberSaveable { mutableStateOf(false) }

    val snackBarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isButtonHidden = remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val border = rememberNextBorder()
    var flashing by rememberSaveable {
        mutableStateOf(FlashingStatus.FLASHING)
    }
    val context = LocalContext.current

    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val developerOptionsEnabled = prefs.getBoolean("enable_developer_options", false)
    val softRebootAfterModuleFlash = prefs.getBoolean("soft_reboot_after_module_flash", false)

    val view = LocalView.current
    DisposableEffect(flashing) {
        view.keepScreenOn = flashing == FlashingStatus.FLASHING
        onDispose {
            view.keepScreenOn = false
        }
    }

    BackHandler(enabled = flashing == FlashingStatus.FLASHING) {
        // Disable back button if flashing is running
    }

    BackHandler(enabled = flashing != FlashingStatus.FLASHING) {
        navigator.popBackStack()
    }

    val confirmDialog = rememberConfirmDialog()
    var confirmed by rememberSaveable {
        mutableStateOf(flashIt !is FlashIt.FlashModules && flashIt !is FlashIt.FlashAnyKernel)
    }
    var pendingFlashIt by rememberSaveable { mutableStateOf<FlashIt?>(null) }
    var hasFlashed by rememberSaveable { mutableStateOf(false) }
    var hotInstalledWebUiModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var hotInstalledWebUiModuleName by rememberSaveable { mutableStateOf<String?>(null) }
    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { }

    LaunchedEffect(flashIt) {
        when {
            flashIt is FlashIt.FlashModules && !confirmed -> {
                val uris = flashIt.uris
                val modules = withContext(Dispatchers.IO) {
                    uris.map { uri -> uri.getModuleMetadata(context) }
                }
                val moduleDetails = modules.mapIndexed { index, module ->
                    buildString {
                        append("${index + 1}. ${module.fileName}\n")
                        append("- ${context.getString(R.string.module_id)}: ${module.id}\n")
                        append("- ${context.getString(R.string.module)}: ${module.name}\n")
                        append("- ${context.getString(R.string.module_version)}: ${module.version}\n")
                        append("- ${context.getString(R.string.module_author)}: ${module.author}\n")
                    }
                }.joinToString("\n\n")
                val result = confirmDialog.awaitConfirm(
                    title = context.getString(R.string.module),
                    content = moduleDetails,
                    markdown = true
                )
                if (result == ConfirmResult.Confirmed) {
                    confirmed = true
                    pendingFlashIt = flashIt
                } else {
                    navigator.popBackStack()
                }
            }
            flashIt is FlashIt.FlashAnyKernel && !confirmed -> {
                val name = flashIt.uri.getFileName(context)
                val result = confirmDialog.awaitConfirm(
                    title = context.getString(R.string.flash_anykernel),
                    content = context.getString(R.string.anykernel_flash_prompt, name),
                    markdown = true
                )
                if (result == ConfirmResult.Confirmed) {
                    confirmed = true
                    pendingFlashIt = flashIt
                } else {
                    navigator.popBackStack()
                }
            }
            else -> {
                confirmed = true
                pendingFlashIt = flashIt
            }
        }
    }

    LaunchedEffect(confirmed, pendingFlashIt) {
        if (!confirmed || pendingFlashIt == null || text.isNotEmpty() || hasFlashed) return@LaunchedEffect
        hasFlashed = true
        hotInstalledWebUiModuleId = null
        hotInstalledWebUiModuleName = null
        withContext(Dispatchers.IO) {
            val currentFlashIt = pendingFlashIt!!
            flashIt(currentFlashIt, onStdout = {
                tempText = "$it\n"
                if (tempText.startsWith("\u001B[H\u001B[J")) {
                    text = tempText.substring(6)
                } else {
                    text += tempText
                }
                logContent.append(it).append("\n")
            }, onStderr = {
                logContent.append(it).append("\n")
            }).apply {
                if (code != 0) {
                    text += context.getString(R.string.flash_error_output, code, err)
                }
                if (showReboot) {
                    text += "\n\n\n"
                    showFloatAction = true
                }
                flashing = if (code == 0) FlashingStatus.SUCCESS else FlashingStatus.FAILED
                if (code == 0 && !showReboot && currentFlashIt is FlashIt.FlashModules) {
                    val installedModules = currentFlashIt.uris.map {
                        it.getModuleMetadata(context)
                    }
                    val webUiModule = runCatching {
                        val moduleList = JSONArray(listModules())
                        installedModules.asReversed().firstOrNull { module ->
                            (0 until moduleList.length()).any { index ->
                                val moduleInfo = moduleList.getJSONObject(index)
                                moduleInfo.optString("id") == module.id &&
                                    moduleInfo.optBoolean("web")
                            }
                        }
                    }.getOrNull()
                    hotInstalledWebUiModuleId = webUiModule?.id
                    hotInstalledWebUiModuleName = webUiModule?.name
                }
            }
        }
    }

    NextBackgroundBox { config ->
        val consoleBg = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }

        val statusTitle = stringResource(
            when (flashing) {
                FlashingStatus.FLASHING -> R.string.flashing
                FlashingStatus.SUCCESS -> R.string.flash_success
                FlashingStatus.FAILED -> R.string.flash_failed
            }
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = statusTitle,
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed {
                        if (flashing != FlashingStatus.FLASHING) {
                            navigator.popBackStack()
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (flashing != FlashingStatus.FLASHING) {
                                    scope.launch {
                                        val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
                                        val date = format.format(Date())
                                        val file = File(
                                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                            "KernelSU_Next_install_log_${date}.log"
                                        )
                                        file.writeText(logContent.toString())
                                        snackBarHost.showSnackbar(
                                            context.getString(
                                                R.string.log_saved_to,
                                                BidiFormatter.getInstance().unicodeWrap(file.absolutePath)
                                            )
                                        )
                                    }
                                }
                            },
                            enabled = flashing != FlashingStatus.FLASHING
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                val hasButton = flashing != FlashingStatus.FLASHING && !isButtonHidden.value
                ExpressiveSnackbarHost(
                    hostState = snackBarHost,
                    modifier = Modifier.padding(bottom = if (hasButton) 88.dp else 0.dp)
                )
            }
        ) { innerPadding ->
            KeyEventBlocker {
                it.key == Key.VolumeDown || it.key == Key.VolumeUp
            }
            val currentText = text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(rememberNextCornerRadius(24.dp)),
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = consoleBg)
                ) {
                    LogOutput(
                        text = if (developerOptionsEnabled) logContent.toString() else currentText,
                        scrollState = scrollState,
                        isScrollingDown = isButtonHidden,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                    ) {
                        val closeButton = @Composable {
                            ActionFab(Icons.Filled.Close, stringResource(R.string.close)) {
                                navigator.popBackStack()
                            }
                        }
                        val rebootButton = @Composable { reason: String ->
                            ActionFab(Icons.Filled.Refresh, stringResource(R.string.reboot)) {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        reboot(reason)
                                    }
                                }
                            }
                        }

                        if (flashing == FlashingStatus.FAILED) {
                            closeButton()
                        } else if (flashing == FlashingStatus.SUCCESS) {
                            when (flashIt) {
                                is FlashIt.FlashModules -> {
                                    val webUiModuleId = hotInstalledWebUiModuleId
                                    val webUiModuleName = hotInstalledWebUiModuleName
                                    if (showFloatAction) {
                                        rebootButton(if (softRebootAfterModuleFlash) "soft-reboot" else "")
                                    } else if (webUiModuleId != null && webUiModuleName != null) {
                                        ActionFab(Icons.Filled.Web, stringResource(R.string.webui)) {
                                            webUILauncher.launch(
                                                moduleWebUiIntent(context, webUiModuleId, webUiModuleName)
                                            )
                                        }
                                    } else {
                                        closeButton()
                                    }
                                }

                                is FlashIt.FlashBoot ->
                                    if (flashIt.boot != null && !flashIt.ota) closeButton() else rebootButton("")

                                else -> rebootButton("")
                            }
                        }
                    }
                }
            }
        }
    }
}