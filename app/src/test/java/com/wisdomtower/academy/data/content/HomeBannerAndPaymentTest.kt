package com.wisdomtower.academy.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeBannerAndPaymentTest {

    @Test
    fun cbeAccountNumber_matchesUpdatedAccount() {
        val cbe = PaymentMethods.all.first { it.id == "cbe" }
        assertEquals("1000664070654", cbe.accountValue)
    }

    @Test
    fun homeBannerVideoDetection_recognizesVideoUrlsAndFiles() {
        assertTrue(HomeBannerRepository.isVideo("https://example.supabase.co/storage/v1/object/public/academy-home-banners/banner_4.mp4"))
        assertTrue(HomeBannerRepository.isVideo("https://example.supabase.co/storage/v1/object/public/academy-home-banners/banner_5.webm?t=123"))
        assertTrue(HomeBannerRepository.isVideo(File("/tmp/banner_6.MP4")))
        assertTrue(HomeBannerRepository.isVideo(File("/tmp/banner_7.mov")))
        assertEquals("webm", HomeBannerRepository.videoExtensionFor("https://cdn.example.com/banner_5.webm?token=abc"))
        assertEquals("mp4", HomeBannerRepository.videoExtensionFor("https://cdn.example.com/banner_5.jpg"))
    }

    @Test
    fun homeBannerVideoDetection_rejectsImagesAndBundledFallback() {
        assertFalse(HomeBannerRepository.isVideo(HomeBannerRepository.BUNDLED_FALLBACK))
        assertFalse(HomeBannerRepository.isVideo("https://example.supabase.co/storage/v1/object/public/academy-home-banners/banner_2.jpg"))
        assertFalse(HomeBannerRepository.isVideo(File("/tmp/banner_2.jpg")))
        assertFalse(HomeBannerRepository.isVideo(null))
    }
}
