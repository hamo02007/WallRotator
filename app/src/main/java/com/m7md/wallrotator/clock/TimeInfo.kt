package com.m7md.wallrotator.clock

import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class TimeInfo {
    var hour24 = 10
    var minute = 9
    var second = 36
    var millis = 0
    var dow = Calendar.FRIDAY
    var day = 17
    var month = 9
    var dayOfYear = 290
    var week = 42
    var battery = 80
    var charging = false
    private var cal: Calendar = Calendar.getInstance()

    fun set(now: Long) {
        if (cal.timeZone.id != TimeZone.getDefault().id) cal = Calendar.getInstance()
        cal.timeInMillis = now
        hour24 = cal.get(Calendar.HOUR_OF_DAY)
        minute = cal.get(Calendar.MINUTE)
        second = cal.get(Calendar.SECOND)
        millis = cal.get(Calendar.MILLISECOND)
        dow = cal.get(Calendar.DAY_OF_WEEK)
        day = cal.get(Calendar.DAY_OF_MONTH)
        month = cal.get(Calendar.MONTH)
        dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        week = cal.get(Calendar.WEEK_OF_YEAR)
    }

    fun setSample() {
        hour24 = 10; minute = 9; second = 36; millis = 0
        dow = Calendar.FRIDAY; day = 17; month = 9; dayOfYear = 290; week = 42
        battery = 80; charging = false
    }

    val hour12: Int
        get() {
            val h = hour24 % 12
            return if (h == 0) 12 else h
        }

    val isPm: Boolean get() = hour24 >= 12

    fun two(v: Int): String = if (v < 10) "0$v" else v.toString()

    fun three(v: Int): String = when {
        v < 10 -> "00$v"
        v < 100 -> "0$v"
        else -> v.toString()
    }

    fun hourText(h24: Boolean, pad: Boolean): String {
        val v = if (h24) hour24 else hour12
        return if (pad || h24) two(v) else v.toString()
    }

    fun time(h24: Boolean): String = hourText(h24, false) + ":" + two(minute)

    fun hourAngle(): Float = ((hour24 % 12) + minute / 60f) * 30f
    fun minuteAngle(): Float = (minute + second / 60f) * 6f
    fun secondAngle(sweep: Boolean): Float = if (sweep) (second + millis / 1000f) * 6f else second * 6f

    fun dayEn(): String = EN_DAYS[(dow - 1).coerceIn(0, 6)]
    fun monthEn(): String = EN_MONTHS[month.coerceIn(0, 11)]
    fun dayLocal(): String = Names.symbols().shortWeekdays[dow.coerceIn(1, 7)]
    fun dayLocalLong(): String = Names.symbols().weekdays[dow.coerceIn(1, 7)]
    fun monthLocalLong(): String = Names.symbols().months[month.coerceIn(0, 11)]
    fun dateLine(): String = dayLocalLong() + "، " + day + " " + monthLocalLong()

    companion object {
        val EN_DAYS = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        val EN_DAYS2 = arrayOf("SU", "MO", "TU", "WE", "TH", "FR", "SA")
        val EN_MONTHS = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    }
}

private object Names {
    private var locale: Locale? = null
    private var cached: DateFormatSymbols? = null

    fun symbols(): DateFormatSymbols {
        val current = Locale.getDefault()
        val existing = cached
        if (existing != null && current == locale) return existing
        val fresh = DateFormatSymbols.getInstance(current)
        locale = current
        cached = fresh
        return fresh
    }
}
