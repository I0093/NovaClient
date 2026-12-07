package com.v2ray.ang.ui.main

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServerAffiliationInfo
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.handler.SpeedtestManager
import com.v2ray.ang.ui.mobile.main.MainServiceEvent
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.ConnectVisualState
import com.v2ray.ang.ui.mobile.main.component.resolveConnectVisualState
import com.v2ray.ang.vm.MainDataSource
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelConnectivityTest {

    private class FakeDataSource : MainDataSource {
        val events = Channel<MainServiceEvent>(Channel.UNLIMITED)
        val probeRequestIds = mutableListOf<String>()
        var preConnectInternet = true

        override val mainServiceEvent: Flow<MainServiceEvent> = events.receiveAsFlow()
        override fun getSelectedSubscriptionId(): String = ""
        override fun setSelectedSubscriptionId(id: String) = Unit
        override fun getSelectServer(): String? = null
        override fun setSelectServer(guid: String) = Unit
        override fun getConfirmRemove(): Boolean = false
        override fun getDoubleColumnDisplay(): Boolean = false
        override fun getStringArray(resId: Int): List<String> = emptyList()
        override fun getSubscriptions(): List<SubscriptionCache> = emptyList()
        override fun getSubscriptionItem(id: String): SubscriptionItem? = null
        override fun getServerGuidList(groupId: String): List<String> = emptyList()
        override fun decodeServerConfig(guid: String): ProfileItem? = null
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
            probeRequestIds += requestId
        }
        override suspend fun checkPreConnectInternet(): Boolean = preConnectInternet
        override fun fetchRemoteIpInfo(): SpeedtestManager.RemoteEndpointInfo? = null
        override fun syncSubscriptions() = Unit
        override fun initAssets() = Unit
        override fun close() { events.close() }
    }

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun preConnectProbeFailureDoesNotStartServiceAndShowsNoInternet() = runTest(testDispatcher) {
        val dataSource = FakeDataSource().apply { preConnectInternet = false }
        val app = mock<Application>()
        val vm = MainViewModel(app, SavedStateHandle(), dataSource, ioDispatcher = testDispatcher)

        var serviceStarted = 0
        var noInternetNotified = 0
        vm.probeAndStartConnection(onNoInternet = { noInternetNotified++ }) { serviceStarted++ }
        runCurrent()

        assertEquals(0, serviceStarted)
        assertEquals(1, noInternetNotified)
        assertFalse(vm.uiState.value.isRunning)
        assertEquals(0L, vm.uiState.value.connectedAtMillis)
        assertEquals(MainStatus.NoInternet, vm.uiState.value.status)
        assertEquals(
            ConnectVisualState.NO_INTERNET,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        // Tapping again after internet returns retries the probe and starts the service.
        dataSource.preConnectInternet = true
        vm.probeAndStartConnection(onNoInternet = { noInternetNotified++ }) { serviceStarted++ }
        runCurrent()

        assertEquals(1, serviceStarted)
        assertEquals(1, noInternetNotified)
        vm.cancelConnecting()
    }

    @Test
    fun connectingStateNeverShowsNoInternetAndDoesNotStartTimer() = runTest(testDispatcher) {
        val dataSource = FakeDataSource()
        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), dataSource) { }

        dataSource.events.trySend(MainServiceEvent.StateConnecting("Connecting…"))
        runCurrent()

        assertFalse(vm.uiState.value.isRunning)
        assertEquals(0L, vm.uiState.value.connectedAtMillis)
        assertEquals(
            ConnectVisualState.CONNECTING,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, hasInternet = false),
        )
        vm.cancelConnecting()
    }

    @Test
    fun probeSuccessYieldsConnectedAndFailureYieldsNoInternetWithoutStoppingService() = runTest(testDispatcher) {
        val dataSource = FakeDataSource()
        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), dataSource) { }

        dataSource.events.trySend(MainServiceEvent.StateStartSuccess)
        runCurrent()

        // Tunnel is up with timer active; before any probe fails, state is CONNECTED (not orange).
        assertTrue(vm.uiState.value.isRunning)
        assertTrue(vm.uiState.value.isInternetReachable)
        assertTrue(vm.uiState.value.connectedAtMillis > 0L)
        assertEquals(
            ConnectVisualState.CONNECTED,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        // Advance past initial probe delay (300ms).
        advanceTimeBy(350L)
        runCurrent()
        val firstRequestId = dataSource.probeRequestIds.lastOrNull()
        assertNotNull(firstRequestId)

        // Probe failure yields no-internet state without stopping the service.
        dataSource.events.trySend(
            MainServiceEvent.MeasureDelayResult(
                ConnectionTestResult(delayMillis = -1L, errorMessage = "timeout"),
                firstRequestId!!,
            )
        )
        runCurrent()
        assertTrue(vm.uiState.value.isRunning)
        assertFalse(vm.uiState.value.isInternetReachable)
        assertEquals(
            ConnectVisualState.CONNECTED_NO_INTERNET,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        // Next probe success yields plain CONNECTED.
        advanceTimeBy(30_000L)
        runCurrent()
        val secondRequestId = dataSource.probeRequestIds.last()
        dataSource.events.trySend(
            MainServiceEvent.MeasureDelayResult(
                ConnectionTestResult(delayMillis = 120L, errorMessage = ""),
                secondRequestId,
            )
        )
        runCurrent()
        assertTrue(vm.uiState.value.isRunning)
        assertTrue(vm.uiState.value.isInternetReachable)
        assertEquals(
            ConnectVisualState.CONNECTED,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        dataSource.events.trySend(MainServiceEvent.StateStopSuccess)
        runCurrent()
    }

    @Test
    fun networkLossMovesToNoInternetAndNetworkRegainReturnsToConnected() = runTest(testDispatcher) {
        val dataSource = FakeDataSource()
        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), dataSource) { }

        dataSource.events.trySend(MainServiceEvent.StateStartSuccess)
        runCurrent()
        advanceTimeBy(350L)
        runCurrent()
        dataSource.events.trySend(
            MainServiceEvent.MeasureDelayResult(
                ConnectionTestResult(delayMillis = 85L, errorMessage = ""),
                dataSource.probeRequestIds.last(),
            )
        )
        runCurrent()
        assertEquals(
            ConnectVisualState.CONNECTED,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        // Network lost -> immediately shows CONNECTED_NO_INTERNET while tunnel stays running.
        vm.onNetworkChanged(networkAvailable = false)
        runCurrent()
        assertTrue(vm.uiState.value.isRunning)
        assertFalse(vm.uiState.value.isInternetReachable)
        assertEquals(
            ConnectVisualState.CONNECTED_NO_INTERNET,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        // Network regained -> debounced probe runs and returns to CONNECTED.
        val countBeforeRegain = dataSource.probeRequestIds.size
        vm.onNetworkChanged(networkAvailable = true)
        advanceTimeBy(650L)
        runCurrent()
        assertEquals(countBeforeRegain + 1, dataSource.probeRequestIds.size)

        dataSource.events.trySend(
            MainServiceEvent.MeasureDelayResult(
                ConnectionTestResult(delayMillis = 95L, errorMessage = ""),
                dataSource.probeRequestIds.last(),
            )
        )
        runCurrent()
        assertTrue(vm.uiState.value.isInternetReachable)
        assertEquals(
            ConnectVisualState.CONNECTED,
            resolveConnectVisualState(vm.uiState.value.isRunning, vm.uiState.value.status, vm.uiState.value.isInternetReachable),
        )

        dataSource.events.trySend(MainServiceEvent.StateStopSuccess)
        runCurrent()
    }
}
