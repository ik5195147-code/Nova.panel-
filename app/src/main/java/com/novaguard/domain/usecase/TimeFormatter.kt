package com.novaguard.domain.usecase

import java.util.Locale

object TimeFormatter {

    /** Formats minutes since midnight as HH:mm (locale independent digits). */
    fun clock(minuteOfDay: Int): String {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60)
    }

    fun duration(minutes: Int): String = when {
        minutes <= 0 -> "No limit"
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}
