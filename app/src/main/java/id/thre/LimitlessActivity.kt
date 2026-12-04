/*
 *  NextTerm - Limitless Kernel Addon Activity
 *  Copyright (C) 2026 ThRE Team
 */

package id.thre

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.thre.limitless.LimitlessAddonScreen
import id.thre.ui.EnjoyTheme

class LimitlessActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                LimitlessAddonScreen(
                    onBack = { finish() }
                )
            }
        }
    }
}
