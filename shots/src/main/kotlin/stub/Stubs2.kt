package com.billsplitter.app.feature.profile.presentation
import com.billsplitter.app.core.i18n.tr
fun localDigits(n: Any): String = tr(n.toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString(""), n.toString())
