package com.example.newsapp.ui.settings

import android.content.Context
import android.os.StatFs
import androidx.appcompat.app.AppCompatDelegate

// Các chế độ giao diện ứng dụng: Sáng, Tối, Theo hệ thống
enum class AppThemeMode(val nightMode: Int, val prefValue: String) {
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO, "light"),
    DARK(AppCompatDelegate.MODE_NIGHT_YES, "dark"),
    SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, "system");

    companion object {
        fun fromPrefValue(value: String?): AppThemeMode =
            entries.firstOrNull { it.prefValue == value } ?: LIGHT
    }
}

// Các mức kích thước chữ với tỷ lệ fontScale tương ứng
enum class TextSizeOption(val sliderIndex: Int, val fontScale: Float, val prefValue: String) {
    SMALL(0, 0.85f, "small"),
    DEFAULT(1, 1.0f, "default"),
    LARGE(2, 1.15f, "large");

    companion object {
        fun fromPrefValue(value: String?): TextSizeOption =
            entries.firstOrNull { it.prefValue == value } ?: DEFAULT

        fun fromSliderIndex(index: Int): TextSizeOption =
            entries.firstOrNull { it.sliderIndex == index } ?: DEFAULT
    }
}

// Vị trí lưu trữ tệp tải xuống
enum class StorageLocationOption(val prefValue: String) {
    INTERNAL("internal"),
    EXTERNAL("external");

    companion object {
        fun fromPrefValue(value: String?): StorageLocationOption =
            entries.firstOrNull { it.prefValue == value } ?: INTERNAL
    }
}

// Interface định nghĩa các thao tác lưu và đọc cài đặt người dùng
interface SettingsRepository {
    fun getThemeMode(): AppThemeMode
    fun setThemeMode(mode: AppThemeMode)

    fun getTextSize(): TextSizeOption
    fun setTextSize(option: TextSizeOption)

    fun isWifiOnlyEnabled(): Boolean
    fun setWifiOnlyEnabled(enabled: Boolean)

    fun getMaxConcurrentDownloads(): Int
    fun setMaxConcurrentDownloads(count: Int)

    fun getStorageLocation(): StorageLocationOption
    fun setStorageLocation(location: StorageLocationOption)
    fun getAvailableStorageGb(location: StorageLocationOption): Double

    fun isBreakingAlertsEnabled(): Boolean
    fun setBreakingAlertsEnabled(enabled: Boolean)
}

// Triển khai SettingsRepository lưu trữ bền vững bằng SharedPreferences
class SettingsRepositoryImpl(private val context: Context) : SettingsRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getThemeMode(): AppThemeMode =
        AppThemeMode.fromPrefValue(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.prefValue))

    override fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.prefValue).apply()
    }

    override fun getTextSize(): TextSizeOption =
        TextSizeOption.fromPrefValue(prefs.getString(KEY_TEXT_SIZE, TextSizeOption.DEFAULT.prefValue))

    override fun setTextSize(option: TextSizeOption) {
        prefs.edit().putString(KEY_TEXT_SIZE, option.prefValue).apply()
    }

    override fun isWifiOnlyEnabled(): Boolean =
        prefs.getBoolean(KEY_WIFI_ONLY, true)

    override fun setWifiOnlyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
    }

    override fun getMaxConcurrentDownloads(): Int =
        prefs.getInt(KEY_MAX_CONCURRENT_DOWNLOADS, DEFAULT_MAX_DOWNLOADS)

    override fun setMaxConcurrentDownloads(count: Int) {
        prefs.edit().putInt(KEY_MAX_CONCURRENT_DOWNLOADS, count).apply()
    }

    override fun getStorageLocation(): StorageLocationOption =
        StorageLocationOption.fromPrefValue(
            prefs.getString(KEY_STORAGE_LOCATION, StorageLocationOption.INTERNAL.prefValue)
        )

    override fun setStorageLocation(location: StorageLocationOption) {
        prefs.edit().putString(KEY_STORAGE_LOCATION, location.prefValue).apply()
    }

    // Đọc dung lượng bộ nhớ khả dụng thực tế trên thiết bị qua StatFs (quy đổi sang GB)
    override fun getAvailableStorageGb(location: StorageLocationOption): Double {
        return try {
            val targetDir = when (location) {
                StorageLocationOption.INTERNAL -> context.filesDir
                StorageLocationOption.EXTERNAL -> context.getExternalFilesDir(null) ?: context.filesDir
            }
            val statFs = StatFs(targetDir.path)
            val availableGb = statFs.availableBytes / BYTES_PER_GB
            availableGb.coerceAtLeast(0.0)
        } catch (_: Exception) {
            FALLBACK_AVAILABLE_GB
        }
    }

    override fun isBreakingAlertsEnabled(): Boolean =
        prefs.getBoolean(KEY_BREAKING_ALERTS, true)

    override fun setBreakingAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BREAKING_ALERTS, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "newsflash_settings_prefs"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_TEXT_SIZE = "key_text_size"
        private const val KEY_WIFI_ONLY = "key_wifi_only"
        private const val KEY_MAX_CONCURRENT_DOWNLOADS = "key_max_concurrent_downloads"
        private const val KEY_STORAGE_LOCATION = "key_storage_location"
        private const val KEY_BREAKING_ALERTS = "key_breaking_alerts"

        private const val DEFAULT_MAX_DOWNLOADS = 3
        private const val FALLBACK_AVAILABLE_GB = 30.8
        private const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0

        // Hỗ trợ BaseActivity đọc nhanh fontScale trước khi tạo UI
        fun getSavedFontScale(context: Context): Float {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val option = TextSizeOption.fromPrefValue(
                prefs.getString(KEY_TEXT_SIZE, TextSizeOption.DEFAULT.prefValue)
            )
            return option.fontScale
        }

        // Hỗ trợ áp dụng Theme đã lưu ngay khi khởi chạy ứng dụng
        fun applySavedTheme(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = AppThemeMode.fromPrefValue(
                prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.prefValue)
            )
            if (AppCompatDelegate.getDefaultNightMode() != mode.nightMode) {
                AppCompatDelegate.setDefaultNightMode(mode.nightMode)
            }
        }
    }
}
