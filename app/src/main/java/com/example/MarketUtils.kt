package com.example

import java.util.Calendar
import java.util.TimeZone

object MarketUtils {
    /**
     * Checks whether the US stock market (NYSE/NASDAQ) is currently open for live trading.
     * Market hours: Monday to Friday, 09:30 AM EST to 04:00 PM EST (555 to 930 minutes).
     */
    fun isMarketOpen(): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"))
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            return false
        }
        if (isMarketHoliday(cal)) {
            return false
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val timeInMinutes = hour * 60 + minute
        return timeInMinutes in 570..960
    }

        fun isMarketHoliday(cal: Calendar): Boolean {
        val month = cal.get(Calendar.MONTH) // 0-indexed (0 is Jan, 11 is Dec)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        
        // US Market Holidays (Standard Fixed)
        if (month == Calendar.JANUARY && day == 1) return true // New Year's Day
        if (month == Calendar.JUNE && day == 19) return true // Juneteenth
        if (month == Calendar.JULY && day == 4) return true // Independence Day
        if (month == Calendar.DECEMBER && day == 25) return true // Christmas Day
        
        // Example dynamic/observed holidays for 2026 (approximation)
        if (month == Calendar.JANUARY && day == 19) return true // Martin Luther King Jr. Day
        if (month == Calendar.FEBRUARY && day == 16) return true // Washington's Birthday
        if (month == Calendar.APRIL && day == 3) return true // Good Friday
        if (month == Calendar.MAY && day == 25) return true // Memorial Day
        if (month == Calendar.JULY && day == 3) return true // Independence Day (Observed)
        if (month == Calendar.SEPTEMBER && day == 7) return true // Labor Day
        if (month == Calendar.NOVEMBER && day == 26) return true // Thanksgiving Day
        
        return false
    }

    fun getMarketStatusText(): String {
        return if (isMarketOpen()) "LIVE MARKET" else "MARKET CLOSED"
    }
}
