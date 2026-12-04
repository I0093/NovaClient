package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.compose.NovaTheme

enum class NovaMainTab(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
    val iconSize: Dp,
) {
    HOME(R.drawable.ic_home_nova, R.string.nav_home, 22.dp),
    CONFIGS(R.drawable.ic_configs_nova, R.string.nav_configs, 22.dp),
    SETTINGS(R.drawable.ic_settings_nova, R.string.nav_settings, 22.dp),
}

@Composable
fun NovaBottomBar(
    selectedTab: NovaMainTab,
    onSelectTab: (NovaMainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    val containerShape = RoundedCornerShape(30.dp)
    val shadowColor = colors.cardShadow.copy(alpha = if (colors.isDark) 0.55f else 0.22f)
    var visualSelectedTab by remember { mutableStateOf(selectedTab) }
    LaunchedEffect(selectedTab) {
        visualSelectedTab = selectedTab
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = containerShape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                ),
            shape = containerShape,
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NovaMainTab.entries.forEach { tab ->
                    val selected = tab == visualSelectedTab
                    val tint = if (selected) colors.navActiveContent else colors.textSecondary
                    val pillColor = if (selected) colors.navActivePill else Color.Transparent
                    val pillShape = RoundedCornerShape(28.dp)
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed = interactionSource.collectIsPressedAsState().value
                    val pressTint = if (pressed && !selected) colors.textSecondary.copy(alpha = 0.06f) else Color.Transparent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    visualSelectedTab = tab
                                    onSelectTab(tab)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .clip(pillShape)
                                .background(pillColor)
                                .background(pressTint)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = tint,
                                    modifier = Modifier.size(tab.iconSize),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(tab.labelRes),
                                    color = tint,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = NovaTheme.uiFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
