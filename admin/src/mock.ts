/**
 * Design-review fixtures (VITE_MOCK=1): the same sample numbers as the Claude Design canvas, so each page
 * can be compared with its artboard. Never used in a real build.
 *
 * Created by Andrew Abo Alhana — AA
 */
const now = Date.now();
const iso = (minAgo: number) => new Date(now - minAgo * 60e3).toISOString();
const day = (k: number) => new Date(now - k * 864e5).toISOString().slice(0, 10);
const ok = [42, 51, 48, 60, 55, 72, 80, 76, 88, 95, 90, 104, 118, 126], fail = [4, 3, 6, 5, 4, 7, 6, 9, 5, 8, 7, 9, 14, 15], lim = [6, 8, 7, 9, 10, 12, 11, 14, 15, 16, 15, 18, 20, 22];
const users = [
  ["مريم أحمد", "mariam.a@example.com", 3, "android", 14, 1, false, 106],
  ["كريم سامي", "karim.s@example.com", 60, "android", 6, 1, false, 105],
  ["نور حسن", "nour.h@example.com", 1500, "ios", 3, 0, false, 12],
  ["يوسف عادل", "youssef@example.com", 5, "android", 21, 1, true, 106],
  ["سلمى فؤاد", "salma.f@example.com", 6000, "android", 0, 1, false, 101],
  ["عمر خالد", "omar.k@example.com", 20, "android", 9, 1, false, 106],
  ["ليلى مجدي", "laila.m@example.com", 10500, "ios", 1, 0, false, 12],
  ["أحمد رامي", "ahmed.r@example.com", 120, "android", 5, 1, false, 106],
] as const;
const cfg = {maintenance: false, maintenance_ar: "", maintenance_en: "", rollouts: { profiles: { pct: 20, users: ["00000000-0000-0000-0000-000000000001"] } }, config_values: {}, labels: { home_shopping: { kind: "new", until: "2027-01-31" }, home_bills: { kind: "new" } }, flags: { offers: false }, banner_ar: "فيه صيانة النهارده من 11 لـ 12 بالليل", banner_en: "Maintenance tonight 11 PM – 12 AM", banner_kind: "warning", banner_until: new Date(now + 3 * 3600e3).toISOString(), min_version: 104, latest_version: 107, store_url: "https://play.google.com/store/apps/details?id=com.aa.split", support_email: "" };
const log = [
  { id: 4, at: iso(12), admin: "Andrew", action: "save_campaign", target: "c1", payload: { title_ar: "عرض الويك إند" } },
  { id: 3, at: iso(60), admin: "Andrew", action: "ban", target: "u4", payload: { reason: "مسح متكرر من نفس الـ IP" } },
  { id: 2, at: iso(1500), admin: "Andrew", action: "update_config", target: "android", payload: { min_version: 104 } },
  { id: 1, at: iso(1600), admin: "Andrew", action: "update_config", target: "all", payload: { banner_ar: "صيانة" } },
];
export const fixtures: Record<string, (a: Record<string, unknown>) => unknown> = {
  assert_admin: () => null,
  admin_overview: () => ({ users: 4820, new_today: 96, new_7d: 312, dau: 1146, wau: 2600, mau: 3905, scans_today: 185, scans_ok_today: 144, scans_limit_today: 22, scans_fail_1h: 3, scans_1h: 25,
    groups: 612, groups_7d: 41, bills_saved: 18430, bills_7d: 2104, pushes_7d: 3880, banned: 7, platforms: { android: 4386, ios: 434 }, below_min: 214,
    funnel: { signed_in: 3420, scanned: 2506, saved_bill: 2120, in_group: 868 },
    scans_30d: ok.map((v, i) => ({ day: day(13 - i), ok: v, fail: fail[i], limit: lim[i] })), scans_24h: [] }),
  admin_profile_reports: () => [{ id: "u1", name: "Spammer", username: "spam_1", avatar_ver: 0, title: null, n: 3, last: new Date().toISOString(), reasons: ["spam", "name"] }],
  admin_resolve_profile: () => null,
  admin_settings_get: () => ({ scan_limit_free: 3, scan_limit_pro: 30, ai_daily_budget_usd: 5, price_in_per_m: 0.3, price_out_per_m: 2.5, gemini_model: "", integrity_mode: "log", ai_spend_today_usd: 1.42 }),
  admin_settings_set: () => null, admin_setting_def_set: () => null,
  admin_setting_defs: () => ([{"key": "shop_max_open", "section": "هات معاك", "title": "أقصى عدد أصناف في الليستة", "hint": "", "def": 200, "lo": 10, "hi": 500, "value": 200}, {"key": "shop_digest_min", "section": "هات معاك", "title": "تجميع الإضافات (دقيقة)", "hint": "بنستنى المدة دي بعد آخر إضافة ونبعت إشعار واحد", "def": 10, "lo": 1, "hi": 120, "value": 10}, {"key": "shop_remind_hour", "section": "هات معاك", "title": "ساعة تذكير الليستة", "hint": "بتوقيت القاهرة، من 0 لـ 23", "def": 18, "lo": 0, "hi": 23, "value": 18}, {"key": "shop_remind_every_days", "section": "هات معاك", "title": "التذكير كل كام يوم", "hint": "أول تذكير بيبقى تاني يوم", "def": 2, "lo": 1, "hi": 14, "value": 2}, {"key": "shop_remind_max", "section": "هات معاك", "title": "أقصى عدد تذكير للصنف", "hint": "بعدها بنسأل: لسه محتاجينها؟", "def": 3, "lo": 0, "hi": 10, "value": 3}, {"key": "urgent_repeat_min", "section": "الضروري", "title": "لو محدش رد، نكرر بعد كام دقيقة", "hint": "مرة واحدة، وبعد نفس المدة نبلّغ اللي طلب", "def": 30, "lo": 5, "hi": 240, "value": 60}, {"key": "urgent_per_day", "section": "الضروري", "title": "ضروري في اليوم لكل شخص", "hint": "اللي بعدها بيتضاف عادي", "def": 3, "lo": 0, "hi": 20, "value": 3}, {"key": "suggest_hour", "section": "الاقتراحات", "title": "ساعة «متأكد البيت مش محتاج حاجة؟»", "hint": "بتوقيت القاهرة", "def": 17, "lo": 0, "hi": 23, "value": 17}, {"key": "suggest_per_week", "section": "الاقتراحات", "title": "أقصى مرات في الأسبوع", "hint": "صفر = مقفولة", "def": 2, "lo": 0, "hi": 7, "value": 2}, {"key": "suggest_min_buys", "section": "الاقتراحات", "title": "بعد كام مرة شرا نبدأ نتوقع", "hint": "", "def": 3, "lo": 2, "hi": 10, "value": 3}, {"key": "bill_before_days", "section": "الفواتير", "title": "نفكّر قبل الميعاد بكام يوم", "hint": "", "def": 3, "lo": 0, "hi": 14, "value": 3}, {"key": "bill_hour", "section": "الفواتير", "title": "ساعة تذكير الفواتير", "hint": "بتوقيت القاهرة", "def": 9, "lo": 0, "hi": 23, "value": 9}, {"key": "bill_late_every_days", "section": "الفواتير", "title": "المتأخرة: نفكّر كل كام يوم", "hint": "", "def": 3, "lo": 1, "hi": 14, "value": 3}, {"key": "bill_late_max", "section": "الفواتير", "title": "المتأخرة: أقصى عدد مرات", "hint": "", "def": 4, "lo": 0, "hi": 20, "value": 4}, {"key": "bill_max", "section": "الفواتير", "title": "أقصى عدد فواتير للجروب", "hint": "", "def": 60, "lo": 5, "hi": 200, "value": 60}, {"key": "home_push_per_day", "section": "الإشعارات", "title": "أقصى إشعارات تلقائية في اليوم للشخص", "hint": "غير الضروري", "def": 2, "lo": 0, "hi": 20, "value": 2}, {"key": "quiet_from", "section": "الإشعارات", "title": "بداية الهدوء", "hint": "الساعة اللي بنبطّل بعدها صوت", "def": 22, "lo": 0, "hi": 23, "value": 22}, {"key": "quiet_to", "section": "الإشعارات", "title": "نهاية الهدوء", "hint": "", "def": 9, "lo": 0, "hi": 23, "value": 9}, {"key": "ai_items_per_day", "section": "الـ AI", "title": "فهم الكلام بالـ AI: مرات في اليوم للشخص", "hint": "بيشتغل بس لما التطبيق مايفهمش لوحده", "def": 10, "lo": 0, "hi": 200, "value": 10}]),
  admin_integrity: () => ({ mode: "log", by_reason: [{ reason: "play_device", platform: "android", n: 4, blocked: 0 }], recent: [{ at: new Date().toISOString(), platform: "android", reason: "play_device", blocked: false, device: "ab".repeat(32), name: "Test" }], top_devices: [{ device: "cd".repeat(32), scans: 21, limited: 6, accounts: 4, blocked: false }], blocked: [] }),
  admin_block_device: () => null, admin_revoke_pro: () => null, admin_adjust_scans: () => 0, admin_force_logout: () => null, admin_lock_group: () => null,
  admin_group: () => ({ id: "g1", name: "رحلة دهب", currency: "EGP", locked: false, created_at: new Date().toISOString(), settlements: 2, members: [{ id: "m1", user_id: "u1", name: "Andrew", role: "owner", ghost: false, joined_at: new Date().toISOString() }], expenses: [{ id: "e1", title: "عشا", amount_cents: 45000, expense_date: "2026-12-20", added_by: "Andrew" }] }),
  admin_config: () => [{ platform: "android", ...cfg }, { platform: "ios", ...cfg }],
  admin_audit_log: (a) => log.slice(0, Number(a.p_limit ?? 100)),
  admin_users: () => users.map((u, i) => ({ id: `u${i}`, display_name: u[0], email: u[1], last_seen_at: iso(u[2]), platform: u[3], scans_7d: u[4], groups: u[5], banned: u[6], app_version: u[7], created_at: iso(40000) })),
  admin_user: (a) => { const i = Number(String(a.p_user).slice(1)); const u = users[i] ?? users[0];
    return { profile: { id: a.p_user, display_name: u[0], created_at: "2026-11-12T10:00:00Z", platform: u[3], app_version: u[7], banned: u[6], ban_reason: u[6] ? "مسح متكرر" : null }, email: u[1], scans_today: 2, bills: 86,
      groups: u[5] ? [{ id: "g", name: "رحلة الساحل", role: "owner" }] : [], devices: [{ platform: u[3], updated_at: iso(1500) }] }; },
  admin_list_campaigns: () => [
    { id: "c1", title_ar: "عرض الويك إند 🍕", audience: "all", platforms: ["android"], send_at: iso(12), repeat: "none", active: false, sent_at: iso(12) },
    { id: "c2", title_ar: "متنساش تقسم فاتورة الخميس", audience: "free", platforms: null, send_at: new Date(now + 864e5).toISOString(), repeat: "weekly", active: true, sent_at: null }],
  admin_scan_stats: () => ({ today: 163, ok_today: 144, total: 980, ok: 870, avg_ms: 6400, avg_items: 7.2, errors: { blurry: 9, not_receipt: 5, timeout: 3, ai_failed: 2 },
    limits_today: { limit_account: 15, limit_device: 5, limit_ip: 2 },
    by_hour: [5.1, 4.8, 4.6, 4.9, 5.2, 5.8, 6.2, 7.4, 8.1, 7.6, 6.9, 6.3, 6.1, 6.0, 6.4, 6.8, 7.0, 7.2, 7.5, 7.9, 7.1, 6.6, 6.0, 5.5].map((s, h) => ({ hour: h, n: 10, avg_ms: s * 1000 })),
    top_today: [{ kind: "ip", label: "197.34.12…", n: 10, at_limit: true }, { kind: "account", id: "u3", label: "يوسف عادل", n: 3, at_limit: true, banned: false },
      { kind: "device", label: "7f3a0c21e9…", n: 3, at_limit: true }, { kind: "account", id: "u5", label: "عمر خالد", n: 2, at_limit: false, banned: false }] }),
  admin_groups: () => ({ count: 612, avg_members: 4.3, cents_30d: 128000000, sizes: { "2-3": 232, "4-6": 270, "7-10": 86, "11+": 24 },
    expenses_12w: [120, 160, 150, 210, 240, 230, 280, 300, 290, 350, 380, 410].map((n, i) => { const d = new Date(now - (11 - i) * 7 * 864e5); d.setUTCDate(d.getUTCDate() - ((d.getUTCDay() + 6) % 7)); return { week: d.toISOString().slice(0, 10), n }; }),
    groups: [["رحلة الساحل", "مريم أحمد", 8, 10, 46, 1842000], ["شقة المعادي", "كريم سامي", 3, 300, 112, 6430000], ["غدا الشغل", "عمر خالد", 11, 1500, 58, 987000], ["عيد ميلاد نور", "أحمد رامي", 6, 4300, 9, 415000], ["الكورة يوم الخميس", "يوسف عادل", 12, 10000, 21, 360000]]
      .map(([name, owner, members, m, expenses, cents], i) => ({ id: `g${i}`, name, owner, members, last_activity: iso(m as number), expenses, cents })) }),
  admin_version_counts: () => ({ 101: 214, 105: 1030, 106: 2500 }),
  admin_list_offers: () => [
    { id: "o1", shop_name: "بيتزا الشلة", title_ar: "خصم 20% على الطلبات الجماعية", title_en: "", subtitle_ar: "لما تقسّموا الفاتورة على Split", subtitle_en: "", starts_at: iso(9000), ends_at: "2026-12-31T21:59:00Z", active: true, audience: "free", platforms: ["android"], langs: null, min_version: 104, max_version: null },
    { id: "o2", shop_name: "كافيه ركنة", title_ar: "مشروب مجاني للجروبات", title_en: "", subtitle_ar: "", subtitle_en: "", starts_at: "2026-12-20T00:00:00Z", ends_at: null, active: true, audience: "all", platforms: null, langs: ["ar"], min_version: null, max_version: null },
    { id: "o3", shop_name: "برجر بلس", title_ar: "وجبة رابعة ببلاش", title_en: "", subtitle_ar: "", subtitle_en: "", starts_at: iso(30000), ends_at: "2026-12-15T00:00:00Z", active: true, audience: "pro", platforms: null, langs: null, min_version: null, max_version: null }],
  admin_pro_stats: () => ({ active: 186, granted: 3, canceled_30d: 6, renew_7d: 29, new_12w: [4, 6, 5, 9, 8, 11, 10, 12, 15, 13, 17, 14].map((n, i) => ({ week: day(77 - i * 7), n })),
    recent: [{ user_id: "u0", display_name: "مريم أحمد", product_id: "split_pro", status: "active", expires_at: "2027-12-18T00:00:00Z", updated_at: iso(60) },
      { user_id: "u5", display_name: "عمر خالد", product_id: "split_pro", status: "grace", expires_at: "2026-12-25T00:00:00Z", updated_at: iso(600) },
      { user_id: "u4", display_name: "سلمى فؤاد", product_id: "split_pro", status: "canceled", expires_at: "2026-12-20T00:00:00Z", updated_at: iso(3000) },
      { user_id: "u7", display_name: "أحمد رامي", product_id: "admin_grant", status: "active", expires_at: "2027-01-03T00:00:00Z", updated_at: iso(5000) }] }),
};
