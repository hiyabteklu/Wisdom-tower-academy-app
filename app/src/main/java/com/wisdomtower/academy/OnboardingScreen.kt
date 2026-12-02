package com.wisdomtower.academy

import androidx.compose.runtime.Composable

/**
 * Onboarding entry point. The old 5-page grid onboarding was replaced by the swipe-pager `OnboardingV2`
 * (OnboardingV2.kt, docs/SPLASH_ONBOARDING_PLAN.md O1-O3). The signature is unchanged for MainActivity.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onOpenAuth: (() -> Unit)? = null
) {
    OnboardingV2(onFinished = onFinished, onOpenAuth = onOpenAuth)
}

// ---------------------------------------------------------------------------------------------------------------
// First-run flag. Public API used by MainActivity.
// ---------------------------------------------------------------------------------------------------------------

fun hasCompletedOnboarding(context: android.content.Context): Boolean {
    return context.getSharedPreferences("wta_prefs", android.content.Context.MODE_PRIVATE)
        .getBoolean("onboarding_done", false)
}

fun setOnboardingCompleted(context: android.content.Context) {
    context.getSharedPreferences("wta_prefs", android.content.Context.MODE_PRIVATE)
        .edit()
        .putBoolean("onboarding_done", true)
        .apply()
}
