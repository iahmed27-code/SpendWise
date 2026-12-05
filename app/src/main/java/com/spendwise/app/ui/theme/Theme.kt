package com.spendwise.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.spendwise.app.util.BudgetStatus
import com.spendwise.app.util.PreferenceManager

val AcidLime = Color(0xFFD2F865)
val HeroBlack = Color(0xFF111214)
val EmeraldAccent = Color(0xFF10B981)
val LavenderAccent = Color(0xFF7C6FF6)
val LavenderSoft = Color(0xFFE4E1FD)
val AmberAccent = Color(0xFFF59E0B)
val SkyAccent = Color(0xFF38BDF8)

private val LightColorScheme = lightColorScheme(
    primary = HeroBlack,
    onPrimary = Color.White,
    primaryContainer = AcidLime,
    onPrimaryContainer = HeroBlack,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAFBF3),
    onSecondaryContainer = Color(0xFF064E3B),
    background = Color(0xFFF5F5F3),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0EE),
    outlineVariant = Color(0xFFEAEAE6),
    onBackground = Color(0xFF111214),
    onSurface = Color(0xFF111214),
    onSurfaceVariant = Color(0xFF71717A)
)

private val DarkColorScheme = darkColorScheme(
    primary = AcidLime,
    onPrimary = HeroBlack,
    primaryContainer = Color(0xFF23262E),
    onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF0B0C0E),
    surface = Color(0xFF16181D),
    surfaceVariant = Color(0xFF20232B),
    outlineVariant = Color(0xFF262A34),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

val StatusOkColor = Color(0xFF10B981)
val StatusNearLimitColor = Color(0xFFF59E0B)
val StatusExceededColor = Color(0xFFEF4444)

fun budgetStatusColor(status: BudgetStatus): Color {
    return when (status) {
        BudgetStatus.OK -> StatusOkColor
        BudgetStatus.NEAR_LIMIT -> StatusNearLimitColor
        BudgetStatus.EXCEEDED -> StatusExceededColor
    }
}

@Composable
fun budgetStatusBgColor(status: BudgetStatus): Color {
    val isDark by PreferenceManager.darkModeFlow.collectAsState()
    return when (status) {
        BudgetStatus.OK -> if (isDark) StatusOkColor.copy(alpha = 0.18f) else Color(0xFFEAFBF3)
        BudgetStatus.NEAR_LIMIT -> AcidLime
        BudgetStatus.EXCEEDED -> if (isDark) StatusExceededColor.copy(alpha = 0.22f) else Color(0xFFFEE2E2)
    }
}

@Composable
fun budgetStatusTextColor(status: BudgetStatus): Color {
    return when (status) {
        BudgetStatus.OK -> StatusOkColor
        BudgetStatus.NEAR_LIMIT -> HeroBlack
        BudgetStatus.EXCEEDED -> StatusExceededColor
    }
}

fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.fadeSlideIn(delayMillis: Int = 0): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, delayMillis = delayMillis, easing = FastOutSlowInEasing),
        label = "enter_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = tween(durationMillis = 420, delayMillis = delayMillis, easing = FastOutSlowInEasing),
        label = "enter_offset"
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

private val SpendWiseTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun SpendWiseTheme(content: @Composable () -> Unit) {
    val isDark by PreferenceManager.darkModeFlow.collectAsState()
    MaterialTheme(
        colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
        typography = SpendWiseTypography,
        content = content
    )
}
