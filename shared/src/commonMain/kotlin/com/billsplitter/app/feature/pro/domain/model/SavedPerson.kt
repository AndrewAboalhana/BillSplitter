package com.billsplitter.app.feature.pro.domain.model

/** A saved name (Pro). When [locked] the server withholds [name]: the row exists but Pro lapsed. */
data class SavedPerson(val id: String, val name: String?, val locked: Boolean)
