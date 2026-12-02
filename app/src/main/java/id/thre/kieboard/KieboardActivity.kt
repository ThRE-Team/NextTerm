/*
 * Kieboard - IME Settings Entry Activity
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.thre.ui.EnjoyTheme

class KieboardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                KieboardScreen(
                    onBack = { finish() }
                )
            }
        }
    }
}
