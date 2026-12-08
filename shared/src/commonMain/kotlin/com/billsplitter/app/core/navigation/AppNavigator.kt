/**
 * AppNavigator
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * v1 navigator: a plain back stack. Replace with Navigation 3 later (see docs/BACKLOG.md);
 * only this class and AppRoot change, screens stay untouched.
 */
class AppNavigator {
    private val _stack = MutableStateFlow(listOf(Route.Home))
    val stack: StateFlow<List<Route>> = _stack.asStateFlow()

    val current: Route get() = _stack.value.last()
    val canGoBack: Boolean get() = _stack.value.size > 1

    fun navigate(route: Route) = _stack.update { it + route }
    fun back() = _stack.update { if (it.size > 1) it.dropLast(1) else it }
    fun resetTo(route: Route) = _stack.update { listOf(route) }
}
