package com.novaguard.domain.usecase

object AppLimitValidator {
    private val PACKAGE_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")

    const val MAX_DAILY_MINUTES = 1440

    fun isValidPackageName(value: String): Boolean = PACKAGE_REGEX.matches(value)

    fun isValidDailyMinutes(minutes: Int): Boolean = minutes in 1..MAX_DAILY_MINUTES
}
