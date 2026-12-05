package com.billsplitter.app.feature.history.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.StepScaffold

/**
 * "السجل" tab. The Figma file has the tab but no History screen, and bills are not persisted yet (BillRepository is in-memory),
 * so this shows the empty state only. See TASKS.md.
 */
@Composable
fun HistoryScreen() {
    StepScaffold(snackbar = remember { SnackbarHostState() }, title = "السجل", tab = AppTab.History) {
        EmptyState(AppIcon.Receipt, "لسه مفيش فواتير", "صوّر فاتورة وهنقسمها لك في ثواني.")
    }
}

@Preview
@Composable
private fun HistoryPreview() { AppTheme { HistoryScreen() } }
