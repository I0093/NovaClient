package com.v2ray.ang.vm

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.v2ray.ang.AngApplication
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.WebDavConfig
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.JsonUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupViewModelTest {

    @TempDir
    lateinit var tempDir: File

    private class FakeBackupStorageGateway : BackupStorageGateway {
        var restoreCountToReturn: Long = 0L
        var restoredDirectories = mutableListOf<String>()
        var guidsToReturn: List<String> = emptyList()
        var profilePayloads: Map<String, String> = emptyMap()
        var directProfiles: Map<String, ProfileItem?> = emptyMap()
        var notifiedRestoredCount = 0
        var onRestore: ((File) -> Unit)? = null

        override fun decodeWebDavConfig(): WebDavConfig? = null

        override fun encodeWebDavConfig(config: WebDavConfig) = Unit

        override fun removeOrphanedServerProfiles(): Int? = 0

        override fun backupAllToDirectory(dir: String): Long = 0L

        override fun restoreAllFromDirectory(dir: String): Long {
            restoredDirectories += dir
            onRestore?.invoke(File(dir))
            return restoreCountToReturn
        }

        override fun decodeAllServerList(): List<String> = guidsToReturn

        override fun decodeServerConfig(guid: String): ProfileItem? {
            if (directProfiles.containsKey(guid)) {
                return directProfiles[guid]
            }
            val json = profilePayloads[guid] ?: return null
            return JsonUtil.fromJsonSafe(json, ProfileItem::class.java)
        }

        override fun notifyRestored() {
            notifiedRestoredCount++
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createBackupZipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            for ((name, data) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun createViewModel(
        gateway: BackupStorageGateway,
        zipBytes: ByteArray,
        successToasts: MutableList<Int>,
        errorToasts: MutableList<Int>,
        loggedErrors: MutableList<String> = mutableListOf(),
    ): Pair<BackupViewModel, Uri> {
        val resolver = mock<ContentResolver>()
        val uri = mock<Uri>()
        whenever(resolver.openInputStream(uri)).thenAnswer { ByteArrayInputStream(zipBytes) }
        val app = mock<AngApplication>()
        whenever(app.contentResolver).thenReturn(resolver)
        val viewModel = BackupViewModel(
            application = app,
            storageGateway = gateway,
            onToastSuccess = { successToasts += it },
            onToastError = { errorToasts += it },
            onLogError = { msg, err -> loggedErrors += "$msg: ${err?.stackTraceToString()}" },
        )
        return viewModel to uri
    }

    private suspend fun awaitViewModelWork(viewModel: BackupViewModel) {
        viewModel.viewModelScope.coroutineContext[Job]?.children?.toList()?.forEach { it.join() }
    }

    @Test
    fun restoreFromUriSucceedsAndEmitsRestoreSuccessOnlyWhenProfilesDecode() = runBlocking {
        val debugProfiles = linkedMapOf(
            "guid-1" to ProfileItem(
                configType = EConfigType.VLESS,
                remarks = "VLESS Edge",
                server = "edge.example.com",
                serverPort = "443",
            ),
            "guid-2" to ProfileItem(
                configType = EConfigType.MASQUE,
                remarks = "WARP MASQUE",
                server = "162.159.192.1",
                serverPort = "2408",
            ),
            "guid-3" to ProfileItem(
                configType = EConfigType.AETHER,
                remarks = "Aether Node",
                server = "aether.example.com",
                serverPort = "8443",
            ),
        )
        val mainGuidsJson = JsonUtil.toJson(debugProfiles.keys.toList())
        val payloadsJson = JsonUtil.toJson(debugProfiles.mapValues { JsonUtil.toJson(it.value) })
        val zipBytes = createBackupZipBytes(
            listOf(
                "MAIN" to mainGuidsJson.toByteArray(),
                "PROFILE_FULL_CONFIG" to payloadsJson.toByteArray(),
                "SETTING" to "{}".toByteArray(),
            )
        )

        val gateway = FakeBackupStorageGateway().apply {
            restoreCountToReturn = 3L
            onRestore = { restoredDir ->
                val restoredGuids = JsonUtil.fromJsonSafe(
                    File(restoredDir, "MAIN").readText(),
                    Array<String>::class.java,
                )?.toList().orEmpty()
                val rawPayloads = Gson().fromJson<Map<String, String>>(
                    File(restoredDir, "PROFILE_FULL_CONFIG").readText(),
                    Map::class.java,
                )
                guidsToReturn = restoredGuids
                profilePayloads = rawPayloads
            }
        }
        val successToasts = mutableListOf<Int>()
        val errorToasts = mutableListOf<Int>()
        val loggedErrors = mutableListOf<String>()
        val (viewModel, uri) = createViewModel(gateway, zipBytes, successToasts, errorToasts, loggedErrors)
        val eventDeferred = async { viewModel.viewModelEvent.first() }

        viewModel.restoreFromUri(tempDir, uri)
        awaitViewModelWork(viewModel)

        assertTrue(loggedErrors.isEmpty(), "Unexpected errors: $loggedErrors")
        assertEquals(3, gateway.guidsToReturn.size, "errorToasts=$errorToasts restoredDirs=${gateway.restoredDirectories}")
        assertEquals(1, gateway.notifiedRestoredCount)
        assertEquals(listOf(R.string.toast_success), successToasts)
        assertTrue(errorToasts.isEmpty())
        assertEquals(
            BackupViewModel.BackupViewModelEvent.RestoreSuccess,
            eventDeferred.await(),
        )
    }

    @Test
    fun restoreFromUriFailsWithFailureToastWhenMmkvRestoresButZeroProfilesDecode() = runBlocking {
        val zipBytes = createBackupZipBytes(
            listOf(
                "MAIN" to "[\"guid-missing\"]".toByteArray(),
                "SETTING" to "{}".toByteArray(),
            )
        )
        val gateway = FakeBackupStorageGateway().apply {
            restoreCountToReturn = 2L
            guidsToReturn = listOf("guid-missing")
            profilePayloads = emptyMap()
        }
        val successToasts = mutableListOf<Int>()
        val errorToasts = mutableListOf<Int>()
        val (viewModel, uri) = createViewModel(gateway, zipBytes, successToasts, errorToasts)

        viewModel.restoreFromUri(tempDir, uri)
        awaitViewModelWork(viewModel)

        assertEquals(1, gateway.restoredDirectories.size)
        assertEquals(0, gateway.notifiedRestoredCount)
        assertTrue(successToasts.isEmpty())
        assertEquals(listOf(R.string.toast_failure), errorToasts)
        assertNull(withTimeoutOrNull(50) { viewModel.viewModelEvent.first() })
    }

    @Test
    fun restoreFromUriRejectsObfuscatedProfileWithNullConfigType() = runBlocking {
        // Simulates Gson UnsafeAllocator creating a ProfileItem whose configType field was renamed by R8.
        val brokenProfile = JsonUtil.fromJsonSafe("{\"remarks\":\"only\"}", ProfileItem::class.java)
        val zipBytes = createBackupZipBytes(listOf("MAIN" to "[]".toByteArray()))
        val gateway = FakeBackupStorageGateway().apply {
            restoreCountToReturn = 1L
            guidsToReturn = listOf("guid-broken")
            directProfiles = mapOf("guid-broken" to brokenProfile)
        }
        val successToasts = mutableListOf<Int>()
        val errorToasts = mutableListOf<Int>()
        val (viewModel, uri) = createViewModel(gateway, zipBytes, successToasts, errorToasts)

        viewModel.restoreFromUri(tempDir, uri)
        awaitViewModelWork(viewModel)

        assertEquals(1, gateway.restoredDirectories.size)
        assertEquals(0, gateway.notifiedRestoredCount)
        assertTrue(successToasts.isEmpty())
        assertEquals(listOf(R.string.toast_failure), errorToasts)
        assertNull(withTimeoutOrNull(50) { viewModel.viewModelEvent.first() })
    }

    @Test
    fun restoreFromUriFailsOnCorruptZipArchive() = runBlocking {
        val gateway = FakeBackupStorageGateway().apply { restoreCountToReturn = 3L }
        val successToasts = mutableListOf<Int>()
        val errorToasts = mutableListOf<Int>()
        val (viewModel, uri) = createViewModel(
            gateway,
            "not-a-valid-zip".toByteArray(),
            successToasts,
            errorToasts,
        )

        viewModel.restoreFromUri(tempDir, uri)
        awaitViewModelWork(viewModel)

        assertTrue(gateway.restoredDirectories.isEmpty())
        assertEquals(0, gateway.notifiedRestoredCount)
        assertTrue(successToasts.isEmpty())
        assertEquals(listOf(R.string.toast_failure), errorToasts)
        assertNull(withTimeoutOrNull(50) { viewModel.viewModelEvent.first() })
    }

    @Test
    fun proguardRulesKeepRequiredModelEnumMmkvAndReorderableSurfaceWithoutBlanketAppKeep() {
        val candidates = listOf(
            File("proguard-rules.pro"),
            File("app/proguard-rules.pro"),
            File("NovaClient/app/proguard-rules.pro"),
        )
        val rulesText = candidates.first { it.isFile }.readText()

        assertTrue(rulesText.contains("-keep class com.v2ray.ang.dto.** { *; }"))
        assertTrue(rulesText.contains("-keep enum com.v2ray.ang.enums.** { *; }"))
        assertTrue(rulesText.contains("-keep class com.tencent.mmkv.** { *; }"))
        assertTrue(rulesText.contains("-keep class sh.calvin.reorderable.** { *; }"))
        assertTrue(rulesText.contains("Signature"))
        assertFalse(rulesText.contains("-keep class com.v2ray.ang.**"))
    }
}
