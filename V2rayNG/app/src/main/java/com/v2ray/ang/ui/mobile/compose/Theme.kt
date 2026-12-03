package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Typography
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val ManropeFontFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun buildNovaTypography(fontFamily: FontFamily): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

internal fun formatOptionDisplayLabel(label: String): String {
    if (label.isEmpty()) return label
    val first = label[0]
    if (first !in 'a'..'z') return label
    if (label.contains("://") || label.contains('/')) return label
    if (!label.contains(' ') && label.contains('.')) return label
    return first.uppercaseChar() + label.substring(1)
}

internal fun containsPersianOrArabic(text: String): Boolean {
    for (ch in text) {
        val code = ch.code
        if (
            code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x08A0..0x08FF ||
            code in 0xFB50..0xFDFF ||
            code in 0xFE70..0xFEFF
        ) {
            return true
        }
    }
    return false
}

private val NUMERIC_WITH_UNIT_REGEX = Regex(
    """^[+-]?\d+(?:\.\d+)?(?:(?:ns|us|µs|ms|s|m|h|d|w|b|kb|mb|gb|tb|kib|mib|gib|bps|kbps|mbps|gbps|k|x|%)+)?$""",
    RegexOption.IGNORE_CASE,
)
private val COMPOUND_DURATION_REGEX = Regex(
    """^(?:\d+(?:\.\d+)?(?:ns|us|µs|ms|s|m|h|d))+$""",
    RegexOption.IGNORE_CASE,
)
private val STANDALONE_UNIT_REGEX = Regex(
    """^(?:ns|us|µs|ms|s|m|h|d|w|b|kb|mb|gb|tb|kib|mib|gib|bps|kbps|mbps|gbps|x|%)$""",
    RegexOption.IGNORE_CASE,
)
private val IPV4_OR_RANGE_REGEX = Regex(
    """^\d{1,3}(?:\.(?:\d{1,3}|[xX])){2,3}(?:/\d{1,2})?(?::\d{1,5})?$"""
)
private val WHITESPACE_REGEX = Regex("""\s+""")

private fun isSingleNumericToken(token: String): Boolean {
    if (token.isEmpty()) return false
    return NUMERIC_WITH_UNIT_REGEX.matches(token) || COMPOUND_DURATION_REGEX.matches(token)
}

private fun isNumericPart(part: String): Boolean {
    if (IPV4_OR_RANGE_REGEX.matches(part)) return true
    if (isSingleNumericToken(part)) return true
    val dashIndex = part.indexOf('-', startIndex = 1)
    if (dashIndex > 0 && dashIndex < part.lastIndex && part.indexOf('-', startIndex = dashIndex + 1) == -1) {
        val left = part.substring(0, dashIndex).trim()
        val right = part.substring(dashIndex + 1).trim()
        if (isSingleNumericToken(left) && isSingleNumericToken(right)) {
            return true
        }
    }
    val words = part.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
    if (words.size >= 2) {
        var index = 0
        while (index < words.size) {
            val current = words[index]
            val next = words.getOrNull(index + 1)
            if (isSingleNumericToken(current) && next != null && STANDALONE_UNIT_REGEX.matches(next)) {
                index += 2
            } else if (isSingleNumericToken(current)) {
                index += 1
            } else {
                return false
            }
        }
        return true
    }
    return false
}

internal fun isNumericOrIpText(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty() || containsPersianOrArabic(trimmed) || trimmed.contains("://")) {
        return false
    }
    if (trimmed.count { it == ':' } >= 2) {
        val hasDigit = trimmed.any { it in '0'..'9' }
        val validIpv6 = trimmed.all {
            it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' ||
                it == ':' || it == '.' || it == '/' || it == '[' || it == ']' || it == ',' || it == ' '
        }
        if (hasDigit && validIpv6) return true
    }
    val parts = trimmed.split(',').map { it.trim() }
    if (parts.dropLast(1).any { it.isEmpty() }) return false
    val nonEmpty = parts.filter { it.isNotEmpty() }
    return nonEmpty.isNotEmpty() && nonEmpty.all(::isNumericPart)
}

@Immutable
data class NovaColorPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardTranslucent: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val hairline: Color,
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
    val pingFairOrange: Color,
    val connectedGreen: Color,
)

private val NovaLightPalette = NovaColorPalette(
    isDark = false,
    background = Color(0xFFF4F7FF),
    card = Color(0xF5FFFFFF),
    cardTranslucent = Color(0xECFFFFFF),
    cardElevated = Color(0xFCFFFFFF),
    cardBorder = Color(0xFFDDE5F2),
    cardShadow = Color(0xFF475569),
    hairline = Color(0x160F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    lime = Color(0xFFC8F73C),
    limePressed = Color(0xFFB5E628),
    onLime = Color(0xFF0F172A),
    navActivePill = Color(0xFFE1FBAB),
    navActiveContent = Color(0xFF17243A),
    selectedCardSurface = Color(0xFFF6FDE5),
    selectedCardBorder = Color(0xFF9EDB14),
    downloadBlue = Color(0xFF3B82F6),
    downloadBadgeBg = Color(0xFFE8F1FF),
    uploadGreen = Color(0xFF22C55E),
    uploadBadgeBg = Color(0xFFE6FAEE),
    wavePrimary = Color(0xFFC8F73C).copy(alpha = 0.28f),
    waveSecondary = Color(0xFF22C55E).copy(alpha = 0.14f),
    chipSurface = Color(0xFFF0F4FA),
    disconnectedButton = Color(0xFFFFFFFF),
    connectingButton = Color(0xFFFFFFFF),
    disconnectingButton = Color(0xFFF1F5F9),
    onNeutralButton = Color(0xFF0F172A),
    accentChipBg = Color(0xFFEDF2FA),
    accentChipFg = Color(0xFF1E293B),
    errorRed = Color(0xFFDC2626),
    connectingAmber = Color(0xFFD97706),
    pingFairOrange = Color(0xFFF28C28),
    connectedGreen = Color(0xFF16A34A),
)

private val NovaDarkPalette = NovaColorPalette(
    isDark = true,
    background = Color(0xFF0F172A),
    card = Color(0xEB162033),
    cardTranslucent = Color(0xDE162033),
    cardElevated = Color(0xF71A263D),
    cardBorder = Color(0xFF2B3A54),
    cardShadow = Color(0xFF020617),
    hairline = Color(0x1EFFFFFF),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    lime = Color(0xFFC8F73C),
    limePressed = Color(0xFFB5E628),
    onLime = Color(0xFF0F172A),
    navActivePill = Color(0xFFC8F73C),
    navActiveContent = Color(0xFF17243A),
    selectedCardSurface = Color(0xFF1B2B22),
    selectedCardBorder = Color(0xFFC8F73C),
    downloadBlue = Color(0xFF3B82F6),
    downloadBadgeBg = Color(0xFF1B3256),
    uploadGreen = Color(0xFF22C55E),
    uploadBadgeBg = Color(0xFF15382B),
    wavePrimary = Color(0xFFC8F73C).copy(alpha = 0.18f),
    waveSecondary = Color(0xFF22C55E).copy(alpha = 0.16f),
    chipSurface = Color(0xFF1E293B),
    disconnectedButton = Color(0xF71A263D),
    connectingButton = Color(0xF71A263D),
    disconnectingButton = Color(0xFF1E293B),
    onNeutralButton = Color(0xFFF1F5F9),
    accentChipBg = Color(0xFF23304A),
    accentChipFg = Color(0xFFE2E8F0),
    errorRed = Color(0xFFF87171),
    connectingAmber = Color(0xFFFBBF24),
    pingFairOrange = Color(0xFFFDBA74),
    connectedGreen = Color(0xFF4ADE80),
)

val LocalNovaColors = staticCompositionLocalOf { NovaLightPalette }
val LocalPersianLocale = compositionLocalOf { false }

val NovaFieldShape = RoundedCornerShape(18.dp)
val NovaCardItemShape = RoundedCornerShape(18.dp)
val NovaDropdownMenuShape = RoundedCornerShape(18.dp)

@Composable
fun novaSwitchColors(): SwitchColors {
    val colors = NovaTheme.colors
    return SwitchDefaults.colors(
        checkedThumbColor = colors.onLime,
        checkedTrackColor = colors.lime,
        checkedBorderColor = colors.selectedCardBorder,
        uncheckedThumbColor = colors.textSecondary,
        uncheckedTrackColor = colors.chipSurface,
        uncheckedBorderColor = colors.cardBorder,
    )
}

@Composable
fun novaOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    cursorColor = MaterialTheme.colorScheme.secondary,
    selectionColors = TextSelectionColors(
        handleColor = MaterialTheme.colorScheme.secondary,
        backgroundColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
    )
)

object NovaTheme {
    val colors: NovaColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNovaColors.current

    val numericFontFamily: FontFamily
        get() = InterFontFamily

    val uiFontFamily: FontFamily
        @Composable
        @ReadOnlyComposable
        get() = if (LocalPersianLocale.current) VazirmatnFontFamily else ManropeFontFamily

    @Composable
    @ReadOnlyComposable
    fun fontFamilyFor(text: String): FontFamily =
        if (LocalPersianLocale.current || containsPersianOrArabic(text)) {
            VazirmatnFontFamily
        } else {
            ManropeFontFamily
        }

    @Composable
    fun fieldTextStyle(
        value: String,
        keyboardType: KeyboardType = KeyboardType.Text,
    ): TextStyle {
        val hasPersian = containsPersianOrArabic(value)
        val isNumeric = !hasPersian && (
            keyboardType == KeyboardType.Number ||
                keyboardType == KeyboardType.Decimal ||
                keyboardType == KeyboardType.Phone ||
                isNumericOrIpText(value)
            )
        val fontFamily = when {
            hasPersian -> VazirmatnFontFamily
            isNumeric -> InterFontFamily
            value.isEmpty() && LocalPersianLocale.current -> VazirmatnFontFamily
            else -> ManropeFontFamily
        }
        return MaterialTheme.typography.bodyLarge.copy(
            fontFamily = fontFamily,
            fontWeight = if (isNumeric) FontWeight.SemiBold else FontWeight.Normal,
            textDirection = TextDirection.Content,
        )
    }

    @Composable
    @ReadOnlyComposable
    fun optionTextStyle(
        text: String,
        selected: Boolean,
        baseStyle: TextStyle = MaterialTheme.typography.bodyMedium,
        color: Color = colors.textPrimary,
    ): TextStyle {
        val hasPersian = containsPersianOrArabic(text)
        val isNumeric = !hasPersian && isNumericOrIpText(text)
        // Inter has only SemiBold/Bold assets, so unselected numeric options use Manrope Regular.
        val fontFamily = if (isNumeric && selected) InterFontFamily else fontFamilyFor(text)
        val fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        return baseStyle.copy(
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            color = color,
            textDirection = TextDirection.Content,
        )
    }

    @Composable
    @ReadOnlyComposable
    fun displayedValueStyle(
        text: String,
        isSelectedValue: Boolean,
        baseStyle: TextStyle = MaterialTheme.typography.bodySmall,
        color: Color = colors.textSecondary,
    ): TextStyle = optionTextStyle(
        text = text,
        selected = isSelectedValue,
        baseStyle = baseStyle,
        color = color,
    )

    @Composable
    @ReadOnlyComposable
    fun fieldLabelStyle(label: String): TextStyle = MaterialTheme.typography.bodySmall.copy(
        fontFamily = fontFamilyFor(label),
        fontWeight = FontWeight.SemiBold,
        textDirection = TextDirection.Content,
    )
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
    surface = Color(0xFFFFFFFF),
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
    surface = Color(0xFF162033),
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
    val locale = LocalConfiguration.current.locales.get(0)
    val isPersianLocale = remember(locale) {
        val lang = locale?.language?.lowercase().orEmpty()
        lang == "fa" || lang == "bqi"
    }
    val typography = remember(isPersianLocale) {
        buildNovaTypography(if (isPersianLocale) VazirmatnFontFamily else ManropeFontFamily)
    }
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
        LocalPersianLocale provides isPersianLocale,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
