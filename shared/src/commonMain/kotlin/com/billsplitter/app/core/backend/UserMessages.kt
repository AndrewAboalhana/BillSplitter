package com.billsplitter.app.core.backend

import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Arabic, user-facing text for every backend failure. Unknown codes get the generic message (never raw server text). */
fun Throwable.toUserMessage(): String {
    val e = this as? BackendException ?: return GENERIC
    return when (e.code) {
        "network" -> "مفيش اتصال بالإنترنت — اتأكد من النت وجرّب تاني"
        "not_configured" -> "الخدمة مش متظبطة في النسخة دي"
        "unauthorized", "invalid_jwt", "bad_jwt", "PGRST301" -> "الجلسة انتهت — سجّل دخول تاني"
        "invalid_credentials" -> "الإيميل أو الباسورد غلط"
        "user_already_exists", "email_exists" -> "الإيميل ده مسجّل قبل كده — جرّب تسجيل الدخول"
        "weak_password" -> "الباسورد ضعيف — لازم 8 حروف على الأقل"
        "validation_failed", "invalid_email" -> "اتأكد من كتابة الإيميل صح"
        "over_request_rate_limit", "over_email_send_rate_limit" -> "محاولات كتير — استنى شوية وجرّب تاني"
        "email_not_confirmed" -> "فعّل الإيميل الأول من الرسالة اللي وصلتك"
        "forbidden" -> "مش مسموحلك بالعملية دي"
        "invalid_invite" -> "كود الدعوة غلط أو منتهي"
        "too_many_attempts" -> "محاولات كتير غلط — استنى 10 دقايق وجرّب تاني"
        "member_limit" -> "الجروب وصل للحد الأقصى من الأعضاء"
        "group_read_only" -> "الجروب ده للقراءة بس — جدّد Pro علشان تعدّل فيه"
        "pro_required" -> "الميزة دي في Pro"
        "group_limit" -> "الخطة المجانية جروب واحد بس (تعمله أو تدخله). اخرج من جروبك الحالي الأول."
        "invalid_name" -> "الاسم مش مقبول — من 1 لـ 60 حرف"
        "invalid_title" -> "اكتب عنوان للمصروف"
        "invalid_amount" -> "المبلغ لازم يكون أكبر من صفر"
        "splits_mismatch", "invalid_splits" -> "التقسيم مش مظبوط — راجع المبالغ"
        "payers_mismatch", "invalid_payer" -> "مجموع اللي اتدفع لازم يساوي المبلغ — راجع مين دفع كام"
        "not_found" -> "العنصر ده اتمسح أو مش موجود"
        "daily_limit_reached" -> {
            val limit = e.body?.get("limit")?.jsonPrimitive?.intOrNull ?: 5
            "خلّصت الـ $limit مسحات بتوع النهارده — بيتجدد 12 بالليل. تقدر تدخل الأصناف يدوي"
        }
        "scan_failed" -> "المسح فشل ومحسبناش عليك مسح — جرّب تاني"
        "PGRST202", "42883" -> "الميزة دي لسه مش متفعّلة على السيرفر — لازم تحديث قاعدة البيانات (supabase db push)"
        "memory_limit" -> "وصلت للحد الأقصى من الذكريات (200). امسح شوية الأول"
        "too_large" -> "الفاتورة كبيرة قوي على الحفظ"
        "image_too_large" -> "الصورة كبيرة قوي — جرّب صورة أصغر"
        else -> GENERIC
    }
}

private const val GENERIC = "حصل خطأ غير متوقع — جرّب تاني"
