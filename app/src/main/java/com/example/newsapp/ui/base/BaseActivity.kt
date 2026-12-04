package com.example.newsapp.ui.base

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewbinding.ViewBinding
import com.example.newsapp.ui.settings.SettingsRepositoryImpl

abstract class BaseActivity<VB : ViewBinding>(
    private val bindingInflater: (LayoutInflater) -> VB
) : AppCompatActivity() {

    protected lateinit var binding: VB

    // Ghi nhớ tỷ lệ cỡ chữ đã áp dụng cho Activity này để tự động cập nhật khi quay về từ Settings
    private var appliedFontScale: Float = 1.0f

    override fun attachBaseContext(newBase: Context) {
        val savedScale = SettingsRepositoryImpl.getSavedFontScale(newBase)
        appliedFontScale = savedScale
        val config = Configuration(newBase.resources.configuration).apply {
            fontScale = savedScale
        }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Áp dụng chế độ Sáng/Tối đã lưu trước khi khởi tạo giao diện
        SettingsRepositoryImpl.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        binding = bindingInflater(layoutInflater)
        setContentView(binding.root)
        hideSystemBars()
    }

    override fun onResume() {
        super.onResume()
        // Nếu cỡ chữ đã bị thay đổi ở màn Settings, tự động recreate để đồng bộ toàn bộ màn hình
        val currentScale = SettingsRepositoryImpl.getSavedFontScale(this)
        if (currentScale != appliedFontScale) {
            recreate()
            return
        }
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    protected fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    protected fun hideSystemNavigationBar() {
        hideSystemBars()
    }
}
