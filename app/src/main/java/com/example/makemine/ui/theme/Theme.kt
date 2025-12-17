package com.example.makemine.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
 
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryColor,
    secondary = SecondaryColor,
    tertiary = TertiaryColor,
    onPrimary = OnPrimary,
    background = PurpleStart,
    onBackground = LightBodyText,
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    secondary = SecondaryColor,
    tertiary = TertiaryColor,
    onPrimary = OnPrimary,
    background = PurpleStart,
    onBackground = LightBodyText,
)

@Composable
fun MakemineTheme(
    darkTheme: Boolean = false, // force light theme per latest spec
    // Dynamic color not required for fixed brand gradients
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = (view.context as? Activity)
            val window = activity?.window
            if (window != null) {
                // Light theme: use subtle purple for status bar, dark icons where readable
                window.statusBarColor = PurpleStart.copy(alpha = 0.35f).toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = {
            // Default global background: Light blue gradient (top-to-bottom)
            val bg = Brush.verticalGradient(
                colors = listOf(LightBlueStart, LightBlueEnd)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg)
            ) {
                content()
            }
        }
    )
}
