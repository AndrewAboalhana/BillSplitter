/**
 * AppNotification — one row of the in-app feed (Supabase `notifications`).
 *
 * - [kind]: what happened (new expense, settlement, due soon, reminder) → picks the tile icon/colour.
 * - [title]/[body]: already in the current language.
 * - [groupId]: tapping opens this group (null = nothing to open).
 * - [createdAtMs] / [read]: for "النهارده / قبل كده" grouping and the unread dot.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.domain.model

enum class NotificationKind { ExpenseAdded, Settlement, DueSoon, Reminder, Announcement, PaymentClaim, PaymentRejected }

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val groupId: String?,
    /** Announcement: screen key to open on tap (campaigns.route), "" = none. */
    val route: String = "",
    val createdAtMs: Long,
    val read: Boolean,
)
