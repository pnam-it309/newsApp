package com.example.newsapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

// Phối màu cho chế độ Tối (Dark mode) trong Compose
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

// Phối màu cho chế độ Sáng (Light mode) trong Compose
private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

// Composable Theme bọc ngoài giao diện Jetpack Compose của ứng dụng
@Composable
fun NewsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // Tự động phát hiện theme hệ thống
    dynamicColor: Boolean = true, // Hỗ trợ Dynamic Color (Material You) trên Android 12 trở lên
    content: @Composable () -> Unit
) {
    // Xác định bộ màu dựa trên phiên bản Android và chế độ sáng/tối
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Áp dụng MaterialTheme cho toàn bộ nội dung content
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
