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

abstract class BaseActivity<VB : ViewBinding>(private val bindingInflater: (LayoutInflater) -> VB) :
    AppCompatActivity() {

    // Biến binding để các Activity con kế thừa có thể truy cập view an toàn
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
        // Nếu thiết bị chạy Android 9.0 (API 28) trở lên: cho phép giao diện vẽ tràn lên cả vùng
        // tai thỏ/nốt ruồi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        // Khởi tạo ViewBinding từ layoutInflater được truyền từ Activity con
        binding = bindingInflater(layoutInflater)
        // Gán view gốc của binding làm layout hiển thị chính cho màn hình
        setContentView(binding.root)
        // Ẩn thanh trạng thái và thanh điều hướng để đạt trải nghiệm toàn màn hình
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
        // Khi quay trở lại màn hình, đảm bảo các thanh hệ thống vẫn được ẩn
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Nếu Activity lấy lại tiêu điểm tương tác (ví dụ người dùng vừa đóng bảng thông báo)
        if (hasFocus) {
            // Tiếp tục ẩn lại thanh hệ thống ngay lập tức
            hideSystemBars()
        }
    }

    // Thiết lập chế độ hiển thị toàn màn hình (Edge-to-Edge) và ẩn các thanh hệ thống
    protected fun hideSystemBars() {
        // Tắt tự động chừa lề cho system windows để layout vẽ tràn viền
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Lấy bộ điều khiển WindowInsetsController
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        // Vuốt từ cạnh sẽ hiện tạm thời các thanh hệ thống rồi tự ẩn lại sau vài giây
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        // Ẩn cả status bar và navigation bar
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    // Hàm phụ trợ cho Activity con muốn gọi ẩn thanh điều hướng
    protected fun hideSystemNavigationBar() {
        hideSystemBars()
    }
}
