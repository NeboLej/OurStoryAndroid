package com.nebo.ourstory.Models

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class BaseDate(val date: LocalDate) {
    constructor(date: Instant, zone: ZoneId = ZoneId.systemDefault()) :
        this(date.atZone(zone).toLocalDate())

    val day: Int get() = date.dayOfMonth
    val month: Int get() = date.monthValue
    val year: Int get() = date.year
}
