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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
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

object NovaColors {
    val BrandOrange = Color(0xFFF47721)
    val SecondaryOrange = Color(0xFFFF9B36)
    val DownloadBlue = Color(0xFF2196F3)
    val UploadGreen = Color(0xFF20B879)
    val ConnectedGreen = Color(0xFF16A36A)
    val ConnectButtonGreen = Color(0xFF159B60)
    val ConnectingAmber = Color(0xFFD99A28)
    val DisconnectingGray = Color(0xFF697386)
    val ErrorRed = Color(0xFFE5484D)

    val Background = Color(0xFFF3F5FC)
    val Card = Color(0xFFFFFFFF)
    val CardTranslucent = Color(0xF5FFFFFF)
    val CardBorder = Color(0xFFE6EAF4)
    val NavyText = Color(0xFF17213B)
    val MutedText = Color(0xFF697386)

    val PeachSurface = Color(0xFFFFEFE3)
    val PeachChip = Color(0xFFFFE5D0)
    val BlueSurface = Color(0xFFE8F4FD)
    val GreenSurface = Color(0xFFE7F7F0)
    val AmberSurface = Color(0xFFFCF3E1)
    val RedSurface = Color(0xFFFDECEC)
    val GraySurface = Color(0xFFEEF1F7)
}

private val LightColor = lightColorScheme(
    primary = NovaColors.BrandOrange,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = NovaColors.PeachSurface,
    onPrimaryContainer = Color(0xFF3E1800),
    secondary = NovaColors.SecondaryOrange,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = NovaColors.PeachChip,
    onSecondaryContainer = Color(0xFF3E1800),
    tertiary = NovaColors.ConnectedGreen,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = NovaColors.GreenSurface,
    onTertiaryContainer = Color(0xFF002114),
    error = NovaColors.ErrorRed,
    errorContainer = NovaColors.RedSurface,
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF410002),
    background = NovaColors.Background,
    onBackground = NovaColors.NavyText,
    surface = NovaColors.Card,
    onSurface = NovaColors.NavyText,
    surfaceVariant = Color(0xFFEAEEF8),
    onSurfaceVariant = NovaColors.MutedText,
    outline = Color(0xFF9AA3B5),
    outlineVariant = NovaColors.CardBorder,
    inverseSurface = Color(0xFF1E263D),
    inverseOnSurface = Color(0xFFF4F6FB),
    inversePrimary = NovaColors.SecondaryOrange,
    scrim = Color(0xFF000000),
    surfaceTint = NovaColors.BrandOrange,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFE),
    surfaceContainer = Color(0xFFF3F5FC),
    surfaceContainerHigh = Color(0xFFEDF0F9),
    surfaceContainerHighest = Color(0xFFE4E8F4),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFFC0C0C0), // Silver Gray
    onPrimary = Color(0xFF303030), // Dark Gray
    primaryContainer = Color(0xFF474747), // Gray
    onPrimaryContainer = Color(0xFFE0E0E0), // Light Gray
    secondary = Color(0xFFf97910), // Orange
    onSecondary = Color(0xFF4E2600), // Dark Brown
    secondaryContainer = Color(0xFF6F3800), // Brown
    onSecondaryContainer = Color(0xFFFFE8D6), // Pale Orange
    tertiary = Color(0xFF83D6B5), // Mint Green
    onTertiary = Color(0xFF00382E), // Dark Teal
    tertiaryContainer = Color(0xFF005143), // Teal
    onTertiaryContainer = Color(0xFFA0F2D0), // Light Green
    error = Color(0xFFFFB4AB), // Light Red
    errorContainer = Color(0xFF93000A), // Dark Red
    onError = Color(0xFF690005), // Deep Red
    onErrorContainer = Color(0xFFFFDAD6), // Light Red
    background = Color(0xFF1C1B1F), // Near Black
    onBackground = Color(0xFFE6E1E5), // Light Gray
    surface = Color(0xFF1C1B1F), // Near Black
    onSurface = Color(0xFFE6E1E5), // Light Gray
    surfaceVariant = Color(0xFF49454F), // Dark Gray
    onSurfaceVariant = Color(0xFFCAC4D0), // Light Gray
    outline = Color(0xFF938F99), // Grayish Purple
    outlineVariant = Color(0xFF49454F), // Dark Gray
    inverseSurface = Color(0xFFE6E1E5), // Light Gray
    inverseOnSurface = Color(0xFF1C1B1F), // Near Black
    inversePrimary = Color(0xFF000000), // Black
    scrim = Color(0xFF000000), // Black
    surfaceTint = Color(0xFFC0C0C0), // Silver Gray
    surfaceContainerLowest = Color(0xFF0F0F12), // Near Black
    surfaceContainerLow = Color(0xFF1A191D), // Dark Gray
    surfaceContainer = Color(0xFF1E1D21), // Dark Gray
    surfaceContainerHigh = Color(0xFF282729), // Dark Gray
    surfaceContainerHighest = Color(0xFF333234), // Dark Gray
)

// Semantic Colors
val colorPing = NovaColors.ConnectedGreen
val colorPingRed = NovaColors.ErrorRed
val colorConfigType = NovaColors.BrandOrange
val colorFabActive = NovaColors.BrandOrange
val colorFabInactiveLight = NovaColors.DisconnectingGray
val colorFabInactiveDark = Color(0xFF646464)
val dividerColorLight = NovaColors.CardBorder
val dividerColorDark = Color(0xFF424242)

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
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Phase 1 uses the Soft Orange light theme exclusively; dark & system modes arrive in Phase 4.
    val colorScheme = LightColor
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
