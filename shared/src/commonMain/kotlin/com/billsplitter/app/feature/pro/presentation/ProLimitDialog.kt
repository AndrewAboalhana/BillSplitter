/**
 * ProLimitDialog
 *
 * Free-plan "one group" dialog (Groups / JoinGroup): upgrade → Pro paywall, or dismiss. Server enforces the same rule (group_limit).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.runtime.Composable
import com.billsplitter.app.core.ui.ConfirmDialog

/** Figma P4: shown when a free user tries to create/join a second group. */
@Composable
fun ProLimitDialog(onUpgrade: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = tr("👑 الخطة المجانية جروب واحد", "👑 The free plan allows one group"),
        message = tr("تقدر تعمل أو تدخل جروب واحد بس. عايز أكتر؟ اشترك في Pro أو اخرج من جروبك الحالي الأول.", "You can create or join only one group. Want more? Subscribe to Pro or leave your current group first."),
        confirmLabel = tr("اعرف Pro", "Learn about Pro"),
        onConfirm = onUpgrade,
        onDismiss = onDismiss,
    )
}
