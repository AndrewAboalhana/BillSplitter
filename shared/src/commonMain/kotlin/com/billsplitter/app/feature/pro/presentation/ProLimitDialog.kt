package com.billsplitter.app.feature.pro.presentation

import androidx.compose.runtime.Composable
import com.billsplitter.app.core.ui.ConfirmDialog

/** Figma P4: shown when a free user tries to create/join a second group. */
@Composable
fun ProLimitDialog(onUpgrade: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = "👑 الخطة المجانية جروب واحد",
        message = "تقدر تعمل أو تدخل جروب واحد بس. عايز أكتر؟ اشترك في Pro أو اخرج من جروبك الحالي الأول.",
        confirmLabel = "اعرف Pro",
        onConfirm = onUpgrade,
        onDismiss = onDismiss,
    )
}
