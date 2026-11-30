/*
 * ThRE Apps Host Activity
 * linex Project - ThRE Team
 */
package id.thre

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class ThreAppsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            val colorScheme = if (isSystemInDarkTheme()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicDarkColorScheme(this)
                } else {
                    darkColorScheme()
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicLightColorScheme(this)
                } else {
                    lightColorScheme()
                }
            }

            val threVersion = remember(this) { resolveThreVersion(this) }

            MaterialTheme(colorScheme = colorScheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ThreAppsActivity - $threVersion",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }

    private fun resolveThreVersion(context: Context): String {
        val resId = context.resources.getIdentifier(
            "thre_version_label",
            "string",
            context.packageName
        )
        if (resId != 0) {
            val fromRes = runCatching { context.getString(resId) }.getOrNull()
            if (!fromRes.isNullOrBlank()) return fromRes
        }

        return runCatching {
            val clazz = Class.forName("id.thre.BuildConfig")
            clazz.getField("GIT_TAG_COMMIT").get(null) as? String
        }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "dev"
    }
}
