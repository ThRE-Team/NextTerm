/*
 * NextTemplateEditorScreen - KernelSU Next Template Editor sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.rifsxd.ksunext.*
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.toOrdinalList
import com.rifsxd.ksunext.toRootProfileFlags
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.*
import com.rifsxd.ksunext.ui.component.profile.RootProfileConfig
import com.rifsxd.ksunext.ui.navigation.*
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.util.deleteAppProfileTemplate
import com.rifsxd.ksunext.ui.util.getAppProfileTemplate
import com.rifsxd.ksunext.ui.viewmodel.TemplateViewModel
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.rememberNextBorder

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NextTemplateEditorScreen(
    navigator: DestinationsNavigator,
    initialTemplate: TemplateViewModel.TemplateInfo,
    readOnly: Boolean = true,
) {
    val isCreation = initialTemplate.id.isBlank()
    val autoSave = !isCreation
    val border = rememberNextBorder()

    var template by rememberSaveable {
        mutableStateOf(initialTemplate)
    }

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

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    BackHandler {
        navigator.navigateBack(result = !readOnly)
    }

    NextBackgroundBox { config ->
        val cardBg = if (config.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                val author = if (initialTemplate.author.isNotEmpty()) "@${initialTemplate.author}" else ""
                val readOnlyHint = if (readOnly) {
                    " - ${stringResource(id = R.string.app_profile_template_readonly)}"
                } else {
                    ""
                }
                val titleSummary = "${initialTemplate.id}$author$readOnlyHint"
                val saveTemplateFailed = stringResource(id = R.string.app_profile_template_save_failed)
                val context = LocalContext.current

                NextTopBar(
                    title = if (isCreation) {
                        stringResource(R.string.app_profile_template_create)
                    } else if (readOnly) {
                        stringResource(R.string.app_profile_template_view)
                    } else {
                        stringResource(R.string.app_profile_template_edit)
                    },
                    subtitle = titleSummary.ifBlank { null },
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.navigateBack(result = !readOnly) },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (!readOnly) {
                            IconButton(
                                onClick = {
                                    if (deleteAppProfileTemplate(template.id)) {
                                        navigator.navigateBack(result = true)
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Filled.DeleteForever,
                                    contentDescription = stringResource(id = R.string.app_profile_template_delete)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (saveTemplate(template, isCreation)) {
                                        navigator.navigateBack(result = true)
                                    } else {
                                        Toast.makeText(context, saveTemplateFailed, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Save,
                                    contentDescription = stringResource(id = R.string.app_profile_template_save)
                                )
                            }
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
                    .let { mod ->
                        if (bottomBarScrollConnection != null) {
                            mod
                                .nestedScroll(bottomBarScrollConnection)
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            mod.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBarPadding)
                    .pointerInteropFilter { readOnly },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    border = border,
                    colors = CardDefaults.cardColors(containerColor = cardBg)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCreation) {
                            var errorHint by remember { mutableStateOf("") }
                            val idConflictError = stringResource(id = R.string.app_profile_template_id_exist)
                            val idInvalidError = stringResource(id = R.string.app_profile_template_id_invalid)
                            NextTemplateTextEdit(
                                label = stringResource(id = R.string.app_profile_template_id),
                                text = template.id,
                                errorHint = errorHint,
                                isError = errorHint.isNotEmpty()
                            ) { value ->
                                errorHint = if (nextIsTemplateExist(value)) {
                                    idConflictError
                                } else if (!nextIsValidTemplateId(value)) {
                                    idInvalidError
                                } else {
                                    ""
                                }
                                template = template.copy(id = value)
                            }
                        }

                        NextTemplateTextEdit(
                            label = stringResource(id = R.string.app_profile_template_name),
                            text = template.name
                        ) { value ->
                            template.copy(name = value).run {
                                if (autoSave && !saveTemplate(this)) {
                                    return@run
                                }
                                template = this
                            }
                        }

                        NextTemplateTextEdit(
                            label = stringResource(id = R.string.app_profile_template_description),
                            text = template.description
                        ) { value ->
                            template.copy(description = value).run {
                                if (autoSave && !saveTemplate(this)) {
                                    return@run
                                }
                                template = this
                            }
                        }
                    }
                }

                RootProfileConfig(
                    fixedName = true,
                    profile = toNativeProfile(template),
                    onProfileChange = {
                        template.copy(
                            uid = it.uid,
                            gid = it.gid,
                            groups = it.groups,
                            capabilities = it.capabilities,
                            context = it.context,
                            namespace = it.namespace,
                            rules = it.rules.split("\n"),
                            flags = it.flags.toRootProfileFlags().toOrdinalList()
                        ).run {
                            if (autoSave && !saveTemplate(this)) {
                                return@run
                            }
                            template = this
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NextTemplateTextEdit(
    label: String,
    text: String,
    errorHint: String = "",
    isError: Boolean = false,
    onValueChange: (String) -> Unit = {}
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = text,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = expressiveTextFieldColors(),
        label = { Text(label) },
        supportingText = if (errorHint.isNotBlank() && isError) {
            { Text(errorHint, color = MaterialTheme.colorScheme.error) }
        } else null,
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onDone = { keyboardController?.hide() }
        ),
        onValueChange = onValueChange
    )
}

private fun nextIsValidTemplateId(id: String): Boolean {
    return Regex("""^([A-Za-z][A-Za-z\d_]*\.)*[A-Za-z][A-Za-z\d_]*$""").matches(id)
}

private fun nextIsTemplateExist(id: String): Boolean {
    return getAppProfileTemplate(id).isNotBlank()
}