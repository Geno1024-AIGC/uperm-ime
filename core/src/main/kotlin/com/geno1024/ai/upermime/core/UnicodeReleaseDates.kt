package com.geno1024.ai.upermime.core

/**
 * Official Unicode UCD data release dates, keyed by the two-field age that ICU
 * reports from `DerivedAge.txt`. Kept in :core so a future Windows TSF can show
 * the same text without a second copy of the table.
 *
 * Dates before 4.1 were only announced to month precision. The book publication
 * dates are different for early versions and are deliberately not used here.
 */
object UnicodeReleaseDates {
    private val dates = mapOf(
        "1.0" to "1991-10",
        "1.1" to "1993-06",
        "2.0" to "1996-07",
        "2.1" to "1998-05",
        "3.0" to "1999-09",
        "3.1" to "2001-03",
        "3.2" to "2002-03",
        "4.0" to "2003-04",
        "4.1" to "2005-03-31",
        "5.0" to "2006-07-14",
        "5.1" to "2008-04-04",
        "5.2" to "2009-10-01",
        "6.0" to "2010-10-11",
        "6.1" to "2012-01-31",
        "6.2" to "2012-09-26",
        "6.3" to "2013-09-30",
        "7.0" to "2014-06-16",
        "8.0" to "2015-06-17",
        "9.0" to "2016-06-21",
        "10.0" to "2017-06-20",
        "11.0" to "2018-06-05",
        "12.0" to "2019-03-05",
        "12.1" to "2019-05-07",
        "13.0" to "2020-03-10",
        "14.0" to "2021-09-14",
        "15.0" to "2022-09-13",
        "15.1" to "2023-09-12",
        "16.0" to "2024-09-10",
        "17.0" to "2025-09-09",
        "18.0" to "2026-09-16",
    )

    /** Returns e.g. "1993-06" for "1.1", or null for an unknown age. */
    fun dateOf(version: String): String? = dates[key(version)]

    /** ICU may report "15.1.0" or "4.0.1"; only major.minor identifies the release. */
    private fun key(version: String): String =
        version.trim()
            .split('.')
            .filter(String::isNotBlank)
            .take(2)
            .joinToString(".")
}
