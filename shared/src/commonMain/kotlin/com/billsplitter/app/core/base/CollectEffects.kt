/**
 * CollectEffects
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow

/** Collects one-shot effects. Always use this instead of hand-rolled LaunchedEffect blocks. */
@Composable
fun <E> CollectEffects(effects: Flow<E>, onEffect: (E) -> Unit) {
    val handler = rememberUpdatedState(onEffect)
    LaunchedEffect(effects) { effects.collect { handler.value(it) } }
}
