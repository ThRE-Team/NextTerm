package id.thre.apps

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.thre.apps.backup.NextBackupScreenStandalone
import id.thre.apps.term.NextTermScreenStandalone
import id.thre.apps.ui.*

private enum class ActiveScreen {
    HOME,
    NEXT_TERM,
    NEXT_BACKUP
}

private data class ThreAppItem(
    val id: ActiveScreen,
    val title: String,
    val subtitle: String,
    val tag: String,
    val accentColor: Color,
    val icon: ImageVector,
    val isReady: Boolean = true
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThreAppsTheme {
                ThreRootRouter()
            }
        }
    }
}

@Composable
private fun ThreRootRouter() {
    val initialScreen = when (BuildConfig.APP_MODE) {
        "TERM_ONLY" -> ActiveScreen.NEXT_TERM
        "BACKUP_ONLY" -> ActiveScreen.NEXT_BACKUP
        else -> ActiveScreen.HOME
    }

    var currentScreen by remember { mutableStateOf(initialScreen) }
    val isSingleAppMode = BuildConfig.APP_MODE != "ALL"

    BackHandler(enabled = !isSingleAppMode && currentScreen != ActiveScreen.HOME) {
        currentScreen = ActiveScreen.HOME
    }

    when (currentScreen) {
        ActiveScreen.NEXT_TERM -> NextTermScreenStandalone(
            onBack = if (isSingleAppMode) null else {
                { currentScreen = ActiveScreen.HOME }
            }
        )
        ActiveScreen.NEXT_BACKUP -> NextBackupScreenStandalone(
            onBack = if (isSingleAppMode) null else {
                { currentScreen = ActiveScreen.HOME }
            }
        )
        ActiveScreen.HOME -> ThreLauncherHome(
            onOpenApp = { target -> currentScreen = target }
        )
    }
}

@Composable
private fun ThreLauncherHome(onOpenApp: (ActiveScreen) -> Unit) {
    val appModules = remember {
        listOf(
            ThreAppItem(
                id = ActiveScreen.NEXT_TERM,
                title = "NextTerm",
                subtitle = "Root Terminal, Split File Manager, Partition Flasher & Universal APK Installer",
                tag = "ACTIVE MODULE",
                accentColor = ThreAccentMint,
                icon = Icons.Filled.Terminal,
                isReady = true
            ),
            ThreAppItem(
                id = ActiveScreen.NEXT_BACKUP,
                title = "NextBackup",
                subtitle = "App APK, Split, OBB & Root Data Backup / Restore Engine",
                tag = "ACTIVE MODULE",
                accentColor = ThreAccentBlue,
                icon = Icons.Filled.Backup,
                isReady = true
            ),
            ThreAppItem(
                id = ActiveScreen.HOME,
                title = "Next Module (Upcoming)",
                subtitle = "Slot ekspansi untuk aplikasi / utilitas root berikutnya",
                tag = "COMING SOON",
                accentColor = ThreAccentOrange,
                icon = Icons.Filled.AddCircleOutline,
                isReady = false
            )
        )
    }

    NextBackgroundBox {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextSimpleTopBar(title = "ThRE Apps")
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Workspace Suite",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ThreTextPrimary
                        )
                        Text(
                            text = "Pilih modul aplikasi yang ingin dijalankan atau dikembangkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ThreTextSecondary
                        )
                    }
                }

                items(appModules) { item ->
                    NextCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = if (item.isReady) {
                            { onOpenApp(item.id) }
                        } else null
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(item.accentColor.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ThreTextPrimary
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = item.accentColor.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = item.tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = item.accentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ThreTextSecondary
                                )
                            }

                            if (item.isReady) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = ThreTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
