package com.v2ray.ang.vm

import android.app.Application
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreNativeManager
import com.v2ray.ang.handler.UpdateCheckerManager

class CheckUpdateViewModel(application: Application) : BaseViewModel(application) {

    val versionText: String by lazy {
        val libVersion = formatCoreVersionForDisplay(CoreNativeManager.getLibVersion())
        "v${BuildConfig.VERSION_NAME} ($libVersion)"
    }

    val playStoreMarketUri: String
        get() = UpdateCheckerManager.playStoreMarketUri()

    val playStoreWebUri: String
        get() = UpdateCheckerManager.playStoreWebUri()

    fun showUpToDateMessage() {
        toastSuccess(R.string.update_already_latest_version)
    }
}
