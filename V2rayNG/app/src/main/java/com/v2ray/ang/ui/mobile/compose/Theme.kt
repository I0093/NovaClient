package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class NovaColorPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardTranslucent: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val lime: Color,
    val limePressed: Color,
    val onLime: Color,
    val navActivePill: Color,
    val navActiveContent: Color,
    val selectedCardSurface: Color,
    val selectedCardBorder: Color,
    val downloadBlue: Color,
    val downloadBadgeBg: Color,
    val uploadGreen: Color,
    val uploadBadgeBg: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val chipSurface: Color,
    val disconnectedButton: Color,
    val connectingButton: Color,
    val disconnectingButton: Color,
    val onNeutralButton: Color,
    val accentChipBg: Color,
    val accentChipFg: Color,
    val errorRed: Color,
    val connectingAmber: Color,
    val connectedGreen: Color,
)

private val NovaLightPalette = NovaColorPalette(
    isDark = false,
    background = Color(0xFFF4F7FF),
    card = Color(0xFFFFFFFF),
    cardTranslucent = Color(0xF5FFFFFF),
    cardElevated = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE2E8F0),
    cardShadow = Color(0xFF64748B),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    lime = Color(0xFFC8F73C),
    limePressed = Color(0xFFB5E628),
    onLime = Color(0xFF0F172A),
    navActivePill = Color(0xFFE7FBAD),
    navActiveContent = Color(0xFF0F172A),
    selectedCardSurface = Color(0xFFF6FDE5),
    selectedCardBorder = Color(0xFF9EDB14),
    downloadBlue = Color(0xFF3B82F6),
    downloadBadgeBg = Color(0xFFEBF3FF),
    uploadGreen = Color(0xFF22C55E),
    uploadBadgeBg = Color(0xFFEAFBF0),
    wavePrimary = Color(0xFFC8F73C).copy(alpha = 0.28f),
    waveSecondary = Color(0xFF22C55E).copy(alpha = 0.14f),
    chipSurface = Color(0xFFF1F5F9),
    disconnectedButton = Color(0xFFE6E3DD),
    connectingButton = Color(0xFFFEF08A),
    disconnectingButton = Color(0xFFE2E8F0),
    onNeutralButton = Color(0xFF0F172A),
    accentChipBg = Color(0xFFEEF2FF),
    accentChipFg = Color(0xFF1E293B),
    errorRed = Color(0xFFDC2626),
    connectingAmber = Color(0xFFD97706),
    connectedGreen = Color(0xFF16A34A),
)

private val NovaDarkPalette = NovaColorPalette(
    isDark = true,
    background = Color(0xFF0F172A),
    card = Color(0xFF162033),
    cardTranslucent = Color(0xEB162033),
    cardElevated = Color(0xFF1A263D),
    cardBorder = Color(0xFF28354D),
    cardShadow = Color(0xFF020617),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    lime = Color(0xFFC8F73C),
    limePressed = Color(0xFFB5E628),
    onLime = Color(0xFF0F172A),
    navActivePill = Color(0xFF273920),
    navActiveContent = Color(0xFFC8F73C),
    selectedCardSurface = Color(0xFF1B2B22),
    selectedCardBorder = Color(0xFFC8F73C),
    downloadBlue = Color(0xFF3B82F6),
    downloadBadgeBg = Color(0xFF1B3256),
    uploadGreen = Color(0xFF22C55E),
    uploadBadgeBg = Color(0xFF15382B),
    wavePrimary = Color(0xFFC8F73C).copy(alpha = 0.18f),
    waveSecondary = Color(0xFF22C55E).copy(alpha = 0.16f),
    chipSurface = Color(0xFF1E293B),
    disconnectedButton = Color(0xFFD6D3CE),
    connectingButton = Color(0xFFFDE047),
    disconnectingButton = Color(0xFFCBD5E1),
    onNeutralButton = Color(0xFF0F172A),
    accentChipBg = Color(0xFF23304A),
    accentChipFg = Color(0xFFE2E8F0),
    errorRed = Color(0xFFF87171),
    connectingAmber = Color(0xFFFBBF24),
    connectedGreen = Color(0xFF4ADE80),
)

val LocalNovaColors = staticCompositionLocalOf { NovaLightPalette }

object NovaTheme {
    val colors: NovaColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNovaColors.current
}

private val LightColor = lightColorScheme(
    primary = Color(0xFF1E293B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7FBAD),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF3B82F6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBF3FF),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEAFBF0),
    onTertiaryContainer = Color(0xFF052E16),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF450A0A),
    background = NovaLightPalette.background,
    onBackground = NovaLightPalette.textPrimary,
    surface = NovaLightPalette.card,
    onSurface = NovaLightPalette.textPrimary,
    surfaceVariant = Color(0xFFEAF0FA),
    onSurfaceVariant = NovaLightPalette.textSecondary,
    outline = Color(0xFF94A3B8),
    outlineVariant = NovaLightPalette.cardBorder,
    inverseSurface = Color(0xFF1E293B),
    inverseOnSurface = Color(0xFFF8FAFC),
    inversePrimary = Color(0xFFC8F73C),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF1E293B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = Color(0xFFF4F7FF),
    surfaceContainerHigh = Color(0xFFEDF2FC),
    surfaceContainerHighest = Color(0xFFE2E8F0),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFFC8F73C),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF273920),
    onPrimaryContainer = Color(0xFFC8F73C),
    secondary = Color(0xFFA3E635),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFF1F5F9),
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF15382B),
    onTertiaryContainer = Color(0xFFBBF7D0),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onError = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFEE2E2),
    background = NovaDarkPalette.background,
    onBackground = NovaDarkPalette.textPrimary,
    surface = NovaDarkPalette.card,
    onSurface = NovaDarkPalette.textPrimary,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = NovaDarkPalette.textSecondary,
    outline = Color(0xFF475569),
    outlineVariant = NovaDarkPalette.cardBorder,
    inverseSurface = Color(0xFFF1F5F9),
    inverseOnSurface = Color(0xFF0F172A),
    inversePrimary = Color(0xFF1E293B),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFFC8F73C),
    surfaceContainerLowest = Color(0xFF0B1120),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF162033),
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF28354D),
)

// Semantic Colors
val colorPing = Color(0xFF22C55E)
val colorPingRed = Color(0xFFEF4444)
val colorConfigType = Color(0xFF3B82F6)
val colorFabActive = Color(0xFFC8F73C)
val colorFabInactiveLight = Color(0xFF64748B)
val colorFabInactiveDark = Color(0xFF94A3B8)
val dividerColorLight = NovaLightPalette.cardBorder
val dividerColorDark = NovaDarkPalette.cardBorder

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, true)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, true)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    // Nova Client always uses the fixed Nova palette; dynamic-color setting never recolors the app.
    val colorScheme = if (darkTheme) DarkColor else LightColor
    val novaPalette = if (darkTheme) NovaDarkPalette else NovaLightPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalNovaColors provides novaPalette,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
