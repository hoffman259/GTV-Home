package com.gtvhome.launcher.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gtvhome.launcher.data.AppInfo
import com.gtvhome.launcher.data.AppRepository
import com.gtvhome.launcher.data.AppUpdater
import com.gtvhome.launcher.data.LauncherSettings
import com.gtvhome.launcher.data.NationalParkPhoto
import com.gtvhome.launcher.data.NationalParkPhotos
import com.gtvhome.launcher.data.PreferencesManager
import com.gtvhome.launcher.data.SeasonSyncItem
import com.gtvhome.launcher.data.SeasonSyncRepository
import com.gtvhome.launcher.data.ServiceHubData
import com.gtvhome.launcher.data.TileStyle
import com.gtvhome.launcher.data.UpdateState
import com.gtvhome.launcher.service.LauncherOverrideService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class GtvHomeViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val prefsManager = PreferencesManager(application)
    private val appUpdater = AppUpdater(application)
    private val seasonSyncRepository = SeasonSyncRepository(application)

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    val settings: StateFlow<LauncherSettings> = prefsManager.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherSettings()
    )

    val visibleApps: StateFlow<List<AppInfo>> = combine(_allApps, settings) { apps, cfg ->
        val filtered = apps.filter { app ->
            !cfg.hiddenPackages.contains(app.packageName) &&
                (!cfg.streamingOnly || app.isStreamingService)
        }
        if (cfg.customOrder.isEmpty()) {
            filtered
        } else {
            val orderIndex = cfg.customOrder.withIndex().associate { it.value to it.index }
            filtered.sortedWith(
                compareBy<AppInfo> { orderIndex[it.packageName] ?: Int.MAX_VALUE }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private var playlist: List<NationalParkPhoto> = NationalParkPhotos.all.shuffled()
    private val _photoIndex = MutableStateFlow(0)

    val currentPhoto: StateFlow<NationalParkPhoto> = _photoIndex.map { idx ->
        playlist[idx.mod(playlist.size)]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = playlist.first()
    )

    val nextPhoto: StateFlow<NationalParkPhoto> = _photoIndex.map { idx ->
        playlist[(idx + 1).mod(playlist.size)]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = playlist[1.mod(playlist.size)]
    )

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showManageApps = MutableStateFlow(false)
    val showManageApps: StateFlow<Boolean> = _showManageApps.asStateFlow()

    private val _contextMenuApp = MutableStateFlow<AppInfo?>(null)
    val contextMenuApp: StateFlow<AppInfo?> = _contextMenuApp.asStateFlow()

    private val _activeServiceHub = MutableStateFlow<ServiceHubData?>(null)
    val activeServiceHub: StateFlow<ServiceHubData?> = _activeServiceHub.asStateFlow()

    private val _movingPackageName = MutableStateFlow<String?>(null)
    val movingPackageName: StateFlow<String?> = _movingPackageName.asStateFlow()

    private val _isViewingPhoto = MutableStateFlow(false)
    val isViewingPhoto: StateFlow<Boolean> = _isViewingPhoto.asStateFlow()

    private val _lastFocusedPackageName = MutableStateFlow<String?>(null)
    val lastFocusedPackageName: StateFlow<String?> = _lastFocusedPackageName.asStateFlow()

    private val _focusRestoreTick = MutableStateFlow(0)
    val focusRestoreTick: StateFlow<Int> = _focusRestoreTick.asStateFlow()

    private val _settingsFocusTick = MutableStateFlow(0)
    val settingsFocusTick: StateFlow<Int> = _settingsFocusTick.asStateFlow()

    private val _overrideServiceActive = MutableStateFlow(false)
    val overrideServiceActive: StateFlow<Boolean> = _overrideServiceActive.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private var slideshowJob: Job? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    init {
        refreshApps()
        refreshSystemStatus()
        refreshSeasonSync()
        registerPackageReceiver()
        observeShuffleSetting()
        observeSlideshowInterval()
        observeOverrideSetting()
    }

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        getApplication<Application>().registerReceiver(packageReceiver, filter)
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _allApps.value = appRepository.loadInstalledApps()
        }
    }

    fun refreshSystemStatus() {
        val app = getApplication<Application>()
        _overrideServiceActive.value = LauncherOverrideService.isAccessibilityServiceEnabled(app)
    }

    fun refreshSeasonSync() {
        viewModelScope.launch {
            seasonSyncRepository.refreshLibrary()
            // If a Service Hub is currently open, refresh its items in place
            val currentHub = _activeServiceHub.value
            if (currentHub != null) {
                val updated = seasonSyncRepository.getServiceHubForApp(currentHub.app)
                if (updated != null) {
                    _activeServiceHub.value = updated
                }
            }
        }
    }

    fun onActivityResumed() {
        refreshApps()
        refreshSystemStatus()
        refreshSeasonSync()
        if (_showSettings.value) {
            _settingsFocusTick.value = _settingsFocusTick.value + 1
        } else if (!_showManageApps.value && _contextMenuApp.value == null && !_isViewingPhoto.value && _activeServiceHub.value == null) {
            _focusRestoreTick.value = _focusRestoreTick.value + 1
        }
    }

    private fun observeOverrideSetting() {
        viewModelScope.launch {
            settings.map { it.overrideStockLauncher }
                .distinctUntilChanged()
                .collect { enabled ->
                    LauncherOverrideService.setOverrideEnabled(getApplication(), enabled)
                }
        }
    }

    private fun observeShuffleSetting() {
        viewModelScope.launch {
            settings.map { it.shufflePhotos }
                .distinctUntilChanged()
                .collect { shuffle ->
                    val current = playlist[_photoIndex.value.mod(playlist.size)]
                    playlist = if (shuffle) {
                        val rest = NationalParkPhotos.all.filter { it != current }.shuffled()
                        listOf(current) + rest
                    } else {
                        NationalParkPhotos.all
                    }
                    _photoIndex.value = playlist.indexOf(current).coerceAtLeast(0)
                }
        }
    }

    private fun observeSlideshowInterval() {
        viewModelScope.launch {
            settings.map { it.slideshowIntervalSeconds }
                .distinctUntilChanged()
                .collect { intervalSec ->
                    restartSlideshowTimer(intervalSec)
                }
        }
    }

    private fun restartSlideshowTimer(intervalSeconds: Int) {
        slideshowJob?.cancel()
        slideshowJob = viewModelScope.launch {
            while (true) {
                delay(intervalSeconds * 1000L)
                _photoIndex.value = (_photoIndex.value + 1).mod(playlist.size)
            }
        }
    }

    fun advancePhoto() {
        _photoIndex.value = (_photoIndex.value + 1).mod(playlist.size)
        restartSlideshowTimer(settings.value.slideshowIntervalSeconds)
    }

    fun setViewingPhoto(viewing: Boolean) {
        _isViewingPhoto.value = viewing
    }

    fun exitPhotoView() {
        _isViewingPhoto.value = false
        requestRestoreFocus()
    }

    fun increaseButtonSize() {
        viewModelScope.launch {
            val next = ((settings.value.buttonScale + PreferencesManager.SCALE_STEP) * 10f).roundToInt() / 10f
            prefsManager.setButtonScale(next)
        }
    }

    fun decreaseButtonSize() {
        viewModelScope.launch {
            val next = ((settings.value.buttonScale - PreferencesManager.SCALE_STEP) * 10f).roundToInt() / 10f
            prefsManager.setButtonScale(next)
        }
    }

    fun toggleTileStyle() {
        viewModelScope.launch {
            val next = if (settings.value.tileStyle == TileStyle.BANNER) TileStyle.SQUARE else TileStyle.BANNER
            prefsManager.setTileStyle(next)
        }
    }

    fun nextSlideshowInterval() {
        viewModelScope.launch {
            val presets = PreferencesManager.INTERVAL_PRESETS
            val current = settings.value.slideshowIntervalSeconds
            val idx = presets.indexOfFirst { it >= current }.let { if (it == -1) presets.lastIndex else it }
            val nextIdx = (idx + 1).coerceAtMost(presets.lastIndex)
            prefsManager.setSlideshowIntervalSeconds(presets[nextIdx])
        }
    }

    fun previousSlideshowInterval() {
        viewModelScope.launch {
            val presets = PreferencesManager.INTERVAL_PRESETS
            val current = settings.value.slideshowIntervalSeconds
            val idx = presets.indexOfLast { it <= current }.let { if (it == -1) 0 else it }
            val prevIdx = (idx - 1).coerceAtLeast(0)
            prefsManager.setSlideshowIntervalSeconds(presets[prevIdx])
        }
    }

    fun increaseDimness() {
        viewModelScope.launch {
            prefsManager.setBackgroundDimPercent(settings.value.backgroundDimPercent + 5)
        }
    }

    fun decreaseDimness() {
        viewModelScope.launch {
            prefsManager.setBackgroundDimPercent(settings.value.backgroundDimPercent - 5)
        }
    }

    fun setShufflePhotos(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setShufflePhotos(enabled) }
    }

    fun setShowParkCaption(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setShowParkCaption(enabled) }
    }

    fun setShowAppLabels(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setShowAppLabels(enabled) }
    }

    fun setStreamingOnly(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setStreamingOnly(enabled) }
    }

    fun toggleOverrideStockLauncher(context: Context) {
        viewModelScope.launch {
            val newEnabled = !settings.value.overrideStockLauncher
            LauncherOverrideService.setOverrideEnabled(context, newEnabled)
            prefsManager.setOverrideStockLauncher(newEnabled)
            refreshSystemStatus()
            if (newEnabled && !LauncherOverrideService.isAccessibilityServiceEnabled(context)) {
                openAccessibilitySettings(context)
            }
        }
    }

    fun openAccessibilitySettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openDefaultHomeSettings(context)
        }
    }

    fun handleUpdateAction() {
        when (val current = _updateState.value) {
            is UpdateState.Checking, is UpdateState.Downloading -> return
            is UpdateState.ReadyToInstall -> {
                runCatching { appUpdater.launchInstaller(current.apkFile) }
                    .onFailure { _updateState.value = UpdateState.Error(it.message ?: "Installer error") }
            }
            is UpdateState.Available -> {
                viewModelScope.launch {
                    _updateState.value = UpdateState.Downloading(current.latestVersion, 0)
                    val result = appUpdater.downloadApk(
                        latestVersion = current.latestVersion,
                        downloadUrl = current.downloadUrl,
                        onProgress = { pct ->
                            _updateState.value = UpdateState.Downloading(current.latestVersion, pct)
                        }
                    )
                    result.onSuccess { file ->
                        _updateState.value = UpdateState.ReadyToInstall(current.latestVersion, file)
                        runCatching { appUpdater.launchInstaller(file) }
                    }.onFailure { err ->
                        _updateState.value = UpdateState.Error(err.message ?: "Download failed")
                    }
                }
            }
            else -> {
                viewModelScope.launch {
                    _updateState.value = UpdateState.Checking
                    _updateState.value = appUpdater.checkForUpdate()
                }
            }
        }
    }

    fun setAppHidden(packageName: String, hidden: Boolean) {
        viewModelScope.launch { prefsManager.setAppHidden(packageName, hidden) }
    }

    fun startMoveMode(packageName: String) {
        _contextMenuApp.value = null
        _showSettings.value = false
        _showManageApps.value = false
        _isViewingPhoto.value = false
        _lastFocusedPackageName.value = packageName
        _movingPackageName.value = packageName
        requestRestoreFocus()
    }

    fun finishMoveMode() {
        _movingPackageName.value = null
        requestRestoreFocus()
    }

    fun moveApp(packageName: String, delta: Int) {
        viewModelScope.launch {
            val currentList = visibleApps.value.map { it.packageName }.toMutableList()
            val index = currentList.indexOf(packageName)
            if (index == -1) return@launch
            val target = (index + delta).coerceIn(0, currentList.lastIndex)
            if (target == index) return@launch
            val item = currentList.removeAt(index)
            currentList.add(target, item)
            prefsManager.setCustomOrder(currentList)
        }
    }

    fun resetAppOrder() {
        viewModelScope.launch { prefsManager.setCustomOrder(emptyList()) }
    }

    fun onAppFocused(packageName: String) {
        _isViewingPhoto.value = false
        _lastFocusedPackageName.value = packageName
    }

    fun requestRestoreFocus() {
        if (!_showSettings.value && !_showManageApps.value && _contextMenuApp.value == null) {
            _focusRestoreTick.value = _focusRestoreTick.value + 1
        }
    }

    fun openSettings() {
        _movingPackageName.value = null
        _contextMenuApp.value = null
        _showManageApps.value = false
        _isViewingPhoto.value = false
        refreshSystemStatus()
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
        requestRestoreFocus()
    }

    fun openManageApps() {
        _showSettings.value = false
        _contextMenuApp.value = null
        _showManageApps.value = true
    }

    fun closeManageApps() {
        _showManageApps.value = false
        requestRestoreFocus()
    }

    fun openContextMenu(app: AppInfo) {
        _movingPackageName.value = null
        _isViewingPhoto.value = false
        _lastFocusedPackageName.value = app.packageName
        _contextMenuApp.value = app
    }

    fun closeContextMenu() {
        _contextMenuApp.value = null
        requestRestoreFocus()
    }

    fun onAppTileClicked(context: Context, app: AppInfo) {
        _lastFocusedPackageName.value = app.packageName
        val hub = seasonSyncRepository.getServiceHubForApp(app)
        if (hub != null && hub.hasAnyItems) {
            _isViewingPhoto.value = false
            _activeServiceHub.value = hub
        } else {
            launchApp(context, app)
        }
    }

    fun closeServiceHub() {
        _activeServiceHub.value = null
        requestRestoreFocus()
    }

    fun launchSeasonSyncItem(item: SeasonSyncItem) {
        val hub = _activeServiceHub.value ?: return
        seasonSyncRepository.launchShowOrApp(hub.app, hub.serviceId, item)
    }

    fun launchApp(context: Context, app: AppInfo) {
        _lastFocusedPackageName.value = app.packageName
        runCatching {
            val intent = Intent(app.launchIntent).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openDefaultHomeSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }
}
