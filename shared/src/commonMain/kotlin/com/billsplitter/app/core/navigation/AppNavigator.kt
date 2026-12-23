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

    /** Push; ignored when [route] is already on top (double taps never stack duplicates). */
    fun navigate(route: Route) = _stack.update { if (it.lastOrNull() == route) it else it + route }
    fun back() = _stack.update { if (it.size > 1) it.dropLast(1) else it }
    fun resetTo(route: Route) = _stack.update { listOf(route) }

    /** Swap the top screen (e.g. Join → Group): back then skips the replaced one. */
    fun replace(route: Route) = _stack.update { it.dropLast(1) + route }

    /** Pop [count] screens in ONE update (one transition instead of several). */
    fun back(count: Int) = _stack.update { if (it.size > count) it.dropLast(count) else it.take(1) }

    /** Pop everything above the last [route]; plain back when it is not in the stack. Safe to call twice. */
    fun backTo(route: Route) = _stack.update { s -> val i = s.lastIndexOf(route); if (i >= 0) s.take(i + 1) else if (s.size > 1) s.dropLast(1) else s }

    /**
     * Bottom tabs: Home is the root; any other tab sits on top of Home, so system back from a tab returns
     * Home instead of closing the app. Re-selecting a tab pops back to its root.
     */
    fun openTab(route: Route) = _stack.update { if (route == Route.Home) listOf(Route.Home) else listOf(Route.Home, route) }
}
