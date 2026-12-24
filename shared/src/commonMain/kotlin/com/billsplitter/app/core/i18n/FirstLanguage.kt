/**
 * FirstLanguage — the language a new install opens in, before the user picks one.
 *
 * Arabic for an Arabic phone or a phone set to an Arab country (many there use an English phone), English for everyone else.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.i18n

import com.billsplitter.app.feature.settings.domain.model.AppLanguage

private val ARAB_REGIONS = setOf(
    "EG", "SA", "AE", "KW", "QA", "BH", "OM", "JO", "LB", "PS", "SY", "IQ", "YE", "LY", "TN", "DZ", "MA", "SD", "MR",
)

fun firstLanguageFor(language: String, region: String): AppLanguage =
    if (language.lowercase() == "ar" || region.uppercase() in ARAB_REGIONS) AppLanguage.Ar else AppLanguage.En
