package com.mrk3vin.asistentedelvelde

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var networkText: TextView
    private lateinit var powerSaveText: TextView
    private lateinit var dataSaverSwitch: Switch
    private lateinit var progressBar: ProgressBar
    private lateinit var summaryText: TextView
    private lateinit var appsList: ListView
    private lateinit var appAdapter: AppBatteryAdapter
    private lateinit var connectButton: Button
    private lateinit var refreshButton: Button
    private lateinit var batterySettingsButton: Button
    private lateinit var powerSaveSettingsButton: Button

    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private var batteryService: IBatteryService? = null
    private var bindRequested = false
    private var actionAfterPermission: (() -> Unit)? = null
    private var actionAfterBind: (() -> Unit)? = null
    private var currentDataSaver = false
    private var updatingDataSaverSwitch = false

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(packageName, BatteryUserService::class.java.name)
        ).daemon(false)
            .processNameSuffix("battery")
            .version(BuildConfig.VERSION_CODE)
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        updateShizukuStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        batteryService = null
        bindRequested = false
        updateShizukuStatus()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_SHIZUKU_PERMISSION) {
                val action = actionAfterPermission
                actionAfterPermission = null
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    updateShizukuStatus()
                    action?.let(::withService)
                } else {
                    showStatus(getString(R.string.status_permission_denied))
                }
            }
        }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            batteryService = binder?.let { IBatteryService.Stub.asInterface(it) }
            bindRequested = true
            updateShizukuStatus()
            val action = actionAfterBind
            actionAfterBind = null
            if (batteryService != null) {
                action?.invoke()
            } else {
                showStatus(getString(R.string.status_service_disconnected))
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            batteryService = null
            bindRequested = false
            actionAfterBind = null
            showStatus(getString(R.string.status_service_disconnected))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReporter.install(this)
        setContentView(R.layout.activity_main)
        appsList = findViewById(R.id.appsList)
        val header = LayoutInflater.from(this).inflate(R.layout.header_main, appsList, false)
        appsList.addHeaderView(header, null, false)
        bindViews(header)
        appAdapter = AppBatteryAdapter(this) { app ->
            Toast.makeText(
                this,
                R.string.app_settings_hint,
                Toast.LENGTH_SHORT
            ).show()
            openAppSettings(app.packageNames.first())
        }
        appsList.adapter = appAdapter

        connectButton.setOnClickListener {
            withShizuku { updateShizukuStatus() }
        }
        refreshButton.setOnClickListener {
            withShizuku { loadBatteryUsage() }
        }
        batterySettingsButton.setOnClickListener {
            openBatterySettings()
        }
        powerSaveSettingsButton.setOnClickListener {
            openPowerSaveSettings()
        }
        dataSaverSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!updatingDataSaverSwitch) {
                confirmDataSaverChange(isChecked)
            }
        }

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        updateShizukuStatus()
        CrashReporter.consume(this)?.let(::showCrashDialog)
    }

    override fun onResume() {
        super.onResume()
        updateNetworkStatus()
        readDataSaverSetting()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        if (bindRequested) {
            try {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            } catch (_: Exception) {
            }
        }
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun bindViews(header: View) {
        statusText = header.findViewById(R.id.statusText)
        networkText = header.findViewById(R.id.networkText)
        powerSaveText = header.findViewById(R.id.powerSaveText)
        dataSaverSwitch = header.findViewById(R.id.dataSaverSwitch)
        progressBar = header.findViewById(R.id.progressBar)
        summaryText = header.findViewById(R.id.summaryText)
        connectButton = header.findViewById(R.id.connectButton)
        refreshButton = header.findViewById(R.id.refreshButton)
        batterySettingsButton = header.findViewById(R.id.batterySettingsButton)
        powerSaveSettingsButton = header.findViewById(R.id.powerSaveSettingsButton)
    }

    private fun withShizuku(action: () -> Unit) {
        if (Shizuku.isPreV11()) {
            showStatus(getString(R.string.status_pre_v11))
            return
        }
        if (!Shizuku.pingBinder()) {
            showStatus(getString(R.string.status_shizuku_disconnected))
            return
        }
        try {
            when {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> {
                    withService(action)
                }
                Shizuku.shouldShowRequestPermissionRationale() -> {
                    showStatus(getString(R.string.status_permission_denied))
                }
                else -> {
                    actionAfterPermission = action
                    Shizuku.requestPermission(REQUEST_SHIZUKU_PERMISSION)
                }
            }
        } catch (error: Throwable) {
            showError(error)
        }
    }

    private fun withService(action: () -> Unit) {
        if (batteryService != null) {
            action()
            return
        }
        actionAfterBind = action
        if (bindRequested) return
        try {
            bindRequested = true
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        } catch (error: Throwable) {
            bindRequested = false
            actionAfterBind = null
            showError(error)
        }
    }

    private fun updateShizukuStatus() {
        val connected = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        val permitted = connected && try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        statusText.setText(
            when {
                !connected -> R.string.status_shizuku_disconnected
                !permitted -> R.string.status_permission_required
                else -> R.string.status_ready
            }
        )
    }

    private fun loadBatteryUsage() {
        val service = batteryService ?: run {
            showStatus(getString(R.string.status_service_disconnected))
            return
        }
        setLoading(true)
        summaryText.setText(R.string.loading_battery)
        executor.execute {
            try {
                val output = service.readBatteryStats()
                val packagesOutput = service.listInstalledApps()
                val usage = BatteryStatsParser.parse(output)
                val packages = PackageUidParser.parse(packagesOutput)
                val apps = AppBatteryUsageMapper.map(usage, packages)
                postToMain {
                    setLoading(false)
                    showBatteryUsage(apps, usage.isEmpty())
                }
            } catch (error: Throwable) {
                postToMain {
                    setLoading(false)
                    showError(error)
                }
            }
        }
    }

    private fun showBatteryUsage(apps: List<AppBatteryUsage>, noEstimate: Boolean) {
        appAdapter.submitList(if (noEstimate || apps.isEmpty()) emptyList() else apps)
        when {
            noEstimate -> summaryText.setText(R.string.no_battery_data)
            apps.isEmpty() -> summaryText.setText(R.string.no_apps_found)
            else -> {
                summaryText.text = resources.getQuantityString(
                    R.plurals.battery_summary,
                    apps.size,
                    apps.size
                )
            }
        }
    }

    private fun openAppSettings(packageName: String) {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (error: Throwable) {
            showError(error)
        }
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (error: Throwable) {
            showError(error)
        }
    }

    private fun openPowerSaveSettings() {
        try {
            startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
        } catch (error: Throwable) {
            showError(error)
        }
    }

    private fun confirmDataSaverChange(enabled: Boolean) {
        AlertDialog.Builder(this)
            .setTitle(
                if (enabled) R.string.data_saver_confirm_title
                else R.string.data_saver_disable_confirm_title
            )
            .setMessage(R.string.data_saver_confirm_message)
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                updateDataSaverSwitch(currentDataSaver)
            }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                withShizuku { changeDataSaver(enabled) }
            }
            .show()
    }

    private fun changeDataSaver(enabled: Boolean) {
        val service = batteryService ?: run {
            showStatus(getString(R.string.status_service_disconnected))
            updateDataSaverSwitch(currentDataSaver)
            return
        }
        setLoading(true)
        executor.execute {
            try {
                service.setDataSaver(enabled)
                postToMain {
                    setLoading(false)
                    currentDataSaver = enabled
                    updateDataSaverSwitch(enabled)
                    showStatus(
                        getString(
                            if (enabled) R.string.data_saver_enabled
                            else R.string.data_saver_disabled
                        )
                    )
                }
            } catch (error: Throwable) {
                postToMain {
                    setLoading(false)
                    updateDataSaverSwitch(currentDataSaver)
                    showError(error)
                }
            }
        }
    }

    private fun readDataSaverSetting() {
        currentDataSaver = try {
            Settings.Global.getInt(contentResolver, DATA_SAVER_MODE, 0) == 1
        } catch (_: Exception) {
            false
        }
        updateDataSaverSwitch(currentDataSaver)
    }

    private fun updateDataSaverSwitch(enabled: Boolean) {
        updatingDataSaverSwitch = true
        dataSaverSwitch.isChecked = enabled
        updatingDataSaverSwitch = false
    }

    private fun updateNetworkStatus() {
        val connectivityManager = getSystemService(ConnectivityManager::class.java)
        networkText.setText(
            when {
                connectivityManager.activeNetwork == null -> R.string.network_unavailable
                connectivityManager.isActiveNetworkMetered -> R.string.network_mobile
                else -> R.string.network_wifi
            }
        )
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        powerSaveText.setText(
            if (powerManager.isPowerSaveMode) R.string.power_save_enabled
            else R.string.power_save_disabled
        )
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        connectButton.isEnabled = !loading
        refreshButton.isEnabled = !loading
        batterySettingsButton.isEnabled = !loading
        powerSaveSettingsButton.isEnabled = !loading
        dataSaverSwitch.isEnabled = !loading
    }

    private fun postToMain(action: () -> Unit) {
        mainHandler.post {
            if (!isDestroyed) action()
        }
    }

    private fun showStatus(message: String) {
        statusText.text = message
    }

    private fun showCrashDialog(crash: String) {
        val preview = if (crash.length > 6_000) crash.takeLast(6_000) else crash
        val message = TextView(this).apply {
            text = preview
            setTextIsSelectable(true)
            setPadding(24, 16, 24, 16)
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (480 * resources.displayMetrics.density).toInt()
            )
            addView(message)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.crash_title)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showError(error: Throwable) {
        val message = error.message?.takeIf { it.isNotBlank() }
            ?: error.javaClass.simpleName
        showStatus(getString(R.string.error_message, message))
        CrashReporter.record(this, error)
        if (error is Error) {
            showCrashDialog(error.stackTraceToString())
        }
    }

    private companion object {
        const val REQUEST_SHIZUKU_PERMISSION = 1001
        const val DATA_SAVER_MODE = "data_saver_mode"
    }
}
