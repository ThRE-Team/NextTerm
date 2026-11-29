package id.thre.apps.backup

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.thre.apps.ui.*

@Composable
fun NextBackupScreenStandalone(onBack: (() -> Unit)? = null) {
    NextBackgroundBox {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                NextSimpleTopBar(
                    title = "NextBackup",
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
                                imageVector = Icons.Filled.Backup,
                                contentDescription = null,
                                tint = ThreAccentBlue
                            )
                            Text(
                                text = "NextBackup Workspace Ready",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ThreTextPrimary
                            )
                        }
                        Text(
                            text = "Slot ini siap diisi dengan NextBackup.kt, AppModel.java, dan BackupEngine.java untuk backup & restore APK + Data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ThreTextSecondary
                        )
                    }
                }
            }
        }
    }
}
