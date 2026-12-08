package com.example.newsapp.ui.base

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewbinding.ViewBinding
import com.example.newsapp.R
import com.example.newsapp.databinding.IncludeBottomNavBinding
import com.example.newsapp.ui.downloads.DownloadsActivity
import com.example.newsapp.ui.main.MainActivity
import com.example.newsapp.ui.settings.SettingsActivity
import com.example.newsapp.ui.settings.SettingsRepositoryImpl

abstract class BaseActivity<VB : ViewBinding>(
    private val bindingInflater: (LayoutInflater) -> VB
) : AppCompatActivity() {

    // Các tab chính trên thanh điều hướng cố định phía dưới (dùng chung cho 3 Activity)
    protected enum class BottomNavTab {
        HOME,
        DOWNLOADS,
        SETTINGS
    }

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
        // Tắt hiệu ứng trượt màn hình khi mở tab từ thanh điều hướng dưới cùng
        if (intent?.getBooleanExtra(EXTRA_FROM_BOTTOM_TAB, false) == true) {
            disableTabTransitionAnimation()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        binding = bindingInflater(layoutInflater)
        setContentView(binding.root)
        hideSystemBars()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Tắt hiệu ứng chuyển cảnh khi Activity tab cũ được đưa lên đầu (REORDER_TO_FRONT)
        if (intent.getBooleanExtra(EXTRA_FROM_BOTTOM_TAB, false)) {
            disableTabTransitionAnimation()
        }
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

    // Thiết lập thanh điều hướng 3 tab đồng bộ giữa MainActivity, DownloadsActivity và SettingsActivity
    protected fun setupMainBottomNavigation(
        bottomNav: IncludeBottomNavBinding,
        currentTab: BottomNavTab,
        onReselectCurrent: (() -> Unit)? = null
    ) {
        updateBottomNavStyle(bottomNav, currentTab)

        with(bottomNav) {
            btnNavHome.setOnClickListener {
                if (currentTab == BottomNavTab.HOME) {
                    onReselectCurrent?.invoke()
                } else {
                    navigateToTabActivity(MainActivity::class.java)
                }
            }
            btnNavDownloads.setOnClickListener {
                if (currentTab == BottomNavTab.DOWNLOADS) {
                    onReselectCurrent?.invoke()
                } else {
                    navigateToTabActivity(DownloadsActivity::class.java)
                }
            }
            btnNavSettings.setOnClickListener {
                if (currentTab == BottomNavTab.SETTINGS) {
                    onReselectCurrent?.invoke()
                } else {
                    navigateToTabActivity(SettingsActivity::class.java)
                }
            }
        }

        // Ở tab Downloads/Settings bấm Back sẽ về Home không trượt thanh tab; ở Home bấm Back sẽ thoát ứng dụng
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentTab != BottomNavTab.HOME) {
                    navigateToTabActivity(MainActivity::class.java)
                } else {
                    finishAffinity()
                }
            }
        })
    }

    // Chuyển sang Activity của tab đích mà không chạy hiệu ứng trượt màn hình để thanh tab đứng yên
    protected fun navigateToTabActivity(targetActivity: Class<out Activity>) {
        val tabIntent = Intent(this, targetActivity).apply {
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(EXTRA_FROM_BOTTOM_TAB, true)
        }
        startActivity(tabIntent)
        disableTabTransitionAnimation()
    }

    // Tắt animation chuyển Activity trên cả Android 14+ và các bản Android thấp hơn
    private fun disableTabTransitionAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    // Tô màu xanh và in đậm cho tab đang mở, màu xám cho các tab còn lại
    private fun updateBottomNavStyle(
        bottomNav: IncludeBottomNavBinding,
        activeTab: BottomNavTab
    ) {
        val activeColor = ContextCompat.getColor(this, R.color.primary_green)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_muted)

        with(bottomNav) {
            applySingleTabStyle(imgNavHome, tvNavHome, activeTab == BottomNavTab.HOME, activeColor, inactiveColor)
            applySingleTabStyle(imgNavDownloads, tvNavDownloads, activeTab == BottomNavTab.DOWNLOADS, activeColor, inactiveColor)
            applySingleTabStyle(imgNavSettings, tvNavSettings, activeTab == BottomNavTab.SETTINGS, activeColor, inactiveColor)
        }
    }

    // Cập nhật màu icon và kiểu chữ cho từng nút trên thanh bottom nav
    private fun applySingleTabStyle(
        icon: ImageView,
        label: TextView,
        isActive: Boolean,
        activeColor: Int,
        inactiveColor: Int
    ) {
        val color = if (isActive) activeColor else inactiveColor
        icon.setColorFilter(color)
        label.setTextColor(color)
        label.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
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

    companion object {
        private const val EXTRA_FROM_BOTTOM_TAB = "extra_from_bottom_tab"
    }
}
