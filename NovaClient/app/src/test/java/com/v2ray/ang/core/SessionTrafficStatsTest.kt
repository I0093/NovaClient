package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SessionTrafficStatsTest {

    @Test
    fun twoHopChainTrafficSumsFirstHopOnly() {
        val state = SessionTrafficState().apply {
            wireOutboundTags = setOf(AppConfig.TAG_PROXY, AppConfig.TAG_DIRECT)
            lastUiStatsSampleMs = 1000L
            sessionConnectedAtMs = 1000L
        }

        state.pollPayload(
            "proxy,downlink,600;proxy,uplink,120;" +
                "proxy-proxy-1,downlink,1000;proxy-proxy-1,uplink,200;" +
                "direct,downlink,50;direct,uplink,10;" +
                "block,downlink,999;block,uplink,999;"
        )

        val snapshot = state.sampleUiSnapshot(nowMs = 2000L)
        assertEquals(650L, snapshot.totalDownloadBytes)
        assertEquals(130L, snapshot.totalUploadBytes)
        assertEquals(650L, snapshot.downloadSpeedBytesPerSec)
        assertEquals(130L, snapshot.uploadSpeedBytesPerSec)

        // Notification stats still preserve all outbounds.
        val notificationStats = state.consumeNotificationStats()
        assertEquals(8, notificationStats.size)
    }

    @Test
    fun threeHopChainTrafficSumsFirstHopOnly() {
        val state = SessionTrafficState().apply {
            wireOutboundTags = setOf(AppConfig.TAG_PROXY, AppConfig.TAG_DIRECT)
            lastUiStatsSampleMs = 1000L
            sessionConnectedAtMs = 1000L
        }

        state.pollPayload(
            "proxy,downlink,700;proxy,uplink,100;" +
                "proxy-proxy-1,downlink,850;proxy-proxy-1,uplink,130;" +
                "proxy-proxy-2,downlink,1100;proxy-proxy-2,uplink,190;" +
                "direct,downlink,40;direct,uplink,5;"
        )

        val snapshot = state.sampleUiSnapshot(nowMs = 2000L)
        assertEquals(740L, snapshot.totalDownloadBytes)
        assertEquals(105L, snapshot.totalUploadBytes)
    }

    @Test
    fun emptyTagSetCountsNothingInIsCountedWireOutbound() {
        assertFalse(isCountedWireOutbound(AppConfig.TAG_PROXY, emptySet()))
        assertFalse(isCountedWireOutbound(AppConfig.TAG_DIRECT, emptySet()))
        assertFalse(isCountedWireOutbound(AppConfig.TAG_EXIT_NODE, emptySet()))
        assertFalse(isCountedWireOutbound(AppConfig.TAG_BLOCKED, emptySet()))
    }

    @Test
    fun busiestTagFallbackCountsSingleBusiestTagOnly() {
        val state = SessionTrafficState().apply {
            wireOutboundTags = emptySet()
            lastUiStatsSampleMs = 1000L
            sessionConnectedAtMs = 1000L
        }

        state.pollPayload(
            "proxy,downlink,600;proxy,uplink,100;" +
                "masque-out,downlink,1200;masque-out,uplink,200;" +
                "direct,downlink,50;direct,uplink,10;" +
                "exit-node,downlink,5000;exit-node,uplink,5000;" +
                "block,downlink,9000;block,uplink,9000;"
        )

        val snapshot = state.sampleUiSnapshot(nowMs = 2000L)
        // Only masque-out (largest down+up = 1400, excluding exit-node and block) is counted.
        assertEquals(1200L, snapshot.totalDownloadBytes)
        assertEquals(200L, snapshot.totalUploadBytes)
    }

    @Test
    fun singleHopAndDirectTrafficCountedUnchangedAndExitNodeExcluded() {
        val state = SessionTrafficState().apply {
            wireOutboundTags = setOf(AppConfig.TAG_PROXY, AppConfig.TAG_DIRECT)
            lastUiStatsSampleMs = 1000L
            sessionConnectedAtMs = 1000L
        }

        state.pollPayload(
            "proxy,downlink,800;proxy,uplink,150;" +
                "exit-node,downlink,800;exit-node,uplink,150;" +
                "direct,downlink,100;direct,uplink,25;" +
                "block,downlink,400;block,uplink,50;"
        )

        val snapshot = state.sampleUiSnapshot(nowMs = 2000L)
        assertEquals(900L, snapshot.totalDownloadBytes)
        assertEquals(175L, snapshot.totalUploadBytes)
    }

    @Test
    fun reloadResetClearsSessionTotalsAndConnectedTimestamp() {
        val state = SessionTrafficState().apply {
            wireOutboundTags = setOf("proxy-proxy-1", AppConfig.TAG_DIRECT)
            lastUiStatsSampleMs = 1000L
            sessionConnectedAtMs = 1000L
        }

        state.pollPayload("proxy-proxy-1,downlink,5000;proxy-proxy-1,uplink,1000;")
        val beforeReload = state.sampleUiSnapshot(nowMs = 2000L)
        assertEquals(5000L, beforeReload.totalDownloadBytes)
        assertEquals(1000L, beforeReload.totalUploadBytes)

        // Core reload resets session totals before launching the new core.
        state.reset(nowMs = 3000L)
        assertEquals(0L, state.sessionDownloadBytes)
        assertEquals(0L, state.sessionUploadBytes)
        assertEquals(0L, state.sessionConnectedAtMs)
        assertTrue(state.consumeNotificationStats().isEmpty())

        state.wireOutboundTags = setOf(AppConfig.TAG_PROXY, AppConfig.TAG_DIRECT)
        state.sessionConnectedAtMs = 3000L
        state.pollPayload("proxy,downlink,300;proxy,uplink,40;")
        val afterReload = state.sampleUiSnapshot(nowMs = 4000L)
        assertEquals(300L, afterReload.totalDownloadBytes)
        assertEquals(40L, afterReload.totalUploadBytes)
        assertEquals(3000L, afterReload.connectedAtMillis)
    }
}
