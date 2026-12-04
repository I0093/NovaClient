package com.v2ray.ang.ui.mobile.base

import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import com.v2ray.ang.R
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.ui.mobile.compose.AppTheme

abstract class BaseComponentActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLocaleManager.onActivityCreated(this)
        applyRecentsIcon()
        enableEdgeToEdge()
        setContent {
            AppTheme {
                ScreenContent()
            }
        }
    }

    private fun applyRecentsIcon() {
        val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager.TaskDescription.Builder()
                .setIcon(R.mipmap.ic_launcher)
                .build()
        } else {
            legacyTaskDescription(R.mipmap.ic_launcher)
        }
        setTaskDescription(description)
    }

    // TaskDescription.Builder was introduced in API 33; keep legacy constructor for minSdk 29..32.
    // Remove when minSdk >= 33.
    @Suppress("DEPRECATION")
    private fun legacyTaskDescription(iconRes: Int): ActivityManager.TaskDescription =
        ActivityManager.TaskDescription(null, iconRes)

    @Composable
    protected abstract fun ScreenContent()
}