package com.wisdomtower.academy

/**
 * ONE MASTER SWITCH for screenshot / screen recording protection (FLAG_SECURE).
 * Full guide for agents: docs/FLAG_SECURE_GUIDE.md
 *
 * true  = RELEASE MODE. Protected screens (readers, exams, flashcards, notes, videos, competition exam) block
 *         screenshots and recording. Home, onboarding, My Status, login, update and everything else stay open.
 * false = MARKETING MODE. Nothing is protected, the owner can record any screen.
 *
 * To change the mode, edit ONLY the value below and ship a build. Do not touch the other files.
 */
object ScreenProtection {
    const val ENABLED: Boolean = false
}
