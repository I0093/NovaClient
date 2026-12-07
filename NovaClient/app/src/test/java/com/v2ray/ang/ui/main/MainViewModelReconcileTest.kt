package com.v2ray.ang.ui.main

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServerAffiliationInfo
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.handler.SpeedtestManager
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainServiceEvent
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.vm.MainDataSource
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelReconcileTest {

    private class FakeDataSource : MainDataSource {
        val events = Channel<MainServiceEvent>(Channel.UNLIMITED)
        var serviceActuallyRunning = false
        var queryCount = 0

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
        override fun queryServiceState() {
            queryCount++
            events.trySend(
                if (serviceActuallyRunning) MainServiceEvent.StateRunning else MainServiceEvent.StateNotRunning
            )
        }
        override fun sendMsg2TestService(msg: TestServiceMessage, requestId: String?) = Unit
        override fun cancelAllPing() = Unit
        override fun testCurrentServerRealPing(requestId: String) = Unit
        override fun fetchRemoteIpInfo(): SpeedtestManager.RemoteEndpointInfo? = null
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
    fun refreshServiceStateReconcilesWithRunningServiceStartedWhileUiWasAbsent() {
        val dataSource = FakeDataSource().apply { serviceActuallyRunning = true }
        val initialized = mutableListOf<Boolean>()
        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), dataSource) {
            initialized += it
        }

        assertFalse(vm.uiState.value.isRunning)
        assertEquals(MainStatus.Disconnected, vm.uiState.value.status)

        vm.onAction(MainAction.RefreshServiceState)

        assertEquals(1, dataSource.queryCount)
        assertTrue(vm.uiState.value.isRunning)
        assertEquals(MainStatus.Connected, vm.uiState.value.status)
        assertEquals(listOf(true), initialized)
    }

    @Test
    fun refreshServiceStateReconcilesWhenServiceDiedWhileUiWasAbsent() {
        val dataSource = FakeDataSource().apply { serviceActuallyRunning = false }
        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), dataSource) { }

        dataSource.events.trySend(MainServiceEvent.StateStartSuccess)
        assertTrue(vm.uiState.value.isRunning)

        vm.onAction(MainAction.RefreshServiceState)

        assertFalse(vm.uiState.value.isRunning)
        assertEquals(MainStatus.Disconnected, vm.uiState.value.status)
    }
}
