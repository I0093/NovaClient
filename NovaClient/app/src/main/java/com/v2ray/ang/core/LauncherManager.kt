package com.v2ray.ang.core

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.content.ContextCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.toast
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.handler.SubscriptionUpdater
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.root.RootManager
import com.v2ray.ang.service.CoreProxyOnlyService
import com.v2ray.ang.service.CoreRootService
import com.v2ray.ang.service.CoreVpnService
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils

object LauncherManager {
    internal const val EXTRA_BOOT_START = "extra_boot_start"

    private val bootCallbackLock = Any()
    private var deferredBootCallback: ConnectivityManager.NetworkCallback? = null

    internal var writeIntendedState: (Boolean) -> Unit = MmkvManager::encodeVpnIntendedOn
    internal var sendStopMessage: (Context) -> Unit = {
        MessageHelper.sendMsg2Service(it, AppConfig.MSG_STATE_STOP, "")
    }

    fun startServiceFromToggle(context: Context): Boolean {
        if (MmkvManager.getSelectServer().isNullOrEmpty()) {
            context.toast(R.string.app_tile_first_use)
            return false
        }
        try {
            startContextService(context)
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "LauncherManager: ${e.message}", e)
            context.toast(e.message ?: e.javaClass.simpleName)
            return false
        }
        return true
    }

    fun startService(context: Context, guid: String? = null) {
        LogUtil.i(AppConfig.TAG, "LauncherManager: startService from ${context::class.java.simpleName}")

        if (guid != null) {
            MmkvManager.setSelectServer(guid)
        }

        try {
            startContextService(context)
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "LauncherManager: ${e.message}", e)
            context.toast(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Starts the service on behalf of [com.v2ray.ang.receiver.BootReceiver]. */
    fun startServiceFromBoot(context: Context) {
        LogUtil.i(AppConfig.TAG, "LauncherManager: startServiceFromBoot")
        try {
            startContextService(context, fromBoot = true)
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "LauncherManager: Boot start failed: ${e.message}", e)
        }
    }

    /** Returns true when the device currently has an internet-capable network. */
    fun hasAvailableNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Defers boot start until a network becomes available, or no-ops if cancelled beforehand. */
    fun scheduleDeferredBootStart(context: Context) {
        val appContext = context.applicationContext ?: context
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        synchronized(bootCallbackLock) {
            deferredBootCallback?.let { prev ->
                runCatching { cm.unregisterNetworkCallback(prev) }
                deferredBootCallback = null
            }
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val shouldStart = synchronized(bootCallbackLock) {
                        if (deferredBootCallback !== this) {
                            false
                        } else {
                            deferredBootCallback = null
                            runCatching { cm.unregisterNetworkCallback(this) }
                            true
                        }
                    }
                    if (!shouldStart) return
                    if (MmkvManager.decodeStartOnBoot() && !MmkvManager.getSelectServer().isNullOrEmpty()) {
                        LogUtil.i(AppConfig.TAG, "LauncherManager: Network available, executing deferred boot start")
                        startServiceFromBoot(appContext)
                        SubscriptionUpdater.sync(appContext)
                    }
                }
            }
            deferredBootCallback = callback
            try {
                cm.registerDefaultNetworkCallback(callback)
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "LauncherManager: Failed to register deferred boot callback", e)
                deferredBootCallback = null
            }
        }
    }

    /** Cancels any pending deferred boot start callback. */
    fun cancelDeferredBootStart(context: Context) {
        val appContext = context.applicationContext ?: context
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        synchronized(bootCallbackLock) {
            deferredBootCallback?.let { cb ->
                runCatching { cm.unregisterNetworkCallback(cb) }
                deferredBootCallback = null
                LogUtil.i(AppConfig.TAG, "LauncherManager: Cancelled deferred boot start")
            }
        }
    }

    fun stopService(context: Context) {
        cancelDeferredBootStart(context)
        writeIntendedState(false)
        //context.toast(R.string.toast_services_stop)
        sendStopMessage(context)
    }

    /** Restarts the active daemon without starting a stopped service. */
    fun restartService(context: Context) {
        MessageHelper.sendMsg2Service(context, AppConfig.MSG_STATE_RESTART, "")
    }

    /** Restarts the active daemon, or delegates to the caller's permission-aware start flow. */
    fun restartServiceOrStart(context: Context, startIfStopped: () -> Unit) {
        MessageHelper.sendMsg2ServiceForResult(context, AppConfig.MSG_STATE_RESTART, "") { handled ->
            if (!handled) startIfStopped()
        }
    }

    internal fun hasUsableServer(config: ProfileItem): Boolean =
        config.configType.isComplexType()
            || config.configType == EConfigType.AETHER
            || Utils.isPureIpAddress(config.server.orEmpty())
            || Utils.isValidUrl(config.server)

    @Throws(Exception::class)
    private fun startContextService(context: Context, fromBoot: Boolean = false) {
        cancelDeferredBootStart(context)
        // Note: isRunning check is removed here to avoid loading Native libraries in the UI process.
        // The check is performed in CoreServiceManager when the service starts in the daemon process.

        val guid = MmkvManager.getSelectServer()
            ?: run {
                LogUtil.e(AppConfig.TAG, "LauncherManager: No server selected")
                error(context.getString(R.string.app_tile_first_use))
            }

        val config = MmkvManager.decodeServerConfig(guid)
            ?: run {
                LogUtil.e(AppConfig.TAG, "LauncherManager: Failed to decode server config")
                error(context.getString(R.string.toast_config_file_invalid))
            }

        if (!hasUsableServer(config)) {
            LogUtil.e(AppConfig.TAG, "LauncherManager: Invalid server configuration")
            error(context.getString(R.string.toast_config_file_invalid))
        }

        SettingsManager.refreshRuntimeSocksPort()

        if (config.insecure == true && config.pinnedCA256.isNullOrEmpty()) {
            context.toastError(R.string.toast_allow_insecure_deprecated)
            Utils.setClipboard(context, context.getString(R.string.toast_allow_insecure_deprecated))
        }

        if (MmkvManager.decodeSettingsBool(AppConfig.PREF_PROXY_SHARING)) {
            context.toast(R.string.toast_warning_pref_proxysharing_short)
        }

        val isRootMode = SettingsManager.isRootMode()
        if (isRootMode && !RootManager.isRootAvailable()) {
            LogUtil.e(AppConfig.TAG, "LauncherManager: root mode requires root but none available")
            error(context.getString(R.string.toast_root_required))
        }

        val intent = if (isRootMode) {
            LogUtil.i(AppConfig.TAG, "LauncherManager: Starting Root service")
            Intent(context.applicationContext, CoreRootService::class.java)
        } else if (SettingsManager.isVpnMode()) {
            LogUtil.i(AppConfig.TAG, "LauncherManager: Starting VPN service")
            Intent(context.applicationContext, CoreVpnService::class.java)
        } else {
            LogUtil.i(AppConfig.TAG, "LauncherManager: Starting Proxy service")
            Intent(context.applicationContext, CoreProxyOnlyService::class.java)
        }

        if (fromBoot) {
            intent.putExtra(EXTRA_BOOT_START, true)
        }

        writeIntendedState(true)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: SecurityException) {
            writeIntendedState(false)
            LogUtil.e(AppConfig.TAG, "LauncherManager: Missing permission to start foreground service", e)
            throw IllegalStateException(e.message ?: e.javaClass.simpleName, e)
        } catch (e: RuntimeException) {
            writeIntendedState(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e.javaClass.name == "android.app.ForegroundServiceStartNotAllowedException"
            ) {
                LogUtil.e(AppConfig.TAG, "LauncherManager: Foreground service start not allowed", e)
                throw IllegalStateException(e.message ?: e.javaClass.simpleName, e)
            }
            throw e
        }
    }
}
