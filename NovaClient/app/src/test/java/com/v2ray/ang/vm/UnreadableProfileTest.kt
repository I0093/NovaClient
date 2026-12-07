package com.v2ray.ang.vm

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServerAffiliationInfo
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainServiceEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

class UnreadableProfileTest {

    private val subId = "sub"

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeEach
    fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @AfterEach
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `unparseable indexed profile yields a placeholder entry and is not deleted`() = runBlocking {
        val removedGuids = mutableListOf<String>()
        val rawPayloads = mutableMapOf("broken" to "{corrupted json")
        val validProfile = ProfileItem.create(EConfigType.AETHER).apply {
            remarks = "ValidAether"
        }

        val source = object : MainDataSource {
            override val mainServiceEvent: Flow<MainServiceEvent> = emptyFlow()
            override fun getSelectedSubscriptionId() = subId
            override fun setSelectedSubscriptionId(id: String) = Unit
            override fun getSelectServer(): String? = null
            override fun setSelectServer(guid: String) = Unit
            override fun getConfirmRemove() = false
            override fun getDoubleColumnDisplay() = false
            override fun getStringArray(resId: Int) = emptyList<String>()
            override fun getSubscriptions() = listOf(SubscriptionCache(subId, SubscriptionItem(remarks = "Sub")))
            override fun getSubscriptionItem(id: String): SubscriptionItem? = null
            override fun getServerGuidList(groupId: String) = listOf("valid", "broken")
            override fun decodeServerConfig(guid: String): ProfileItem? =
                if (guid == "valid") validProfile else null

            override fun decodeRawStoredPayload(guid: String): String? = rawPayloads[guid]
            override fun decodeAffiliationInfo(guid: String): ServerAffiliationInfo? = null
            override fun moveServer(groupId: String, fromGuid: String, toGuid: String) = true
            override fun removeServer(guid: String): Boolean {
                removedGuids += guid
                rawPayloads.remove(guid)
                return true
            }

            override fun removeAllServer() = 0
            override fun removeInvalidServerByGuid(guid: String) = 0
            override fun removeInvalidServersInGroup(groupId: String) = 0
            override fun clearAllTestDelayResults(guids: List<String>) = Unit
            override fun sortByTestResultsForSub(subId: String) = Unit
            override fun getSubsList() = listOf(subId)
            override fun initAssets() = Unit
            override fun syncSubscriptions() = Unit
            override suspend fun importBatchConfig(server: String?, subscriptionId: String, updateUI: Boolean) = 0 to 0
            override fun shareNonCustomConfigsToClipboard(guids: List<String>) = 0
            override fun share2QRCode(guid: String) = null
            override fun sendMsg2TestService(msg: TestServiceMessage, requestId: String?) = Unit
            override fun cancelAllPing() = Unit
            override fun queryServiceState() = Unit
            override fun testCurrentServerRealPing(requestId: String) = Unit
            override fun close() = Unit
        }

        val vm = MainViewModel(mock<Application>(), SavedStateHandle(), source)
        val groupState = withTimeout(5_000) {
            while (vm.serverGroupState(subId).value.rows.size < 2) {
                kotlinx.coroutines.delay(10)
            }
            vm.serverGroupState(subId).value
        }

        assertEquals(listOf("valid", "broken"), groupState.servers.map { it.guid })
        assertFalse(groupState.servers[0].isUnreadable)
        assertTrue(groupState.servers[1].isUnreadable)

        assertEquals(listOf("valid", "broken"), groupState.rows.map { it.guid })
        assertFalse(groupState.rows[0].isUnreadable)
        assertTrue(groupState.rows[1].isUnreadable)

        assertTrue(removedGuids.isEmpty())
        assertEquals("{corrupted json", source.decodeRawStoredPayload("broken"))
    }
}
