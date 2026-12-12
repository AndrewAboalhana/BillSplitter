package com.billsplitter.app.core.backend

import com.billsplitter.app.core.i18n.tr
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Arabic, user-facing text for every backend failure. Unknown codes get the generic message (never raw server text). */
fun Throwable.toUserMessage(): String {
    val e = this as? BackendException ?: return GENERIC
    return when (e.code) {
        "network" -> tr("مفيش اتصال بالإنترنت — اتأكد من النت وجرّب تاني", "No internet connection — check your connection and try again")
        "not_configured" -> tr("الخدمة مش متظبطة في النسخة دي", "The service isn't configured in this build")
        "unauthorized", "invalid_jwt", "bad_jwt", "PGRST301" -> tr("الجلسة انتهت — سجّل دخول تاني", "Session expired — sign in again")
        "invalid_credentials" -> tr("الإيميل أو الباسورد غلط", "Wrong email or password")
        "user_already_exists", "email_exists" -> tr("الإيميل ده مسجّل قبل كده — جرّب تسجيل الدخول", "This email is already registered — try signing in")
        "weak_password" -> tr("الباسورد ضعيف — لازم 8 حروف على الأقل", "Weak password — at least 8 characters")
        "validation_failed", "invalid_email" -> tr("اتأكد من كتابة الإيميل صح", "Check that the email is typed correctly")
        "over_request_rate_limit", "over_email_send_rate_limit" -> tr("محاولات كتير — استنى شوية وجرّب تاني", "Too many attempts — wait a bit and try again")
        "email_not_confirmed" -> tr("فعّل الإيميل الأول من الرسالة اللي وصلتك", "Confirm your email first from the message we sent you")
        "forbidden" -> tr("مش مسموحلك بالعملية دي", "You're not allowed to do that")
        "invalid_invite" -> tr("كود الدعوة غلط أو منتهي", "The invite code is wrong or expired")
        "too_many_attempts" -> tr("محاولات كتير غلط — استنى 10 دقايق وجرّب تاني", "Too many wrong attempts — wait 10 minutes and try again")
        "member_limit" -> tr("الجروب وصل للحد الأقصى من الأعضاء", "The group has reached the maximum number of members")
        "group_read_only" -> tr("الجروب ده للقراءة بس — جدّد Pro علشان تعدّل فيه", "This group is read-only — renew Pro to edit it")
        "pro_required" -> tr("الميزة دي في Pro", "This feature is in Pro")
        "group_limit" -> tr("الخطة المجانية جروب واحد بس (تعمله أو تدخله). اخرج من جروبك الحالي الأول.", "The free plan allows one group only (create it or join it). Leave your current group first.")
        "invalid_name" -> tr("الاسم مش مقبول — من 1 لـ 60 حرف", "The name isn't accepted — 1 to 60 characters")
        "invalid_title" -> tr("اكتب عنوان للمصروف", "Enter a title for the expense")
        "invalid_amount" -> tr("المبلغ لازم يكون أكبر من صفر", "The amount must be greater than zero")
        "splits_mismatch", "invalid_splits" -> tr("التقسيم مش مظبوط — راجع المبالغ", "The split isn't valid — check the amounts")
        "payers_mismatch", "invalid_payer" -> tr("مجموع اللي اتدفع لازم يساوي المبلغ — راجع مين دفع كام", "The total paid must equal the amount — check who paid how much")
        "not_found" -> tr("العنصر ده اتمسح أو مش موجود", "This item was deleted or doesn't exist")
        "daily_limit_reached" -> {
            val limit = e.body?.get("limit")?.jsonPrimitive?.intOrNull ?: 5
            tr("خلّصت الـ $limit مسحات بتوع النهارده — بيتجدد 12 بالليل. تقدر تدخل الأصناف يدوي", "You've used today's $limit scans — they reset at midnight. You can enter items manually")
        }
        "scan_failed" -> tr("المسح فشل ومحسبناش عليك مسح — جرّب تاني", "The scan failed and we didn't count it — try again")
        "PGRST202", "42883" -> tr("الميزة دي لسه مش متفعّلة على السيرفر — لازم تحديث قاعدة البيانات (supabase db push)", "This feature isn't enabled on the server yet — the database needs updating (supabase db push)")
        "memory_limit" -> tr("وصلت للحد الأقصى من الذكريات (200). امسح شوية الأول", "You've reached the memories limit (200). Delete a few first")
        "too_large" -> tr("الفاتورة كبيرة قوي على الحفظ", "The receipt is too large to save")
        "image_too_large" -> tr("الصورة كبيرة قوي — جرّب صورة أصغر", "The photo is too large — try a smaller one")
        else -> GENERIC
    }
}

private val GENERIC: String get() = tr("حصل خطأ غير متوقع — جرّب تاني", "Something unexpected went wrong — try again")
