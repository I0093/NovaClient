package com.v2ray.ang.ui.main

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.TrafficStatsSnapshot
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServerAffiliationInfo
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.handler.SpeedtestManager
import com.v2ray.ang.ui.mobile.main.MainServiceEvent
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.vm.MainDataSource
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class NovaMainViewModelTelemetryTest {

    private class FakeDataSource : MainDataSource {
        val events = Channel<MainServiceEvent>(Channel.UNLIMITED)
        var remoteEndpoint: SpeedtestManager.RemoteEndpointInfo? = null
        var lastPingRequestId: String? = null
        var selectedGuid: String? = "g1"
        val profile = ProfileItem.create(EConfigType.VLESS).apply {
            remarks = "Frankfurt Node"
            network = "tcp"
            security = "reality"
        }

        override val mainServiceEvent: Flow<MainServiceEvent> = events.receiveAsFlow()
        override fun getSelectedSubscriptionId(): String = ""
        override fun setSelectedSubscriptionId(id: String) = Unit
        override fun getSelectServer(): String? = selectedGuid
        override fun setSelectServer(guid: String) { selectedGuid = guid }
        override fun getConfirmRemove(): Boolean = false
        override fun getDoubleColumnDisplay(): Boolean = false
        override fun getStringArray(resId: Int): List<String> = emptyList()
        override fun getSubscriptions(): List<SubscriptionCache> = emptyList()
        override fun getSubscriptionItem(id: String): SubscriptionItem? = null
        override fun getServerGuidList(groupId: String): List<String> = listOf("g1")
        override fun decodeServerConfig(guid: String): ProfileItem? = if (guid == "g1") profile else null
        override fun decodeAffiliationInfo(guid: String): ServerAffiliationInfo? = null
        override fun moveServer(groupId: String, fromGuid: String, toGuid: String): Boolean = false
        override fun removeServer(guid: String): Boolean = false
        override fun removeAllServer(): Int = 0
        override fun removeInvalidServerByGuid(guid: String): Int = 0
        override fun removeInvalidServersInGroup(groupId: String): Int = 0
        override fun clearAllTestDelayResults(guids: List<String>) = Unit
        override fun sortByTestResultsForSub(subId: String) = Unit
        override fun getSubsList(): List<String> = emptyList()
        override suspend fun importBatchConfig(server: String?, subscriptionId: String, updateUI: Boolean) = 0 to 0
        override fun shareNonCustomConfigsToClipboard(guids: List<String>): Int = 0
        override fun share2QRCode(guid: String): Bitmap? = null
        override fun queryServiceState() = Unit
        override fun sendMsg2TestService(msg: TestServiceMessage, requestId: String?) = Unit
        override fun cancelAllPing() = Unit
        override fun testCurrentServerRealPing(requestId: String) {
            lastPingRequestId = requestId
        }
        override fun fetchRemoteIpInfo(): SpeedtestManager.RemoteEndpointInfo? = remoteEndpoint
        override fun syncSubscriptions() = Unit
        override fun initAssets() = Unit
        override fun close() { events.close() }
    }

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun trafficStatsAreCappedAtThirtySamplesAndClearedOnDisconnect() = runBlocking {
        val app = mock<Application>()
        val source = FakeDataSource().apply {
            remoteEndpoint = SpeedtestManager.RemoteEndpointInfo(
                country = "DE",
                ipAddress = "185.243.115.92",
                city = "Frankfurt",
            )
        }
        val vm = MainViewModel(app, SavedStateHandle(), source)
        try {
            source.events.send(MainServiceEvent.StateConnecting(""))
            assertEquals(MainStatus.Connecting(""), vm.uiState.value.status)
            assertFalse(vm.uiState.value.isRunning)

            source.events.send(MainServiceEvent.StateRunning)
            assertTrue(vm.uiState.value.isRunning)
            assertEquals(MainStatus.Connected, vm.uiState.value.status)

            repeat(35) { index ->
                source.events.send(
                    MainServiceEvent.TrafficStats(
                        TrafficStatsSnapshot(
                            downloadSpeedBytesPerSec = (index + 1) * 100L,
                            uploadSpeedBytesPerSec = (index + 1) * 10L,
                            totalDownloadBytes = (index + 1) * 1000L,
                            totalUploadBytes = (index + 1) * 100L,
                        )
                    )
                )
            }

            val traffic = vm.uiState.value.traffic
            assertEquals(MainViewModel.TRAFFIC_HISTORY_LIMIT, traffic.downloadHistory.size)
            assertEquals(MainViewModel.TRAFFIC_HISTORY_LIMIT, traffic.uploadHistory.size)
            assertEquals(3500L, traffic.downloadBps)
            assertEquals(35_000L, traffic.totalDownloadBytes)

            source.events.send(MainServiceEvent.StateDisconnecting)
            assertEquals(MainStatus.Disconnecting, vm.uiState.value.status)

            source.events.send(MainServiceEvent.StateStopSuccess)
            assertFalse(vm.uiState.value.isRunning)
            assertEquals(MainStatus.Disconnected, vm.uiState.value.status)
            assertTrue(vm.uiState.value.traffic.downloadHistory.isEmpty())
            assertEquals(0L, vm.uiState.value.traffic.totalDownloadBytes)
            assertNull(vm.uiState.value.endpoint.ipAddress)
        } finally {
            source.close()
        }
    }

    @Test
    fun pingResultPopulatesLatencyAndRemoteEndpointCity() = runBlocking {
        val app = mock<Application>()
        val source = FakeDataSource()
        val vm = MainViewModel(app, SavedStateHandle(), source)
        try {
            source.events.send(MainServiceEvent.StateRunning)
            vm.testCurrentServerRealPing()
            val req = vm.uiState.value
            assertTrue(req.isTesting)
            val requestId = source.lastPingRequestId!!
            val result = ConnectionTestResult(delayMillis = 48L, country = "DE", ipAddress = "185.243.115.92", city = "Frankfurt")
            source.events.send(MainServiceEvent.MeasureDelayResult(result, requestId))

            assertEquals(48L, vm.uiState.value.lastPingMillis)
            assertEquals("DE", vm.uiState.value.endpoint.country)
            assertEquals("Frankfurt", vm.uiState.value.endpoint.city)
            assertEquals("185.243.115.92", vm.uiState.value.endpoint.ipAddress)

            assertEquals(
                MainStatus.Disconnected,
                MainViewModel.runningStatus(MainStatus.Disconnecting, wasRunning = true, running = false, clearTestingText = false),
            )
            assertEquals(
                MainStatus.Connected,
                MainViewModel.runningStatus(MainStatus.Disconnecting, wasRunning = true, running = true, clearTestingText = false),
            )
        } finally {
            source.close()
        }
    }

    @Test
    fun sessionTimestampAndAutoPingTrackConnectionLifecycle() = runBlocking {
        val app = mock<Application>()
        val source = FakeDataSource().apply {
            remoteEndpoint = SpeedtestManager.RemoteEndpointInfo(
                country = "NL",
                ipAddress = "45.82.100.12",
                city = "Amsterdam",
            )
        }
        val vm = MainViewModel(app, SavedStateHandle(), source)
        try {
            assertEquals(0L, vm.uiState.value.connectedAtMillis)
            assertNull(vm.uiState.value.lastPingMillis)

            source.events.send(MainServiceEvent.StateRunning)
            assertTrue(vm.uiState.value.isRunning)

            val serviceConnectedAt = 1_700_000_000_000L
            source.events.send(
                MainServiceEvent.TrafficStats(
                    TrafficStatsSnapshot(
                        downloadSpeedBytesPerSec = 1024L,
                        uploadSpeedBytesPerSec = 512L,
                        totalDownloadBytes = 4096L,
                        totalUploadBytes = 2048L,
                        connectedAtMillis = serviceConnectedAt,
                    )
                )
            )
            assertEquals(serviceConnectedAt, vm.uiState.value.connectedAtMillis)

            source.events.send(MainServiceEvent.StateRunning)
            assertEquals(serviceConnectedAt, vm.uiState.value.connectedAtMillis)

            // Auto-ping loop starts on running state when latency is still null (300ms virtual delay).
            testDispatcher.scheduler.advanceTimeBy(350L)
            testDispatcher.scheduler.runCurrent()
            val autoRequestId = requireNotNull(source.lastPingRequestId)

            source.events.send(
                MainServiceEvent.MeasureDelayResult(
                    ConnectionTestResult(delayMillis = 72L),
                    autoRequestId,
                )
            )
            assertEquals(72L, vm.uiState.value.lastPingMillis)

            source.events.send(MainServiceEvent.StateStopSuccess)
            assertFalse(vm.uiState.value.isRunning)
            assertEquals(0L, vm.uiState.value.connectedAtMillis)
            assertNull(vm.uiState.value.lastPingMillis)
        } finally {
            source.close()
        }
    }
}
