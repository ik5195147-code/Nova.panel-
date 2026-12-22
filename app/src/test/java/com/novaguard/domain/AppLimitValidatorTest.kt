package com.novaguard.domain

import com.novaguard.domain.usecase.AppLimitValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLimitValidatorTest {

    @Test
    fun validPackageNames_areAccepted() {
        assertTrue(AppLimitValidator.isValidPackageName("com.example.app"))
        assertTrue(AppLimitValidator.isValidPackageName("com.google.android.youtube"))
        assertTrue(AppLimitValidator.isValidPackageName("org.my_app.v2"))
    }

    @Test
    fun invalidPackageNames_areRejected() {
        assertFalse(AppLimitValidator.isValidPackageName(""))
        assertFalse(AppLimitValidator.isValidPackageName("youtube"))
        assertFalse(AppLimitValidator.isValidPackageName("com..app"))
        assertFalse(AppLimitValidator.isValidPackageName("1com.example"))
        assertFalse(AppLimitValidator.isValidPackageName("com.example app"))
    }

    @Test
    fun dailyMinutes_mustBeBetween1And1440() {
        assertFalse(AppLimitValidator.isValidDailyMinutes(0))
        assertTrue(AppLimitValidator.isValidDailyMinutes(1))
        assertTrue(AppLimitValidator.isValidDailyMinutes(1440))
        assertFalse(AppLimitValidator.isValidDailyMinutes(1441))
    }
}
