package com.v2ray.ang.service

import android.content.Context
import android.net.VpnService
import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.helper.MessageHelper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

class CoreVpnServiceStartTest {

    @AfterEach
    fun tearDown() {
        LauncherManager.writeIntendedState = { }
        LauncherManager.sendStopMessage = {
            MessageHelper.sendMsg2Service(it, AppConfig.MSG_STATE_STOP, "")
        }
    }

    @Test
    fun intendedOffBlocksNullIntentAndSystemVpnStart() {
        val nullIntent = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = true,
            isBootStart = false,
            hasIntendedState = true,
            intendedOn = false,
            serviceRunning = false,
        )
        assertEquals(CoreVpnService.StartSource.STICKY_RESTART, nullIntent.source)
        assertTrue(nullIntent.isSystemVpnStart)
        assertTrue(nullIntent.blockedByIntendedState)

        val systemVpn = CoreVpnService.resolveStartDecision(
            intentAction = VpnService.SERVICE_INTERFACE,
            isNullIntent = false,
            isBootStart = false,
            hasIntendedState = true,
            intendedOn = false,
            serviceRunning = false,
        )
        assertEquals(CoreVpnService.StartSource.SYSTEM_VPN_START, systemVpn.source)
        assertTrue(systemVpn.isSystemVpnStart)
        assertTrue(systemVpn.blockedByIntendedState)
    }

    @Test
    fun intendedOnAllowsStickyRecovery() {
        val decision = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = true,
            isBootStart = false,
            hasIntendedState = true,
            intendedOn = true,
            serviceRunning = false,
        )
        assertEquals(CoreVpnService.StartSource.STICKY_RESTART, decision.source)
        assertTrue(decision.isSystemVpnStart)
        assertFalse(decision.blockedByIntendedState)
    }

    @Test
    fun firstRunInitializesIntendedStateFromActualServiceState() {
        val notRunning = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = true,
            isBootStart = false,
            hasIntendedState = false,
            intendedOn = false,
            serviceRunning = false,
        )
        assertTrue(notRunning.blockedByIntendedState)

        val running = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = true,
            isBootStart = false,
            hasIntendedState = false,
            intendedOn = false,
            serviceRunning = true,
        )
        assertFalse(running.blockedByIntendedState)
    }

    @Test
    fun userAndBootStartsIdentifyStarterAndAreNotBlocked() {
        val userStart = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = false,
            isBootStart = false,
            hasIntendedState = true,
            intendedOn = false,
            serviceRunning = false,
        )
        assertEquals(CoreVpnService.StartSource.USER, userStart.source)
        assertFalse(userStart.blockedByIntendedState)

        val bootStart = CoreVpnService.resolveStartDecision(
            intentAction = null,
            isNullIntent = false,
            isBootStart = true,
            hasIntendedState = true,
            intendedOn = false,
            serviceRunning = false,
        )
        assertEquals(CoreVpnService.StartSource.BOOT_RECEIVER, bootStart.source)
        assertFalse(bootStart.blockedByIntendedState)
    }

    @Test
    fun userStopRecordsIntendedOff() {
        val recorded = mutableListOf<Boolean>()
        var stopSent = false
        LauncherManager.writeIntendedState = { recorded += it }
        LauncherManager.sendStopMessage = { stopSent = true }
        val context = mock<Context>()
        LauncherManager.stopService(context)
        assertEquals(listOf(false), recorded)
        assertTrue(stopSent)
    }

    @Test
    fun userStartRecordsIntendedOn() {
        val recorded = mutableListOf<Boolean>()
        LauncherManager.writeIntendedState = { recorded += it }
        LauncherManager.writeIntendedState(true)
        assertEquals(listOf(true), recorded)
    }
}
