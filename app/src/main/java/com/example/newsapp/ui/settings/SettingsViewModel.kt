package com.example.newsapp.ui.settings

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.AndroidViewModel
import com.example.newsapp.BuildConfig
import com.example.newsapp.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Trạng thái toàn bộ màn hình Settings
data class SettingsUiState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val textSize: TextSizeOption = TextSizeOption.DEFAULT,
    val wifiOnlyEnabled: Boolean = true,
    val maxConcurrentDownloads: Int = 3,
    val storageLocation: StorageLocationOption = StorageLocationOption.INTERNAL,
    val availableStorageGb: Double = 30.8,
    val breakingAlertsEnabled: Boolean = true,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val shouldRecreateForTextSize: Boolean = false,
    val userMessage: String? = null
)

// ViewModel quản lý logic và lưu trữ cài đặt cho SettingsActivity
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SettingsRepository = SettingsRepositoryImpl(application)

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    // Đọc toàn bộ cài đặt đã lưu từ SharedPreferences và cập nhật UI State
    fun loadSettings() {
        val storageLocation = repository.getStorageLocation()
        _uiState.update {
            it.copy(
                themeMode = repository.getThemeMode(),
                textSize = repository.getTextSize(),
                wifiOnlyEnabled = repository.isWifiOnlyEnabled(),
                maxConcurrentDownloads = repository.getMaxConcurrentDownloads(),
                storageLocation = storageLocation,
                availableStorageGb = repository.getAvailableStorageGb(storageLocation),
                breakingAlertsEnabled = repository.isBreakingAlertsEnabled(),
                appVersion = BuildConfig.VERSION_NAME
            )
        }
    }

    // Chuyển đổi và lưu chế độ giao diện (Light / Dark / System)
    fun onThemeSelected(mode: AppThemeMode) {
        if (_uiState.value.themeMode == mode) return

        repository.setThemeMode(mode)
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)

        val app = getApplication<Application>()
        val labelRes = when (mode) {
            AppThemeMode.LIGHT -> R.string.settings_theme_light
            AppThemeMode.DARK -> R.string.settings_theme_dark
            AppThemeMode.SYSTEM -> R.string.settings_theme_system
        }
        val msg = app.getString(R.string.settings_msg_theme_updated, app.getString(labelRes))
        _uiState.update { it.copy(themeMode = mode, userMessage = msg) }
    }

    // Lưu mức kích thước chữ mới và yêu cầu tái tạo giao diện để áp dụng fontScale
    fun onTextSizeSelected(option: TextSizeOption) {
        if (_uiState.value.textSize == option) return

        repository.setTextSize(option)
        val app = getApplication<Application>()
        val labelRes = when (option) {
            TextSizeOption.SMALL -> R.string.settings_text_size_small
            TextSizeOption.DEFAULT -> R.string.settings_text_size_default
            TextSizeOption.LARGE -> R.string.settings_text_size_large
        }
        val msg = app.getString(R.string.settings_msg_text_size_updated, app.getString(labelRes))
        _uiState.update {
            it.copy(
                textSize = option,
                shouldRecreateForTextSize = true,
                userMessage = msg
            )
        }
    }

    fun onTextSizeRecreated() {
        _uiState.update { it.copy(shouldRecreateForTextSize = false) }
    }

    // Bật / tắt chế độ chỉ tải xuống qua Wi-Fi
    fun onWifiOnlyToggled(enabled: Boolean) {
        if (_uiState.value.wifiOnlyEnabled == enabled) return

        repository.setWifiOnlyEnabled(enabled)
        val app = getApplication<Application>()
        val msg = app.getString(
            if (enabled) R.string.settings_msg_wifi_only_enabled else R.string.settings_msg_wifi_only_disabled
        )
        _uiState.update { it.copy(wifiOnlyEnabled = enabled, userMessage = msg) }
    }

    // Cập nhật số tệp tải xuống đồng thời tối đa
    fun onMaxConcurrentDownloadsSelected(count: Int) {
        if (_uiState.value.maxConcurrentDownloads == count) return

        repository.setMaxConcurrentDownloads(count)
        val app = getApplication<Application>()
        val countLabel = if (count == 1) {
            app.getString(R.string.settings_max_downloads_file_singular)
        } else {
            app.getString(R.string.settings_max_downloads_files_format, count)
        }
        val msg = app.getString(R.string.settings_msg_max_downloads_updated, countLabel)
        _uiState.update { it.copy(maxConcurrentDownloads = count, userMessage = msg) }
    }

    // Chọn vị trí lưu trữ (Bộ nhớ trong / Bộ nhớ ngoài ứng dụng) và tính lại dung lượng trống
    fun onStorageLocationSelected(location: StorageLocationOption) {
        if (_uiState.value.storageLocation == location) return

        repository.setStorageLocation(location)
        val availableGb = repository.getAvailableStorageGb(location)
        val app = getApplication<Application>()
        val labelRes = when (location) {
            StorageLocationOption.INTERNAL -> R.string.settings_storage_internal
            StorageLocationOption.EXTERNAL -> R.string.settings_storage_external
        }
        val msg = app.getString(R.string.settings_msg_storage_updated, app.getString(labelRes))
        _uiState.update {
            it.copy(
                storageLocation = location,
                availableStorageGb = availableGb,
                userMessage = msg
            )
        }
    }

    // Bật / tắt cảnh báo tin nóng (Breaking news alerts)
    fun onBreakingAlertsToggled(enabled: Boolean) {
        if (_uiState.value.breakingAlertsEnabled == enabled) return

        repository.setBreakingAlertsEnabled(enabled)
        val app = getApplication<Application>()
        val msg = app.getString(
            if (enabled) R.string.settings_msg_alerts_enabled else R.string.settings_msg_alerts_disabled
        )
        _uiState.update { it.copy(breakingAlertsEnabled = enabled, userMessage = msg) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
