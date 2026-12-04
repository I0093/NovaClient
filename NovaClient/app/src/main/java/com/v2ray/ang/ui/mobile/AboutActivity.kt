package com.v2ray.ang.ui.mobile

import android.os.Bundle
import android.webkit.WebView
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.SettingsMenuItem
import com.v2ray.ang.ui.mobile.compose.VersionInfoBlock
import com.v2ray.ang.vm.AboutViewModel

class AboutActivity : BaseComponentActivity() {

    private val viewModel: AboutViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        AboutScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
        )
    }
}

@Composable
fun AboutScreen(
    viewModel: AboutViewModel,
    onBackClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onTranslatorsClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val colors = NovaTheme.colors
    var showOssDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.title_about),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            SettingsMenuItem(
                icon = painterResource(R.drawable.license_24px),
                title = stringResource(R.string.title_oss_license),
                onClick = { showOssDialog = true }
            )
            SettingsMenuItem(
                icon = painterResource(R.drawable.ic_feedback_24dp),
                title = stringResource(R.string.title_pref_feedback),
                onClick = { viewModel.openIssuesUrl(context) }
            )
            SettingsMenuItem(
                icon = painterResource(R.drawable.ic_privacy_24dp),
                title = stringResource(R.string.title_privacy_policy),
                onClick = { viewModel.openPrivacyPolicyUrl(context) }
            )
            VersionInfoBlock(
                versionText = viewModel.versionText,
            )
            NavigationBarsSpacer()
        }
    }

    if (showOssDialog) {
        val dialogShape = RoundedCornerShape(26.dp)
        val aetherUrl = AppConfig.AETHER_URL
        Dialog(onDismissRequest = { showOssDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = dialogShape,
                        ambientColor = colors.cardShadow,
                        spotColor = colors.cardShadow,
                    ),
                shape = dialogShape,
                color = colors.cardElevated,
                border = BorderStroke(1.dp, colors.cardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    val dialogTitle = stringResource(R.string.title_oss_license)
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NovaTheme.fontFamilyFor(dialogTitle),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.chipSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val gplTitle = stringResource(R.string.nova_license_gpl3_title)
                            val gplSummary = stringResource(R.string.nova_license_gpl3_summary)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.openSourceCodeUrl(context) }
                                    .padding(vertical = 2.dp),
                            ) {
                                Text(
                                    text = gplTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = NovaTheme.fontFamilyFor(gplTitle),
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = gplSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.fontFamilyFor(gplSummary),
                                        color = colors.textSecondary,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = AppConfig.APP_URL,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.numericFontFamily,
                                        fontSize = 11.sp,
                                        color = colors.downloadBlue,
                                    ),
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                thickness = 0.75.dp,
                                color = colors.hairline,
                            )
                            val aetherTitle = stringResource(R.string.title_aether_core)
                            val aetherSummary = stringResource(R.string.summary_aether_core)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.openAetherCoreUrl(context) }
                                    .padding(vertical = 2.dp),
                            ) {
                                Text(
                                    text = aetherTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = NovaTheme.fontFamilyFor(aetherTitle),
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = aetherSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.fontFamilyFor(aetherSummary),
                                        color = colors.textSecondary,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = aetherUrl,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.numericFontFamily,
                                        fontSize = 11.sp,
                                        color = colors.downloadBlue,
                                    ),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                loadUrl("file:///android_asset/open_source_licenses.html")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 340.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showOssDialog = false }) {
                            Text(
                                text = stringResource(R.string.action_ok),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
