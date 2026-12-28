package com.wisdomtower.academy.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// Shared mode-aware popup fills live in WisdomGlass.kt and are used by both Material defaults and custom overlays.

private val DarkColorScheme: androidx.compose.material3.ColorScheme
  get() = darkColorScheme(
    primary = WisdomDarkPalette.cyan,
    background = WisdomDarkPalette.navy,
    surface = WisdomDarkPalette.card,
    onPrimary = WisdomDarkPalette.onCyan,
    onBackground = WisdomDarkPalette.textPrimary,
    onSurface = WisdomDarkPalette.textPrimary,
    surfaceContainerLowest = WisdomPopupFillLow,
    surfaceContainerLow = WisdomPopupFillLow,
    surfaceContainer = WisdomPopupFill,
    surfaceContainerHigh = WisdomPopupFill,
    surfaceContainerHighest = WisdomPopupSurfaceElevated,
    surfaceBright = WisdomPopupSurfaceElevated,
    surfaceDim = WisdomPopupFill
  )

// Day (D1): a real light scheme built from the "Ivory & Navy" palette in Color.kt (deep navy text on ivory, deep teal accent
// with white text on it) and the ivory overlay roles above.
private val LightColorScheme: androidx.compose.material3.ColorScheme
  get() = lightColorScheme(
    primary = WisdomLightPalette.cyan,
    onPrimary = WisdomLightPalette.onCyan,
    secondary = WisdomLightPalette.cyanDark,
    onSecondary = WisdomLightPalette.onCyan,
    background = WisdomLightPalette.navy,
    onBackground = WisdomLightPalette.textPrimary,
    surface = WisdomLightPalette.card,
    onSurface = WisdomLightPalette.textPrimary,
    surfaceVariant = WisdomLightPalette.cardElevated,
    onSurfaceVariant = WisdomLightPalette.muted,
    outline = WisdomLightPalette.muted,
    outlineVariant = WisdomLightPalette.borderWhite,
    error = WisdomLightPalette.rose,
    onError = WisdomLightPalette.onCyan,
    surfaceContainerLowest = WisdomPopupFillLow,
    surfaceContainerLow = WisdomPopupFillLow,
    surfaceContainer = WisdomPopupFill,
    surfaceContainerHigh = WisdomPopupFill,
    surfaceContainerHighest = WisdomPopupSurfaceElevated,
    surfaceBright = WisdomPopupSurfaceElevated,
    surfaceDim = WisdomPopupFill
  )

/**
 * S8: on a tablet or landscape phone, app content is capped at 720 physical dp and centered.
 * Applied outside the UiScale density provider so Compact (0.75) and Mini (0.5) never clip portrait phones.
 */
private val APP_CONTENT_MAX_WIDTH = 720.dp

/**
 * D1 + UI Polish Plan Phase D:
 * - Day / Night / Transparent follows [AppBackground] & [AppThemeMode].
 * - Display Size ([AppUiScale]) is fixed at Medium (0.875) across the app and WebViews.
 * - Preserves system `fontScale` so large-font users still get larger text.
 * - Provides [LocalUiScale], [LocalReduceMotion], and [LocalWisdomGridMetrics] to the entire app tree.
 * - Soft 280 ms veil smooths theme switches without tearing down WebView or tab state.
 */
@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = AppThemeMode.isDark,
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  remember(context) {
    AppUiScale.init(context)
    true
  }

  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  SyncSystemBars(darkTheme)

  val systemDensity = LocalDensity.current
  val uiScale = AppUiScale.selected
  val reduceMotion = rememberReduceMotion()
  val scaledDensity = Density(
    density = systemDensity.density * uiScale.factor,
    fontScale = systemDensity.fontScale
  )

  // Smooth non-destructive veil on theme or display-size switch (keeps WebView & tab state alive)
  var hasInitializedVisual by remember { mutableStateOf(false) }
  val transitionVeil = remember { Animatable(0f) }
  val activeBg = AppBackground.selected
  LaunchedEffect(activeBg, uiScale) {
    if (!hasInitializedVisual) {
      hasInitializedVisual = true
    } else if (!reduceMotion) {
      transitionVeil.snapTo(0.26f)
      transitionVeil.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = WisdomMotion.StandardMs, easing = WisdomMotion.MoveFadeEasing)
      )
    }
  }

  MaterialTheme(colorScheme = colorScheme, typography = Typography) {
    Box(
      modifier = Modifier.fillMaxSize().appBackdrop(),
      contentAlignment = Alignment.TopCenter
    ) { // S8-width-cap in physical dp
      BoxWithConstraints(
        modifier = Modifier
          .widthIn(max = APP_CONTENT_MAX_WIDTH)
          .fillMaxWidth()
          .fillMaxHeight()
      ) {
        val scaledWidth = (maxWidth.value / uiScale.factor).dp
        val gridMetrics = remember(scaledWidth, uiScale) {
          WisdomGridMetrics.fromWidth(scaledWidth, uiScale.factor)
        }
        CompositionLocalProvider(
          LocalDensity provides scaledDensity,
          LocalUiScale provides uiScale,
          LocalReduceMotion provides reduceMotion,
          LocalWisdomGridMetrics provides gridMetrics
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            content()
            if (transitionVeil.value > 0.005f) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .graphicsLayer { alpha = transitionVeil.value }
                  .background(activeBg.base)
              )
            }
          }
        }
      }
    }
  }
}

/**
 * L1 / D1: the status bar and the navigation bar follow Day / Night / Transparent.
 */
@Suppress("DEPRECATION")
@Composable
private fun SyncSystemBars(dark: Boolean) {
  val view = LocalView.current
  if (view.isInEditMode) return
  val barColor = AppBackground.selected.base
  SideEffect {
    val window = view.context.findHostActivity()?.window ?: return@SideEffect
    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(barColor.toArgb()))
    window.statusBarColor = android.graphics.Color.TRANSPARENT
    window.navigationBarColor = android.graphics.Color.TRANSPARENT
    if (android.os.Build.VERSION.SDK_INT >= 28) {
      val attrs = window.attributes
      attrs.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      window.attributes = attrs
    }
    if (android.os.Build.VERSION.SDK_INT >= 29) {
      window.isStatusBarContrastEnforced = false
      window.isNavigationBarContrastEnforced = false
    }
    val controller = WindowCompat.getInsetsController(window, view)
    controller.isAppearanceLightStatusBars = !dark
    controller.isAppearanceLightNavigationBars = !dark
  }
}

private fun Context.findHostActivity(): Activity? {
  var current: Context = this
  while (current is ContextWrapper) {
    if (current is Activity) return current
    current = current.baseContext
  }
  return null
}
