package com.billsplitter.app.feature.assign.presentation
import com.billsplitter.app.core.ui.format2
internal fun Double.formatShort(): String = if (this % 1.0 == 0.0) toLong().toString() else format2()
