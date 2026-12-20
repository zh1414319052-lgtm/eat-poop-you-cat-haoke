package dev.develsinthedetails.eatpoopyoucat.utilities

import java.text.DateFormat
import java.util.Date

fun Date?.localTimestamp(): String =
    if (this != null) {
        DateFormat.getTimeInstance(DateFormat.MEDIUM, AppLocaleManager.resolvedLocale())
            .format(this)
            .replace('\u202F', ' ')
    } else ""

fun Date?.localDate(): String =
    if (this != null) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, AppLocaleManager.resolvedLocale())
            .format(this)
            .replace('\u202F', ' ')
    } else ""

fun String?.valueOrEmpty(): String = this ?: ""
