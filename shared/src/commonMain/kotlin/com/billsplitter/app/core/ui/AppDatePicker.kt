/**
 * AppDatePicker
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable

/** Calendar dialog: any day from today on. [onPicked] gets the chosen day as ISO "yyyy-MM-dd". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(onPicked: (String) -> Unit, onDismiss: () -> Unit) {
    val todayStart = nowMs().floorDiv(86_400_000L) * 86_400_000L
    val state = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayStart
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPicked(isoDateOf(it)) } }, enabled = state.selectedDateMillis != null) { Text(tr("تأكيد", "Confirm")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) } },
    ) { DatePicker(state = state) }
}
