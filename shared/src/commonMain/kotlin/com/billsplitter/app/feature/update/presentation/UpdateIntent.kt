/**
 * UpdateIntent — check (app start / resume), open the store, dismiss the optional prompt.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.presentation

sealed interface UpdateIntent {
    data object Check : UpdateIntent
    data object UpdateClicked : UpdateIntent
    data object LaterClicked : UpdateIntent
    data object Resumed : UpdateIntent
}
