/**
 * RecapPages
 *
 * Which story pages a recap gets, in order. A page with no data behind it is skipped, never shown empty.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain.model

enum class RecapPage {
    YearIntro, YearPie, YearPartner, YearPlace, YearPersona, YearShare,
    ProIntro, ProDays, ProMoney, ProCard, ProTable, ProShare,
    Month, ProMonth, ProAlbum,
}

fun recapPages(r: Recap): List<RecapPage> = when {
    !r.isReady -> emptyList()
    r.period.month != null && r.isPro -> listOf(RecapPage.ProMonth, RecapPage.ProAlbum)
    r.period.month != null -> listOf(RecapPage.Month)
    r.isPro -> buildList {
        add(RecapPage.ProIntro)
        if (r.days.isNotEmpty()) add(RecapPage.ProDays)
        if (r.mineCents > 0 && r.months.size == 12) add(RecapPage.ProMoney)
        add(RecapPage.ProCard)
        if (r.topPeople.size >= 2) add(RecapPage.ProTable)
        add(RecapPage.ProShare)
    }
    else -> buildList {
        add(RecapPage.YearIntro)
        add(RecapPage.YearPie)
        if ((r.partner?.count ?: 0) >= 2) add(RecapPage.YearPartner)
        if ((r.place?.count ?: 0) >= 2) add(RecapPage.YearPlace)
        add(RecapPage.YearPersona)
        add(RecapPage.YearShare)
    }
}
