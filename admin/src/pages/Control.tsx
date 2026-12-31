/**
 * 04 التحكم في التطبيق — canvas artboard "Control.dc.html": flags, Home banner, forced update, support + store.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useEffect, useMemo, useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { Btn, C, ErrorBox, Grid, Loading, Page, Pills, Toggle, card, h2, input, label } from "../ui";
import { n } from "../format";

type Rollout = { pct?: number; users?: string[]; min_version?: number };
type Label = { kind: "new" | "beta"; until?: string };
type Cfg = { platform: string; flags: Record<string, boolean>; labels?: Record<string, Label>; maintenance: boolean; maintenance_ar: string; maintenance_en: string; rollouts: Record<string, Rollout>; config_values: Record<string, string>; banner_ar: string; banner_en: string; banner_kind: "info" | "warning"; banner_until: string | null; min_version: number; latest_version: number; store_url: string; support_email: string };
const FLAGS: [string, string, string][] = [
  ["scan", "المسح بالكاميرا", "لو اتقفل، زرار المسح يقول «متوقف مؤقتاً»"],
  ["groups", "إنشاء جروبات جديدة", "الجروبات الموجودة بتفضل شغالة"],
  ["offers", "العروض في الرئيسية", "بيخفي كل العروض"],
  ["pro", "اشتراكات Pro الجديدة", "اللي مشترك بيفضل Pro (نسخة الـ Pro بس)"],
  ["profiles", "البروفايل العام", "لينكات البروفايل، فتح بروفايل حد، الـ QR"],
  ["profile_search", "البحث بالـ @username", "خانة «دوّر على صاحبك»"],
  ["share_card", "كارت الستوري", "لو اتقفل، «شارك كارتك» بيشارك اللينك بس"],
  ["receipt_studio", "استوديو الفاتورة", "الثيمات والأنيميشن عند مشاركة الفاتورة"],
  ["memories", "ذكرياتي", "صفحة الذكريات وملخّص السنة"],
  ["recap_year", "قسمتك: السنة", "بتظهر من 20 ديسمبر لـ 31 يناير؛ اللي في القايمة بيشوفوها أي يوم"],
  ["group_summary", "ملخص الجروب", "كل واحد دفع كام وعلى إيه، جوه كل جروب"],
  ["analysis", "تحليلك", "تحليل صرف اليوزر من البروفايل؛ التصنيف والأسعار والضريبة لـ Pro"],
  ["home_shopping", "هات معاك", "ليستة طلبات البيت جوه جروب البيت"],
  ["home_bills", "فواتير البيت", "مين يدفع إيه وإمتى، والتذكير"],
  ["home_urgent", "هات معاك: الضروري", "إشعار بصوت لطلب ضروري؛ لو اتقفل بيتضاف كطلب عادي"],
  ["home_suggest", "هات معاك: الاقتراحات", "«متأكد البيت مش محتاج حاجة؟»"],
  ["home_voice", "هات معاك: الفويس", "زرار المايك"],
  ["home_ai", "هات معاك: فهم الكلام بالـ AI", "للكلام اللي التطبيق مايفهمهوش لوحده؛ بيتكلف"],
  ["home_widget", "الـ widgets", "لو اتقفلت، الـ widget بتقول «متوقفة مؤقتاً»"],
  ["recap_month", "قسمتك: الشهر", "بتظهر أول 10 أيام من كل شهر عن الشهر اللي فات؛ اللي في القايمة بيشوفوها أي يوم"],
];
const VALUE_KEYS: [string, string][] = [["pro_subtitle_ar", "جملة صفحة Pro (عربي)"], ["pro_subtitle_en", "جملة صفحة Pro (English)"]];
const UNTIL: [string, string][] = [["2h", "ساعتين"], ["tonight", "لحد 12 بالليل"], ["1d", "يوم"], ["none", "لحد ما أشيله"]];

export function Control() {
  const cfg = useRpc<Cfg[]>("admin_config");
  // Version + store link are per platform; everything else is saved to both rows.
  const [plat, setPlat] = useState<"android" | "ios">("android");
  const vc = useRpc<Record<string, number>>("admin_version_counts", { p_platform: plat });
  const a = cfg.data?.find((c) => c.platform === "android") ?? cfg.data?.[0];
  const pv = cfg.data?.find((c) => c.platform === plat);
  const [msg, setMsg] = useState<string | null>(null);
  const [banner, setBanner] = useState({ ar: "", en: "", kind: "warning" as "info" | "warning", until: "tonight" });
  const [maint, setMaint] = useState({ ar: "", en: "" });
  const [vals, setVals] = useState<Record<string, string>>({});
  const [roll, setRoll] = useState<{ key: string; pct: string; min: string; users: string } | null>(null);
  const [ver, setVer] = useState({ min: "", latest: "" });
  const [sup, setSup] = useState({ email: "" });
  const [store, setStore] = useState("");
  useEffect(() => {
    if (!a) return;
    setBanner((b) => ({ ...b, ar: a.banner_ar, en: a.banner_en, kind: a.banner_kind }));
    setMaint({ ar: a.maintenance_ar ?? "", en: a.maintenance_en ?? "" });
    setVals(a.config_values ?? {});
    setSup({ email: a.support_email });
  }, [a?.platform, cfg.data]);
  useEffect(() => {
    if (!pv) return;
    setVer({ min: String(pv.min_version), latest: String(pv.latest_version) });
    setStore(pv.store_url ?? "");
  }, [plat, cfg.data]);

  const counts = useMemo(() => {
    const c = vc.data ?? {}; const min = Number(ver.min) || 0, latest = Number(ver.latest) || 0;
    let blocked = 0, nudged = 0;
    for (const [v, k] of Object.entries(c)) { const x = Number(v); if (x < min) blocked += k; else if (x < latest) nudged += k; }
    return { blocked, nudged };
  }, [vc.data, ver]);

  const patch = async (p: Record<string, unknown>, platform: string | null, ok: string) => {
    setMsg(null);
    try { await rpc("admin_update_config", { p_patch: p, p_platform: platform }); setMsg(ok); cfg.reload(); } catch (e) { setMsg(String((e as Error).message)); }
  };
  if (cfg.error) return <Page title="التحكم في التطبيق"><ErrorBox error={cfg.error} /></Page>;
  if (!a) return <Page title="التحكم في التطبيق"><Loading /></Page>;
  const flagOn = (k: string) => a.flags?.[k] !== false;
  const warn = banner.kind === "warning";

  return (
    <Page title="التحكم في التطبيق" sub={<>كل تغيير هنا بيوصل للمستخدمين أول ما يفتحوا التطبيق، من غير update{msg && <span style={{ color: C.lime }}> · {msg}</span>}</>}>
      <Grid cols={2} gap={16}>
        <section style={{ ...card, gap: 6 }}>
          <h2 style={{ ...h2, margin: "0 0 8px" }}>الميزات</h2>
          {FLAGS.map(([k, t, hint]) => (
            <div key={k} style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12, padding: "12px 0", borderTop: `1px solid ${C.rowLine}` }}>
              <div style={{ display: "flex", flexDirection: "column", gap: 3 }}><span style={{ fontSize: 15, fontWeight: 600 }}>{t}</span><span style={{ fontSize: 12, color: C.text2 }}>{hint}</span></div>
              <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                <button type="button" onClick={() => setRoll(roll?.key === k ? null : { key: k, ...rolloutForm(a.rollouts?.[k]) })} style={{ background: "none", border: 0, color: a.rollouts?.[k] ? C.lime : C.text2, font: "inherit", fontSize: 12, cursor: "pointer", minHeight: 44 }}>
                  {a.rollouts?.[k] ? rolloutLabel(a.rollouts[k]) : "للكل"}
                </button>
                <LabelPicker value={a.labels?.[k]} onChange={(l) => patch({ labels: { [k]: l } }, null, l ? `«${t}» عليها علامة «${l.kind === "new" ? "جديد" : "تجريبي"}»` : `شلنا العلامة من «${t}»`)} />
                <Toggle label={t} on={flagOn(k)} onChange={(v) => { if (v || confirm(`متأكد إنك عايز توقف «${t}» لكل المستخدمين؟`)) patch({ flags: { [k]: v } }, null, v ? `«${t}» اشتغل` : `«${t}» اتقفل`); }} />
              </div>
              {roll?.key === k && (
                <div style={{ flexBasis: "100%", display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 10, background: C.inner, borderRadius: 16, padding: 12 }}>
                  <label style={label}>نسبة المستخدمين ٪<input inputMode="numeric" value={roll.pct} onChange={(e) => setRoll({ ...roll, pct: e.target.value.replace(/\D/g, "").slice(0, 3) })} style={input} /></label>
                  <label style={label}>من نسخة كام<input inputMode="numeric" value={roll.min} placeholder="أي نسخة" onChange={(e) => setRoll({ ...roll, min: e.target.value.replace(/\D/g, "") })} style={input} /></label>
                  <label style={{ ...label, gridColumn: "1 / -1" }}>مستخدمين يشوفوها دايماً (IDs من صفحة المستخدمين، كل واحد في سطر)
                    <textarea dir="ltr" rows={3} value={roll.users} onChange={(e) => setRoll({ ...roll, users: e.target.value })} style={{ ...input, minHeight: 80, fontFamily: "monospace", fontSize: 12 }} /></label>
                  <div style={{ display: "flex", gap: 8, gridColumn: "1 / -1" }}>
                    <Btn onClick={() => {
                      const users = roll.users.split(/[\s,]+/).map((x) => x.trim()).filter((x) => /^[0-9a-f-]{36}$/i.test(x));
                      const r: Rollout = { pct: Math.min(100, Number(roll.pct || 100)), ...(users.length ? { users } : {}), ...(Number(roll.min) ? { min_version: Number(roll.min) } : {}) };
                      patch({ rollouts: { [k]: r } }, null, `«${t}»: ${rolloutLabel(r)}`); setRoll(null);
                    }}>احفظ</Btn>
                    <Btn kind="ghost" onClick={() => { patch({ rollouts: { [k]: null } }, null, `«${t}» للكل`); setRoll(null); }}>للكل</Btn>
                  </div>
                </div>)}
            </div>))}
          <span style={{ fontSize: 12, color: C.text2 }}>الـ flag بيتطبّق في التطبيق والسيرفر الاتنين (المسح، الجروبات، البروفايل). النسبة بتختار نفس الناس كل مرة.</span>
        </section>

        <section style={{ ...card, gap: 14, ...(a.maintenance ? { outline: `2px solid ${C.redText}` } : {}) }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
            <h2 style={h2}>وضع الصيانة</h2>
            <Toggle label="وضع الصيانة" on={!!a.maintenance} onChange={(v) => { if (!v || confirm("التطبيق هيتقفل لكل المستخدمين لحد ما تقفل الصيانة. متأكد؟")) patch({ maintenance: v, maintenance_ar: maint.ar, maintenance_en: maint.en || maint.ar }, null, v ? "الصيانة اشتغلت" : "الصيانة اتقفلت"); }} />
          </div>
          <label style={label}>الرسالة بالعربي<input value={maint.ar} placeholder="بنعمل صيانة سريعة. ارجع كمان شوية 🙏" onChange={(e) => setMaint({ ...maint, ar: e.target.value })} style={input} /></label>
          <label style={label}>English<input dir="ltr" value={maint.en} placeholder="We're doing quick maintenance. Please check back soon 🙏" onChange={(e) => setMaint({ ...maint, en: e.target.value })} style={input} /></label>
          <span style={{ fontSize: 12, color: C.text2 }}>بيقفل التطبيق بشاشة فيها الرسالة وزرار «جرّب تاني»، والسيرفر كمان بيوقف المسح والكتابة في الجروبات. الأبلكيشن بيشوف التغيير أول ما يرجع من الخلفية.</span>
          <div><Btn kind="secondary" onClick={() => patch({ maintenance_ar: maint.ar, maintenance_en: maint.en || maint.ar }, null, "الرسالة اتحفظت")}>احفظ الرسالة</Btn></div>
        </section>

        <section style={{ ...card, gap: 14 }}>
          <h2 style={h2}>قيم بتتغيّر من هنا</h2>
          {VALUE_KEYS.map(([k, t]) => (
            <label key={k} style={label}>{t}<input dir={k.endsWith("_en") ? "ltr" : "rtl"} value={vals[k] ?? ""} placeholder="فاضي = النص الأصلي" onChange={(e) => setVals({ ...vals, [k]: e.target.value })} style={input} /></label>))}
          <div><Btn kind="secondary" onClick={() => patch({ config_values: Object.fromEntries(Object.entries(vals).filter(([, v]) => v.trim())) }, null, "القيم اتحفظت")}>احفظ القيم</Btn></div>
        </section>

        <Keys onSaved={setMsg} />

        <section style={{ ...card, gap: 14 }}>
          <h2 style={h2}>البانر في الرئيسية</h2>
          <label style={label}>بالعربي<input value={banner.ar} onChange={(e) => setBanner({ ...banner, ar: e.target.value })} style={input} /></label>
          <label style={label}>English<input dir="ltr" value={banner.en} onChange={(e) => setBanner({ ...banner, en: e.target.value })} style={input} /></label>
          <Pills dim options={[["info", "معلومة"], ["warning", "تحذير"]]} value={banner.kind} onChange={(k) => setBanner({ ...banner, kind: k })} />
          <Pills dim options={UNTIL} value={banner.until} onChange={(u) => setBanner({ ...banner, until: u })} />
          {banner.ar && <div style={{ borderRadius: 16, padding: "14px 16px", fontSize: 14, ...(warn ? { background: C.redBg, color: C.redText } : { background: C.mint, color: C.mintText }) }}>{banner.ar}</div>}
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <Btn onClick={() => patch({ banner_ar: banner.ar, banner_en: banner.en || banner.ar, banner_kind: banner.kind, banner_until: untilIso(banner.until) }, null, "البانر اتحفظ")}>احفظ {UNTIL.find(([k]) => k === banner.until)?.[1]}</Btn>
            <Btn kind="ghost" onClick={() => { setBanner({ ...banner, ar: "", en: "" }); patch({ banner_ar: "", banner_en: "", banner_until: null }, null, "البانر اتشال"); }}>شيل البانر</Btn>
          </div>
        </section>

        <section style={{ ...card, gap: 14 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
            <h2 style={h2}>التحديث</h2>
            <Pills options={[["android", "Android"], ["ios", "iOS"]]} value={plat} onChange={(v) => setPlat(v)} />
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 12 }}>
            <label style={label}>أقل نسخة مسموحة (إجباري)<input inputMode="numeric" value={ver.min} onChange={(e) => setVer({ ...ver, min: e.target.value.replace(/\D/g, "") })} style={input} /></label>
            <label style={label}>آخر نسخة (اقتراح)<input inputMode="numeric" value={ver.latest} onChange={(e) => setVer({ ...ver, latest: e.target.value.replace(/\D/g, "") })} style={input} /></label>
          </div>
          <label style={label}>{plat === "ios" ? "رابط App Store" : "رابط Google Play"}
            <div style={{ display: "grid", gridTemplateColumns: "minmax(0, 1fr) auto", gap: 8 }}>
              <input dir="ltr" value={store} placeholder={plat === "ios" ? "https://apps.apple.com/app/id6850379074" : "https://play.google.com/store/apps/details?id=com.aa.split"} onChange={(e) => setStore(e.target.value)} style={{ ...input, width: "100%", minWidth: 0 }} />
              <Btn kind="secondary" disabled={store.trim() === (pv?.store_url ?? "")} onClick={() => patch({ store_url: store.trim() }, plat, "الرابط اتحفظ")}>احفظ</Btn>
            </div>
          </label>
          <div style={{ background: C.redBg, color: C.redText, borderRadius: 16, padding: "12px 14px", fontSize: 14 }}>{n(counts.blocked)} مستخدم نشط هيتقفل عليهم التطبيق لحد ما يحدّثوا</div>
          <div style={{ background: C.inner, borderRadius: 16, padding: "12px 14px", fontSize: 14, color: C.text3 }}>{n(counts.nudged)} هيشوفوا رسالة «فيه تحديث جديد»</div>
          <div><Btn onClick={() => {
            const min = Number(ver.min);
            if (!min) { setMsg("اكتب أقل نسخة"); return; }
            // "latest" below "min" makes no sense: raise it to min (forced update wins).
            const latest = Math.max(Number(ver.latest) || min, min);
            setVer({ min: String(min), latest: String(latest) });
            if (counts.blocked && !confirm(`${counts.blocked} مستخدم هيتقفل عليهم التطبيق. نكمل؟`)) return;
            patch({ min_version: min, latest_version: latest }, plat, `نسخ ${plat === "ios" ? "iOS" : "Android"} اتحفظت`);
          }}>احفظ النسخ</Btn></div>
          {msg && <span style={{ fontSize: 13, color: C.lime }}>{msg}</span>}
        </section>

        <section style={{ ...card, gap: 14 }}>
          <h2 style={h2}>الدعم</h2>
          <label style={label}>إيميل الدعم («ابعتلنا رأيك»)<input dir="ltr" type="email" value={sup.email} onChange={(e) => setSup({ ...sup, email: e.target.value })} placeholder="support@your-domain.com" style={input} /></label>
          <span style={{ fontSize: 12, color: C.text2 }}>لو الإيميل فاضي، زرار «ابعتلنا رأيك» مش بيظهر.</span>
          <div><Btn onClick={() => patch({ support_email: sup.email.trim() }, null, "اتحفظ")}>احفظ</Btn></div>
        </section>
      </Grid>
    </Page>
  );
}

const inDays = (d: number) => new Date(Date.now() + d * 864e5).toISOString().slice(0, 10);

/** "New" / "Beta" next to a feature in the app. With an end date it disappears by itself. */
function LabelPicker({ value, onChange }: { value?: Label; onChange: (l: Label | null) => void }) {
  const key = value ? value.kind + (value.until ? ":" + value.until : "") : "";
  return (
    <select aria-label="علامة الميزة" value={key} style={{ ...input, minHeight: 44, padding: "0 10px", fontSize: 12, width: "auto", ...(value ? { color: C.lime } : {}) }}
      onChange={(e) => { const [kind, until] = e.target.value.split(":"); onChange(kind ? { kind: kind as Label["kind"], ...(until ? { until } : {}) } : null); }}>
      <option value="">من غير علامة</option>
      <option value="new">جديد</option>
      <option value={`new:${inDays(14)}`}>جديد لمدة أسبوعين</option>
      <option value={`new:${inDays(30)}`}>جديد لمدة شهر</option>
      <option value="beta">تجريبي</option>
      {value?.until && <option value={key}>{value.kind === "new" ? "جديد" : "تجريبي"} لحد {value.until}</option>}
    </select>);
}

type Key = { key: string; section: string; title: string; hint: string; def: number; lo: number; hi: number; value: number };

/** Every number the server uses, drawn from public.setting_defs: a new key shows up here without a dashboard change. */
function Keys({ onSaved }: { onSaved: (m: string) => void }) {
  const d = useRpc<Key[]>("admin_setting_defs");
  const [form, setForm] = useState<Record<string, string>>({});
  useEffect(() => { if (d.data) setForm(Object.fromEntries(d.data.map((k) => [k.key, String(k.value)]))); }, [d.data]);
  if (d.error) return <ErrorBox error={d.error} />;
  if (!d.data) return <Loading />;
  const save = async (k: Key, v: number | null) => {
    try { await rpc("admin_setting_def_set", { p_key: k.key, p_value: v }); onSaved(`«${k.title}» اتحفظ`); d.reload(); } catch (e) { onSaved(String((e as Error).message)); }
  };
  return (
    <section style={{ ...card, gap: 14 }}>
      <h2 style={h2}>المفاتيح</h2>
      <span style={{ fontSize: 12, color: C.text2 }}>بتشتغل على السيرفر أول ما تحفظ، من غير update.</span>
      {[...new Set(d.data.map((k) => k.section))].map((sec) => (
        <details key={sec} style={{ borderTop: `1px solid ${C.rowLine}`, paddingTop: 10 }}>
          <summary style={{ cursor: "pointer", fontSize: 15, fontWeight: 600, minHeight: 36 }}>{sec}</summary>
          <div style={{ display: "flex", flexDirection: "column", gap: 14, paddingTop: 8 }}>
            {d.data!.filter((k) => k.section === sec).map((k) => {
              const v = form[k.key] ?? "", num = Number(v), bad = v === "" || num < k.lo || num > k.hi;
              return (
                <label key={k.key} style={label}>{k.title}
                  <div style={{ display: "grid", gridTemplateColumns: "minmax(0, 1fr) auto auto", gap: 8 }}>
                    <input inputMode="numeric" value={v} onChange={(e) => setForm({ ...form, [k.key]: e.target.value.replace(/\D/g, "") })} style={{ ...input, width: "100%", minWidth: 0 }} />
                    <Btn kind="secondary" disabled={bad || num === k.value} onClick={() => save(k, num)}>احفظ</Btn>
                    {k.value !== k.def && <Btn kind="ghost" onClick={() => save(k, null)}>رجّع {k.def}</Btn>}
                  </div>
                  <span style={{ fontSize: 12, color: bad ? C.redText : C.text2 }}>{[k.hint, `من ${k.lo} لـ ${k.hi}`].filter(Boolean).join(" · ")}</span>
                </label>);
            })}
          </div>
        </details>))}
    </section>);
}

function rolloutForm(r?: Rollout) {
  return { pct: String(r?.pct ?? 100), min: r?.min_version ? String(r.min_version) : "", users: (r?.users ?? []).join("\n") };
}

function rolloutLabel(r: Rollout): string {
  const parts = [`${r.pct ?? 100}٪`];
  if (r.users?.length) parts.push(`+${r.users.length} مستخدم`);
  if (r.min_version) parts.push(`من ${r.min_version}`);
  return parts.join(" · ");
}

function untilIso(k: string): string | null {
  const now = new Date();
  if (k === "2h") return new Date(now.getTime() + 2 * 3600e3).toISOString();
  if (k === "1d") return new Date(now.getTime() + 864e5).toISOString();
  if (k === "tonight") { const d = new Date(now); d.setHours(24, 0, 0, 0); return d.toISOString(); }
  return null;
}
