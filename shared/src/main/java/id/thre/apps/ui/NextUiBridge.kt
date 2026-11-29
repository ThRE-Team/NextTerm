package id.thre.apps.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Palet Warna Inti ThRE / NextTerm
val ThreBgDark = Color(0xFF0E1116)
val ThreCardDark = Color(0xFF161B22)
val ThreCardBorder = Color(0xFF2A313C)
val ThreAccentBlue = Color(0xFF3B82F6)
val ThreAccentMint = Color(0xFF4CE0B3)
val ThreAccentRed = Color(0xFFEF4444)
val ThreAccentOrange = Color(0xFFFB923C)
val ThreTextPrimary = Color(0xFFE6EDF7)
val ThreTextSecondary = Color(0xFF94A3B8)

data class NextBgConfig(
    val hasCustomBg: Boolean = false,
    val surfaceOpacity: Float = 1f
)

@Composable
fun rememberNextBorder(): BorderStroke {
    return BorderStroke(1.dp, ThreCardBorder)
}

@Composable
fun NextBackgroundBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(NextBgConfig) -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B0E14),
                        Color(0xFF121721),
                        Color(0xFF0E1116)
                    )
                )
            )
    ) {
        content(NextBgConfig(hasCustomBg = false, surfaceOpacity = 1f))
    }
}

@Composable
fun NextCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    border: BorderStroke? = rememberNextBorder(),
    containerColor: Color = ThreCardDark,
    contentColor: Color = ThreTextPrimary,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = border,
            modifier = modifier
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = border,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSimpleTopBar(
    title: String,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Surface(
                shape = CircleShape,
                color = ThreCardDark,
                border = pillBorder
            ) {
                Text(
                    text = title,
                    color = ThreTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ThreTextPrimary
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = ThreTextPrimary
        )
    )
}
