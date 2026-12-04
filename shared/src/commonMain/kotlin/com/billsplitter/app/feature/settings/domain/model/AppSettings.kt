package com.billsplitter.app.feature.settings.domain.model

data class AppSettings(
    /** Apple 5.1.2(i) / Play: explicit consent before sending receipt photos to a third-party AI. */
    val aiConsentGiven: Boolean = false,
)
