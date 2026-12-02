package com.wisdomtower.academy.data.content

/**
 * TELEGRAM BUILD ONLY (`docs/TELEGRAM_PAID_BUILD_PLAN.md`, slice P3): what the "Package required" card needs to send a
 * student to the website checkout. Nothing here is used in the Play build ([com.wisdomtower.academy.BuildConfig.PAID_UI]
 * false): the card never asks for it.
 *
 * [scope] and [opener] are set by `StudyWorkspaceScreen` while a course page is on screen (the card is shown from that
 * screen and from the hub list it hosts) and cleared when it leaves. [opener] opens a website page the same way the
 * course page opens a hub on the website, so the student stays signed in.
 *
 * STATUS: written, NOT compiled, NOT seen on a phone.
 */
object PaidCheckout {
    const val SITE_ORIGIN = "https://www.wisdom-tower-academy.live"
    const val ORDERS_URL = "$SITE_ORIGIN/orders"

    /** Lock scope path of the course on screen (for example `freshman/physics`), or null. */
    @Volatile
    var scope: String? = null

    /** Opens a website URL inside the app. Null when no course page is on screen. */
    @Volatile
    var opener: ((String) -> Unit)? = null

    fun checkoutUrl(packageId: String): String = "$SITE_ORIGIN/checkout/$packageId"

    /**
     * Catalog package id (`catalog_items.id`) that unlocks the course at lock [scope], or null when the scope has no
     * package. Same mapping as `ContentAccess.inferPackageAndScope`, except that a YEAR 3 semester maps to ITS OWN
     * semester package (the course page of semester 2 must sell semester 2).
     * ECE-FIX-P3 (2026-11-24, owner): Years 1, 2, 4, 5 have ONE full-year price that opens BOTH semesters, so both semesters
     * of a year sell the Semester 1 package (`ece-yN-sem-1`, the only active catalog row of that year when it goes live).
     * Owning it opens both semesters through the per-year prefix rule (ContentAccess.ownsPackageId and the server).
     * 2026-11-05: "exit-exam" added (docs/PLAN_2026-11-05_PACKAGES_WIRING.md).
     */
    fun packageIdForScope(scope: String): String? {
        val parts = scope.split('/')
        return when (parts.firstOrNull()) {
            "freshman" -> "freshman"
            "grade" -> parts.getOrNull(1)?.takeIf { it in setOf("9", "10", "11", "12") }?.let { "grade-$it" }
            "ece" -> when (parts.getOrNull(1)) {
                "sem-1" -> "ece-y3-sem-1"
                "sem-2" -> "ece-y3-sem-2"
                "y1-sem-1", "y1-sem-2" -> "ece-y1-sem-1"
                "y2-sem-1", "y2-sem-2" -> "ece-y2-sem-1"
                "y4-sem-1", "y4-sem-2" -> "ece-y4-sem-1"
                "y5-sem-1", "y5-sem-2" -> "ece-y5-sem-1"
                else -> null
            }
            "coc" -> "coc"
            "uat" -> "uat"
            "gat" -> "gat"
            "exit-exam" -> "exit-exam"
            "remedial" -> "remedial"
            "entrance" -> "entrance-questions"
            else -> null
        }
    }

    /**
     * The package that is SOLD for the course at [scope] (2026-12-02, owner): same as [packageIdForScope], except that
     * EUEE questions (`entrance`) are not sold alone, they come with Grade 12, so the offer is `grade-12`.
     * Use this ONLY for the purchase offer; lock modes keep using [packageIdForScope] (so `package:entrance-questions`
     * still decides the lock).
     */
    fun offerPackageIdForScope(scope: String): String? =
        if (scope == "entrance" || scope.startsWith("entrance/")) "grade-12" else packageIdForScope(scope)
}
