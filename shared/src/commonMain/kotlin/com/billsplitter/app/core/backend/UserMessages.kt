/**
 * UserMessages
 *
 * Created by Andrew Abo Alhana — AA
 */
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
        "memory_limit" -> tr("وصلت للحد الأقصى من الذكريات (200). امسح شوية الأول", "You've reached the memories limit (200). Delete a few first")
        "too_large" -> tr("الفاتورة كبيرة قوي على الحفظ", "The receipt is too large to save")
        "banned" -> tr("الحساب ده موقوف. لو شايف إن ده غلط، كلّمنا.", "This account is suspended. If you think this is a mistake, contact us.")
        "integrity_failed" -> tr("مقدرناش نتأكد إن ده التطبيق الأصلي على جهاز سليم. نزّل Split من المتجر وجرّب تاني.", "We couldn't verify this is the official app on a genuine device. Install Split from the store and try again.")
        "device_blocked" -> tr("الجهاز ده موقوف من المسح. لو شايف إن ده غلط، كلّمنا.", "This device is blocked from scanning. If you think this is a mistake, contact us.")
        "feature_off" -> tr("الميزة دي متوقفة مؤقتاً. جرّب كمان شوية.", "This feature is paused for now. Try again later.")
        "ai_paused" -> tr("المسح واقف مؤقتاً النهارده. جرّب بكرة أو ضيف الأصناف بإيدك.", "Scanning is paused for today. Try tomorrow or add the items by hand.")
        "group_limit" -> tr("الخطة المجانية فيها جروب واحد تعمله بنفسك. تقدر تنضم لجروبات صحابك عادي.", "The free plan lets you create one group. You can still join your friends' groups.")
        "name_not_allowed" -> tr("الاسم ده فيه كلمة مش مسموحة، جرّب غيره", "That name contains a word that isn't allowed, try another")
        "invalid_name" -> tr("الاسم مش مقبول — من 1 لـ 60 حرف", "The name isn't accepted — 1 to 60 characters")
        "invalid_title" -> tr("اكتب عنوان للمصروف", "Enter a title for the expense")
        "member_has_balance" -> tr("سوّي حسابه الأول وبعدها تقدر تشيله", "Settle their balance first, then you can remove them")
        "balance_changed" -> tr("الحساب اتغيّر، حدّث الصفحة", "The balance changed, refresh the page")
        "invalid_amount" -> tr("المبلغ لازم يكون أكبر من صفر", "The amount must be greater than zero")
        "splits_mismatch", "invalid_splits" -> tr("التقسيم مش مظبوط — راجع المبالغ", "The split isn't valid — check the amounts")
        "payers_mismatch", "invalid_payer" -> tr("مجموع اللي اتدفع لازم يساوي المبلغ — راجع مين دفع كام", "The total paid must equal the amount — check who paid how much")
        "ai_items_limit" -> tr("خلّصت مرات الـ AI النهارده. ضيفها زي ما هي، أو جرّب بكرة", "You've used today's AI tries. Add it as it is, or try tomorrow")
        "ai_failed" -> tr("الـ AI مردّش دلوقتي. ضيفها زي ما هي، أو جرّب تاني", "The AI didn't answer. Add it as it is, or try again")
        "list_full" -> tr("الليستة مليانة. شيل حاجة الأول", "The list is full. Remove something first")
        "not_home" -> tr("شغّل «بيتنا» في الجروب ده الأول", "Turn on \"Our home\" for this group first")
        "already_on_list" -> tr("موجودة في الليستة خلاص", "It's already on the list")
        "already_got" -> tr("حد جابها خلاص", "Someone already got it")
        "already_claimed" -> tr("حد سبقك وقال هو اللي هيعملها", "Someone else already took it")
        "already_paid" -> tr("اتسجلت مدفوعة قبل كده", "It's already recorded as paid")
        "already_nudged" -> tr("اتبعت تذكير النهارده خلاص", "A reminder was already sent today")
        "part_paid" -> tr("حد دفع نصيبه، فمينفعش يتغيّر المبلغ أو الناس الشهر ده", "Someone already paid their share, so the amount and people can't change this month")
        "bill_limit" -> tr("وصلت لأقصى عدد فواتير في الجروب", "This group has reached its bill limit")
        "private_bill" -> tr("فاتورة خاصة، مينفعش تتقسم على الجروب", "A private bill can't be split with the group")
        "not_found" -> tr("العنصر ده اتمسح أو مش موجود", "This item was deleted or doesn't exist")
        "daily_limit_reached" -> {
            val limit = e.body?.get("limit")?.jsonPrimitive?.intOrNull ?: 5
            tr("خلّصت الـ $limit مسحات بتوع النهارده — بيتجدد 12 بالليل. تقدر تدخل الأصناف يدوي", "You've used today's $limit scans — they reset at midnight. You can enter items manually")
        }
        "scan_failed" -> tr("المسح فشل ومحسبناش عليك مسح — جرّب تاني", "The scan failed and we didn't count it — try again")
        "image_too_large" -> tr("الصورة كبيرة قوي — جرّب صورة أصغر", "The photo is too large — try a smaller one")
        else -> GENERIC
    }
}

private val GENERIC: String get() = tr("حصل خطأ غير متوقع — جرّب تاني", "Something unexpected went wrong — try again")
