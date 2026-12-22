package com.novaguard.presentation.applimits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.model.AppLimit
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.CustomSchedule
import com.novaguard.domain.model.ModeSchedule
import com.novaguard.domain.model.SyncResult
import com.novaguard.domain.model.TimeWindow
import com.novaguard.domain.repository.AppLimitsRepository
import com.novaguard.domain.repository.AppLimitsSyncService
import com.novaguard.domain.repository.AppsCatalogRepository
import com.novaguard.domain.model.InstalledAppInfo
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppLimitsViewModel(
    private val repository: AppLimitsRepository,
    private val syncService: AppLimitsSyncService,
    private val appsCatalogRepository: AppsCatalogRepository
) : ViewModel() {

    /** Null while the settings are being loaded from disk. */
    val settings: StateFlow<AppLimitSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Apps installed on the paired child device, to pick from by name and icon. */
    val catalog: StateFlow<List<InstalledAppInfo>> = appsCatalogRepository.observeApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun dismissMessage() {
        _message.value = null
    }

    fun setMasterEnabled(enabled: Boolean) = update { it.copy(masterEnabled = enabled) }

    /** [minutes] of 0 clears the overall device limit. */
    fun setDeviceDailyLimit(minutes: Int) =
        update { it.copy(deviceDailyLimitMinutes = if (minutes <= 0) null else minutes) }

    fun setStudyMode(mode: ModeSchedule) = update { it.copy(studyMode = mode) }

    fun setSleepMode(mode: ModeSchedule) = update { it.copy(sleepMode = mode) }

    fun saveAppLimit(existingId: String?, label: String, packageName: String, minutes: Int) =
        update { current ->
            if (existingId == null) {
                val item = AppLimit(
                    id = UUID.randomUUID().toString(),
                    appLabel = label,
                    packageName = packageName,
                    dailyLimitMinutes = minutes,
                    enabled = true
                )
                current.copy(appLimits = current.appLimits + item)
            } else {
                current.copy(
                    appLimits = current.appLimits.map {
                        if (it.id == existingId) {
                            it.copy(appLabel = label, packageName = packageName, dailyLimitMinutes = minutes)
                        } else {
                            it
                        }
                    }
                )
            }
        }

    fun setAppLimitEnabled(id: String, enabled: Boolean) = update { current ->
        current.copy(appLimits = current.appLimits.map { if (it.id == id) it.copy(enabled = enabled) else it })
    }

    fun removeAppLimit(id: String) = update { current ->
        current.copy(appLimits = current.appLimits.filterNot { it.id == id })
    }

    /**
     * Sets a limit for an app picked from the child device's catalog: [minutes] of 0 blocks it
     * completely (see LimitEvaluator), anything above that is a daily minutes budget. Updates the
     * existing entry for that app if there is one, rather than creating a duplicate.
     */
    fun applyCatalogAppLimit(app: InstalledAppInfo, minutes: Int) = update { current ->
        val existing = current.appLimits.firstOrNull { it.packageName == app.packageName }
        if (existing != null) {
            current.copy(
                appLimits = current.appLimits.map {
                    if (it.id == existing.id) {
                        it.copy(appLabel = app.label, dailyLimitMinutes = minutes, enabled = true)
                    } else it
                }
            )
        } else {
            val item = AppLimit(
                id = UUID.randomUUID().toString(),
                appLabel = app.label,
                packageName = app.packageName,
                dailyLimitMinutes = minutes,
                enabled = true
            )
            current.copy(appLimits = current.appLimits + item)
        }
    }

    /** Clears any limit this app has (it becomes unrestricted again). */
    fun clearCatalogAppLimit(app: InstalledAppInfo) = update { current ->
        current.copy(appLimits = current.appLimits.filterNot { it.packageName == app.packageName })
    }

    fun addSchedule(name: String, days: Set<Int>, window: TimeWindow) = update { current ->
        val item = CustomSchedule(
            id = UUID.randomUUID().toString(),
            name = name,
            days = days,
            window = window,
            enabled = true
        )
        current.copy(customSchedules = current.customSchedules + item)
    }

    fun setScheduleEnabled(id: String, enabled: Boolean) = update { current ->
        current.copy(
            customSchedules = current.customSchedules.map { if (it.id == id) it.copy(enabled = enabled) else it }
        )
    }

    fun removeSchedule(id: String) = update { current ->
        current.copy(customSchedules = current.customSchedules.filterNot { it.id == id })
    }

    private var pushJob: Job? = null

    /**
     * Delivers the saved settings to the child device and reports the real outcome: success only
     * once the child device has confirmed it, never assumed.
     */
    fun pushToChild() {
        val current = settings.value ?: return
        pushJob?.cancel()
        pushJob = viewModelScope.launch {
            _message.value = "Sending to child device..."
            _message.value = describe(syncService.pushSettings(current))
        }
    }

    /** Pushes after a short pause, so a burst of toggles (e.g. dragging a slider) sends once. */
    private fun schedulePush() {
        pushJob?.cancel()
        pushJob = viewModelScope.launch {
            delay(PUSH_DEBOUNCE_MS)
            val current = settings.value ?: return@launch
            _message.value = describe(syncService.pushSettings(current))
        }
    }

    private fun describe(result: SyncResult): String = when (result) {
        SyncResult.Success -> "Done: applied on the child device."
        is SyncResult.Unavailable -> result.reason
        is SyncResult.Failure -> "Did not work: ${result.message}"
    }

    private fun update(transform: (AppLimitSettings) -> AppLimitSettings) {
        viewModelScope.launch {
            try {
                repository.update(transform)
                schedulePush()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Could not save settings: ${e.message ?: "unknown error"}"
            }
        }
    }

    private companion object {
        const val PUSH_DEBOUNCE_MS = 700L
    }
}
