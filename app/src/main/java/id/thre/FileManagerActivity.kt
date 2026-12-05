/*
 *  NextTerm - Standalone File Manager Activity
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.thre.term.FM_MODE_FULL
import id.thre.term.NTermScreenStandalone
import id.thre.ui.EnjoyTheme

class FileManagerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                NTermScreenStandalone(
                    initialFmMode = FM_MODE_FULL,
                    onBack = { finish() }
                )
            }
        }
    }
}
