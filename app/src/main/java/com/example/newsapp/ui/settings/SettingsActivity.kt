package com.example.newsapp.ui.settings

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.newsapp.R
import com.example.newsapp.databinding.ActivitySettingsBinding
import com.example.newsapp.ui.base.BaseActivity
import com.example.newsapp.ui.main.MainActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.launch

// Màn hình Cài đặt ứng dụng: Giao diện, Cỡ chữ, Mạng & Tải xuống, Thông báo và Giới thiệu
class SettingsActivity : BaseActivity<ActivitySettingsBinding>(ActivitySettingsBinding::inflate) {

    private val viewModel: SettingsViewModel by viewModels()

    // Cờ tránh kích hoạt lại listener của Switch/Slider khi đang đồng bộ UI từ StateFlow
    private var isRenderingState = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        styleSwitches()
        setupListeners()
        // Thiết lập thanh điều hướng 3 tab dùng chung (Settings đang chọn), chạm lại cuộn lên đầu trang
        setupMainBottomNavigation(
            bottomNav = binding.includedBottomNav,
            currentTab = BottomNavTab.SETTINGS,
            onReselectCurrent = { binding.scrollSettings.smoothScrollTo(0, 0) }
        )
        observeUiState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadSettings()
    }

    // Đồng bộ màu nút gạt Switch theo bảng màu xanh chủ đạo
    private fun styleSwitches() {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        val trackColors = intArrayOf(
            ContextCompat.getColor(this, R.color.primary_green),
            ContextCompat.getColor(this, R.color.settings_switch_track_off)
        )
        val trackTint = ColorStateList(states, trackColors)
        val thumbTint = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.white))

        listOf(binding.switchWifiOnly, binding.switchBreakingAlerts).forEach { switchView ->
            switchView.trackTintList = trackTint
            switchView.thumbTintList = thumbTint
        }
    }

    // Đăng ký toàn bộ sự kiện tương tác người dùng trên màn hình Settings
    private fun setupListeners() {
        with(binding) {
            // Nút quay lại trên thanh tiêu đề chuyển thẳng về Trang chủ không hiệu ứng trượt
            btnBack.setOnClickListener { navigateToTabActivity(MainActivity::class.java) }

            // Chọn chế độ giao diện (Light / Dark / System)
            cardThemeLight.setOnClickListener { viewModel.onThemeSelected(AppThemeMode.LIGHT) }
            cardThemeDark.setOnClickListener { viewModel.onThemeSelected(AppThemeMode.DARK) }
            cardThemeSystem.setOnClickListener { viewModel.onThemeSelected(AppThemeMode.SYSTEM) }

            // Thanh trượt và nhãn chọn kích thước chữ
            sliderTextSize.addOnChangeListener { _, value, fromUser ->
                if (fromUser && !isRenderingState) {
                    viewModel.onTextSizeSelected(TextSizeOption.fromSliderIndex(value.toInt()))
                }
            }
            tvLabelSmall.setOnClickListener { viewModel.onTextSizeSelected(TextSizeOption.SMALL) }
            tvTextSizeSmallA.setOnClickListener { viewModel.onTextSizeSelected(TextSizeOption.SMALL) }
            tvLabelDefault.setOnClickListener { viewModel.onTextSizeSelected(TextSizeOption.DEFAULT) }
            tvLabelLarge.setOnClickListener { viewModel.onTextSizeSelected(TextSizeOption.LARGE) }
            tvTextSizeLargeA.setOnClickListener { viewModel.onTextSizeSelected(TextSizeOption.LARGE) }

            // Chỉ tải xuống qua Wi-Fi
            rowWifiOnly.setOnClickListener { switchWifiOnly.toggle() }
            switchWifiOnly.setOnCheckedChangeListener { _, isChecked ->
                if (!isRenderingState) viewModel.onWifiOnlyToggled(isChecked)
            }

            // Số tệp tải đồng thời tối đa
            val openMaxDownloadsDialog = View.OnClickListener { showMaxDownloadsDialog() }
            rowMaxDownloads.setOnClickListener(openMaxDownloadsDialog)
            btnMaxDownloads.setOnClickListener(openMaxDownloadsDialog)

            // Chọn vị trí lưu trữ
            rowStorageLocation.setOnClickListener { showStorageLocationDialog() }

            // Bật / tắt cảnh báo tin nóng
            rowBreakingAlerts.setOnClickListener { switchBreakingAlerts.toggle() }
            switchBreakingAlerts.setOnCheckedChangeListener { _, isChecked ->
                if (!isRenderingState) viewModel.onBreakingAlertsToggled(isChecked)
            }

            // Điều khoản dịch vụ & Chính sách bảo mật
            rowTermsOfService.setOnClickListener {
                showInfoDialog(
                    titleResId = R.string.settings_terms_title,
                    contentResId = R.string.settings_terms_content
                )
            }
            rowPrivacyPolicy.setOnClickListener {
                showInfoDialog(
                    titleResId = R.string.settings_privacy_title,
                    contentResId = R.string.settings_privacy_content
                )
            }
        }
    }

    // Lắng nghe trạng thái từ SettingsViewModel theo vòng đời Activity
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> renderUiState(state) }
            }
        }
    }

    // Cập nhật toàn bộ giao diện theo SettingsUiState
    private fun renderUiState(state: SettingsUiState) {
        isRenderingState = true
        try {
            updateThemeSelectionUi(state.themeMode)
            updateTextSizeUi(state.textSize)

            updateSwitchChecked(binding.switchWifiOnly, state.wifiOnlyEnabled)
            updateSwitchChecked(binding.switchBreakingAlerts, state.breakingAlertsEnabled)

            binding.tvMaxDownloadsValue.text = formatFilesCount(state.maxConcurrentDownloads)

            val storageLabel = getString(
                when (state.storageLocation) {
                    StorageLocationOption.INTERNAL -> R.string.settings_storage_internal
                    StorageLocationOption.EXTERNAL -> R.string.settings_storage_external
                }
            )
            binding.tvStorageSubtitle.text = getString(
                R.string.settings_storage_location_format,
                storageLabel,
                state.availableStorageGb
            )

            binding.tvAppVersionValue.text = state.appVersion
        } finally {
            isRenderingState = false
        }

        // Hiển thị thông báo phản hồi nếu có
        state.userMessage?.let { msg ->
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserMessage()
        }

        // Tái tạo Activity khi người dùng thay đổi cỡ chữ để áp dụng fontScale ngay lập tức
        if (state.shouldRecreateForTextSize) {
            viewModel.onTextSizeRecreated()
            recreate()
        }
    }

    private fun updateSwitchChecked(switchView: SwitchMaterial, checked: Boolean) {
        if (switchView.isChecked != checked) {
            switchView.isChecked = checked
        }
    }

    // Cập nhật kiểu viền, nền và chấm xanh cho 3 thẻ Theme (Light / Dark / System)
    private fun updateThemeSelectionUi(selectedMode: AppThemeMode) {
        with(binding) {
            applyThemeCardStyle(
                card = cardThemeLight,
                dot = dotThemeLight,
                label = tvThemeLightLabel,
                isSelected = selectedMode == AppThemeMode.LIGHT
            )
            applyThemeCardStyle(
                card = cardThemeDark,
                dot = dotThemeDark,
                label = tvThemeDarkLabel,
                isSelected = selectedMode == AppThemeMode.DARK
            )
            applyThemeCardStyle(
                card = cardThemeSystem,
                dot = dotThemeSystem,
                label = tvThemeSystemLabel,
                isSelected = selectedMode == AppThemeMode.SYSTEM
            )
        }
    }

    private fun applyThemeCardStyle(
        card: MaterialCardView,
        dot: View,
        label: TextView,
        isSelected: Boolean
    ) {
        val bgColor = ContextCompat.getColor(
            this,
            if (isSelected) R.color.settings_theme_selected_bg else R.color.settings_theme_unselected_bg
        )
        val strokeColor = ContextCompat.getColor(
            this,
            if (isSelected) R.color.settings_theme_selected_stroke else R.color.settings_theme_unselected_stroke
        )
        val labelColor = ContextCompat.getColor(
            this,
            if (isSelected) R.color.settings_section_title else R.color.text_secondary
        )

        card.setCardBackgroundColor(bgColor)
        card.strokeColor = strokeColor
        card.strokeWidth = dpToPx(if (isSelected) 1.5f else 1f)
        dot.isVisible = isSelected
        label.setTextColor(labelColor)
        label.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
    }

    // Cập nhật vị trí thanh trượt và làm nổi bật nhãn cỡ chữ đang chọn
    private fun updateTextSizeUi(selectedSize: TextSizeOption) {
        val targetValue = selectedSize.sliderIndex.toFloat()
        if (binding.sliderTextSize.value != targetValue) {
            binding.sliderTextSize.value = targetValue
        }

        val activeColor = ContextCompat.getColor(this, R.color.settings_section_title)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_muted)

        val labelMap = mapOf(
            TextSizeOption.SMALL to binding.tvLabelSmall,
            TextSizeOption.DEFAULT to binding.tvLabelDefault,
            TextSizeOption.LARGE to binding.tvLabelLarge
        )
        labelMap.forEach { (option, textView) ->
            val isSelected = option == selectedSize
            textView.setTextColor(if (isSelected) activeColor else inactiveColor)
            textView.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    // Hộp thoại chọn số lượng tệp tải đồng thời tối đa
    private fun showMaxDownloadsDialog() {
        val options = intArrayOf(1, 2, 3, 5)
        val labels = options.map { formatFilesCount(it) }.toTypedArray()
        val currentIndex = options.indexOf(viewModel.uiState.value.maxConcurrentDownloads)
            .coerceAtLeast(0)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_dialog_max_downloads_title)
            .setSingleChoiceItems(labels, currentIndex) { dialog, which ->
                viewModel.onMaxConcurrentDownloadsSelected(options[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.modal_close, null)
            .show()
    }

    // Hộp thoại chọn vị trí lưu trữ tải xuống
    private fun showStorageLocationDialog() {
        val options = arrayOf(StorageLocationOption.INTERNAL, StorageLocationOption.EXTERNAL)
        val labels = arrayOf(
            getString(R.string.settings_storage_internal),
            getString(R.string.settings_storage_external)
        )
        val currentIndex = options.indexOf(viewModel.uiState.value.storageLocation)
            .coerceAtLeast(0)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_dialog_storage_title)
            .setSingleChoiceItems(labels, currentIndex) { dialog, which ->
                viewModel.onStorageLocationSelected(options[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.modal_close, null)
            .show()
    }

    // Hộp thoại hiển thị thông tin Điều khoản dịch vụ / Chính sách bảo mật
    private fun showInfoDialog(titleResId: Int, contentResId: Int) {
        MaterialAlertDialogBuilder(this)
            .setTitle(titleResId)
            .setMessage(contentResId)
            .setPositiveButton(R.string.settings_dialog_ok, null)
            .show()
    }

    private fun formatFilesCount(count: Int): String =
        if (count == 1) {
            getString(R.string.settings_max_downloads_file_singular)
        } else {
            getString(R.string.settings_max_downloads_files_format, count)
        }

    private fun dpToPx(dp: Float): Int = (dp * resources.displayMetrics.density).toInt()
}
