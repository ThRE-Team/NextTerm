package id.thre.apps.term

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.thre.apps.ui.*

@Composable
fun NextTermScreenStandalone(onBack: (() -> Unit)? = null) {
    NextBackgroundBox {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                NextSimpleTopBar(
                    title = "NextTerm",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NextCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = ThreAccentMint
                            )
                            Text(
                                text = "NextTerm Workspace Ready",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ThreTextPrimary
                            )
                        }
                        Text(
                            text = "┌──(thre_device)—[/sdcard]\n└─# _",
                            fontFamily = FontFamily.Monospace,
                            color = ThreAccentMint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Slot ini siap diisi dengan file asli NextTermModels.kt, NextTermBackend.kt, NextTermDialogs.kt, NextTermFileManager.kt, dan NextTermScreen.kt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ThreTextSecondary
                        )
                    }
                }
            }
        }
    }
}
