package com.v2ray.ang.handler

import com.v2ray.ang.BuildConfig

object UpdateCheckerManager {
    fun playStoreMarketUri(packageId: String = BuildConfig.APPLICATION_ID): String =
        "market://details?id=$packageId"

    fun playStoreWebUri(packageId: String = BuildConfig.APPLICATION_ID): String =
        "https://play.google.com/store/apps/details?id=$packageId"
}
