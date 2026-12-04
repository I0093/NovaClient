package com.v2ray.ang.dto

import java.io.Serializable

/** Read-only traffic speed and cumulative session bytes broadcast from the daemon to the UI process. */
data class TrafficStatsSnapshot(
    val downloadSpeedBytesPerSec: Long = 0L,
    val uploadSpeedBytesPerSec: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val totalUploadBytes: Long = 0L,
    val connectedAtMillis: Long = 0L,
) : Serializable
