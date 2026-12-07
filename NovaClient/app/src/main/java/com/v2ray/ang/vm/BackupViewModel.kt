package com.v2ray.ang.vm

import android.app.Application
import android.net.Uri
import com.tencent.mmkv.MMKV
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.WebDavConfig
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.handler.WebDavManager
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.ZipUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

internal interface BackupStorageGateway {
    fun decodeWebDavConfig(): WebDavConfig?
    fun encodeWebDavConfig(config: WebDavConfig)
    fun removeOrphanedServerProfiles(): Int?
    fun backupAllToDirectory(dir: String): Long
    fun restoreAllFromDirectory(dir: String): Long
    fun decodeAllServerList(): List<String>
    fun decodeServerConfig(guid: String): ProfileItem?
    fun notifyRestored()
}

internal object MmkvBackupStorageGateway : BackupStorageGateway {
    override fun decodeWebDavConfig(): WebDavConfig? = MmkvManager.decodeWebDavConfig()

    override fun encodeWebDavConfig(config: WebDavConfig) {
        MmkvManager.encodeWebDavConfig(config)
    }

    override fun removeOrphanedServerProfiles(): Int? = MmkvManager.removeOrphanedServerProfiles()

    override fun backupAllToDirectory(dir: String): Long = MMKV.backupAllToDirectory(dir)

    override fun restoreAllFromDirectory(dir: String): Long = MMKV.restoreAllFromDirectory(dir)

    override fun decodeAllServerList(): List<String> = MmkvManager.decodeAllServerList()

    override fun decodeServerConfig(guid: String): ProfileItem? = MmkvManager.decodeServerConfig(guid)

    override fun notifyRestored() {
        SettingsChangeManager.makeSetupGroupTab()
        SettingsChangeManager.makeRestartService()
    }
}

internal fun countDecodedProfiles(
    guids: List<String>,
    decodeProfile: (String) -> ProfileItem?,
): Int {
    return guids.count { guid ->
        val profile = decodeProfile(guid) ?: return@count false
        // Guard against Gson UnsafeAllocator leaving a non-null enum field null if fields were stripped.
        @Suppress("SENSELESS_COMPARISON")
        profile.configType != null
    }
}

class BackupViewModel internal constructor(
    application: Application,
    private val storageGateway: BackupStorageGateway,
    private val onToastSuccess: ((Int) -> Unit)? = null,
    private val onToastError: ((Int) -> Unit)? = null,
    private val onLogError: ((String, Throwable?) -> Unit)? = null,
) : BaseViewModel(application) {

    constructor(application: Application) : this(application, MmkvBackupStorageGateway)

    private val _webDavConfig = MutableStateFlow(storageGateway.decodeWebDavConfig())
    val webDavConfig: StateFlow<WebDavConfig?> = _webDavConfig.asStateFlow()

    sealed interface BackupViewModelEvent : ViewModelEvent {
        data class ShareFile(val filePath: String) : BackupViewModelEvent
        object RestoreSuccess : BackupViewModelEvent
    }

    private fun emitSuccessToast(resId: Int) {
        onToastSuccess?.invoke(resId) ?: toastSuccess(resId)
    }

    private fun emitErrorToast(resId: Int) {
        onToastError?.invoke(resId) ?: toastError(resId)
    }

    private fun emitLogError(message: String, error: Throwable? = null) {
        val override = onLogError
        if (override != null) {
            override(message, error)
        } else if (error != null) {
            LogUtil.e(AppConfig.TAG, message, error)
        } else {
            LogUtil.e(AppConfig.TAG, message)
        }
    }

    fun saveWebDavConfig(config: WebDavConfig) {
        storageGateway.encodeWebDavConfig(config)
        _webDavConfig.value = config
        emitSuccessToast(R.string.toast_success)
    }

    fun cleanupProfileStorage() {
        launchLoading {
            try {
                val removed = withContext(Dispatchers.IO) {
                    storageGateway.removeOrphanedServerProfiles()
                }
                if (removed == null) {
                    emitErrorToast(R.string.toast_profile_storage_cleanup_skipped)
                } else {
                    toastSuccess(getString(R.string.toast_profile_storage_cleanup, removed))
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to clean up profile storage", e)
                emitErrorToast(R.string.toast_failure)
            }
        }
    }

    fun generateBackupFileName(appName: String): String {
        val dateFormatted = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss",
            Locale.getDefault()
        ).format(System.currentTimeMillis())
        return "${appName}_${dateFormatted}.zip"
    }

    fun shareBackup(cacheDir: File, appName: String) {
        launchLoading {
            val ret = backupConfigurationToCache(cacheDir, appName)
            if (ret.first) {
                _viewModelEvent.send(BackupViewModelEvent.ShareFile(ret.second))
            } else {
                toastError(R.string.toast_failure)
            }
        }
    }

    fun exportBackupToUri(cacheDir: File, appName: String, targetUri: Uri) {
        launchLoading {
            withContext(Dispatchers.IO) {
                var cacheFile: File? = null
                try {
                    val ret = backupConfigurationToCache(cacheDir, appName)
                    if (!ret.first) {
                        toastError(R.string.toast_failure)
                        return@withContext
                    }
                    cacheFile = File(ret.second)
                    app.contentResolver.openOutputStream(targetUri)?.use { output ->
                        cacheFile.inputStream().use { input ->
                            input.copyTo(output)
                        }
                    } ?: throw IOException("Unable to open output stream for targetUri: $targetUri")

                    toastSuccess(R.string.toast_success)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Failed to copy backup to Uri", e)
                    toastError(R.string.toast_failure)
                } finally {
                    cacheFile?.delete()
                }
            }
        }
    }

    fun restoreFromUri(cacheDir: File, uri: Uri) {
        launchLoading {
            withContext(Dispatchers.IO) {
                var tempFile: File? = null
                try {
                    tempFile = File(cacheDir.absolutePath, "${System.currentTimeMillis()}.zip")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { fileOut ->
                            input.copyTo(fileOut)
                        }
                    } ?: throw IOException("Unable to open input stream for Uri: $uri")

                    val success = performRestore(cacheDir, tempFile)
                    if (success) {
                        emitSuccessToast(R.string.toast_success)
                        _viewModelEvent.send(BackupViewModelEvent.RestoreSuccess)
                    } else {
                        emitErrorToast(R.string.toast_failure)
                    }
                } catch (e: Exception) {
                    emitLogError("Error during file restore from Uri", e)
                    emitErrorToast(R.string.toast_failure)
                } finally {
                    tempFile?.delete()
                }
            }
        }
    }

    fun backupViaWebDav(cacheDir: File, appName: String) {
        val config = _webDavConfig.value
        if (config == null || (config.baseUrl.isEmpty())) {
            toastError(R.string.title_webdav_config_setting_unknown)
            return
        }

        launchLoading {
            var tempFile: File? = null
            try {
                val ret = backupConfigurationToCache(cacheDir, appName)
                if (!ret.first) {
                    toastError(R.string.toast_failure)
                    return@launchLoading
                }

                tempFile = File(ret.second)
                WebDavManager.init(config)

                val ok = try {
                    WebDavManager.uploadFile(tempFile, AppConfig.WEBDAV_BACKUP_FILE_NAME)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "WebDAV upload error", e)
                    false
                }

                if (ok) {
                    toastSuccess(R.string.toast_success)
                } else {
                    toastError(R.string.toast_failure)
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "WebDAV backup error", e)
                toastError(R.string.toast_failure)
            } finally {
                tempFile?.delete()
            }
        }
    }

    fun restoreViaWebDav(cacheDir: File) {
        val config = _webDavConfig.value
        if (config == null || (config.baseUrl.isEmpty())) {
            toastError(R.string.title_webdav_config_setting_unknown)
            return
        }

        launchLoading {
            var target: File? = null
            try {
                target = File(cacheDir, "download_${System.currentTimeMillis()}.zip")
                WebDavManager.init(config)
                val ok = WebDavManager.downloadFile(AppConfig.WEBDAV_BACKUP_FILE_NAME, target)
                if (!ok) {
                    toastError(R.string.toast_failure)
                    return@launchLoading
                }

                if (performRestore(cacheDir, target)) {
                    emitSuccessToast(R.string.toast_success)
                    _viewModelEvent.send(BackupViewModelEvent.RestoreSuccess)
                } else {
                    emitErrorToast(R.string.toast_failure)
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "WebDAV download error", e)
                emitErrorToast(R.string.toast_failure)
            } finally {
                target?.delete()
            }
        }
    }

    private fun backupConfigurationToCache(cacheDir: File, appName: String): Pair<Boolean, String> {
        val dateFormatted = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss",
            Locale.getDefault()
        ).format(System.currentTimeMillis())
        val folderName = "${appName}_$dateFormatted"
        val backupDir = cacheDir.absolutePath + "/$folderName"
        val outputZipFilePath = "${cacheDir.absolutePath}/$folderName.zip"

        val count = storageGateway.backupAllToDirectory(backupDir)
        if (count <= 0) {
            return Pair(false, "")
        }

        return if (ZipUtil.zipFromFolder(backupDir, outputZipFilePath)) {
            Pair(true, outputZipFilePath)
        } else {
            Pair(false, "")
        }
    }

    private suspend fun performRestore(cacheDir: File, zipFile: File): Boolean =
        withContext(Dispatchers.IO) {
            val backupDir = File(cacheDir, "restore_${System.nanoTime()}")
            try {
                if (!ZipUtil.unzipToFolder(zipFile, backupDir.absolutePath)) {
                    return@withContext false
                }

                val count = storageGateway.restoreAllFromDirectory(backupDir.absolutePath)
                if (count <= 0) {
                    return@withContext false
                }

                val decodedCount = countDecodedProfiles(
                    guids = storageGateway.decodeAllServerList(),
                    decodeProfile = storageGateway::decodeServerConfig,
                )
                if (decodedCount <= 0) {
                    emitLogError(
                        "Backup restore imported $count MMKV store(s) but decoded 0 profiles"
                    )
                    return@withContext false
                }

                storageGateway.notifyRestored()
                true
            } finally {
                backupDir.deleteRecursively()
            }
        }
}
