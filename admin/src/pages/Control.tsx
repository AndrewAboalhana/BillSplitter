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

type Cfg = { platform: string; flags: Record<string, boolean>; banner_ar: string; banner_en: string; banner_kind: "info" | "warning"; banner_until: string | null; min_version: number; latest_version: number; store_url: string; support_email: string };
const FLAGS: [string, string, string][] = [
  ["scan", "المسح بالكاميرا", "لو اتقفل، زرار المسح يقول «متوقف مؤقتاً»"],
  ["groups", "إنشاء جروبات جديدة", "الجروبات الموجودة بتفضل شغالة"],
  ["offers", "العروض في الرئيسية", "بيخفي كل العروض"],
  ["pro", "اشتراكات Pro الجديدة", "اللي مشترك بيفضل Pro (نسخة الـ Pro بس)"],
];
const UNTIL: [string, string][] = [["2h", "ساعتين"], ["tonight", "لحد 12 بالليل"], ["1d", "يوم"], ["none", "لحد ما أشيله"]];

export function Control() {
  const cfg = useRpc<Cfg[]>("admin_config");
  const vc = useRpc<Record<string, number>>("admin_version_counts", { p_platform: "android" });
  const a = cfg.data?.find((c) => c.platform === "android") ?? cfg.data?.[0];
  const [msg, setMsg] = useState<string | null>(null);
  const [banner, setBanner] = useState({ ar: "", en: "", kind: "warning" as "info" | "warning", until: "tonight" });
  const [ver, setVer] = useState({ min: "", latest: "" });
  const [sup, setSup] = useState({ email: "", store: "" });
  useEffect(() => {
    if (!a) return;
    setBanner((b) => ({ ...b, ar: a.banner_ar, en: a.banner_en, kind: a.banner_kind }));
    setVer({ min: String(a.min_version), latest: String(a.latest_version) });
    setSup({ email: a.support_email, store: a.store_url });
  }, [a?.platform, cfg.data]);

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
            <div key={k} style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, padding: "12px 0", borderTop: `1px solid ${C.rowLine}` }}>
              <div style={{ display: "flex", flexDirection: "column", gap: 3 }}><span style={{ fontSize: 15, fontWeight: 600 }}>{t}</span><span style={{ fontSize: 12, color: C.text2 }}>{hint}</span></div>
              <Toggle label={t} on={flagOn(k)} onChange={(v) => { if (v || confirm(`متأكد إنك عايز توقف «${t}» لكل المستخدمين؟`)) patch({ flags: { [k]: v } }, null, v ? `«${t}» اشتغل` : `«${t}» اتقفل`); }} />
            </div>))}
        </section>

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
          <h2 style={h2}>التحديث (Android)</h2>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 12 }}>
            <label style={label}>أقل نسخة مسموحة (إجباري)<input inputMode="numeric" value={ver.min} onChange={(e) => setVer({ ...ver, min: e.target.value.replace(/\D/g, "") })} style={input} /></label>
            <label style={label}>آخر نسخة (اقتراح)<input inputMode="numeric" value={ver.latest} onChange={(e) => setVer({ ...ver, latest: e.target.value.replace(/\D/g, "") })} style={input} /></label>
          </div>
          <div style={{ background: C.redBg, color: C.redText, borderRadius: 16, padding: "12px 14px", fontSize: 14 }}>{n(counts.blocked)} مستخدم نشط هيتقفل عليهم التطبيق لحد ما يحدّثوا</div>
          <div style={{ background: C.inner, borderRadius: 16, padding: "12px 14px", fontSize: 14, color: C.text3 }}>{n(counts.nudged)} هيشوفوا رسالة «فيه تحديث جديد»</div>
          <div><Btn onClick={() => {
            const min = Number(ver.min);
            if (!min) { setMsg("اكتب أقل نسخة"); return; }
            // "latest" below "min" makes no sense: raise it to min (forced update wins).
            const latest = Math.max(Number(ver.latest) || min, min);
            setVer({ min: String(min), latest: String(latest) });
            if (counts.blocked && !confirm(`${counts.blocked} مستخدم هيتقفل عليهم التطبيق. نكمل؟`)) return;
            patch({ min_version: min, latest_version: latest }, "android", "النسخ اتحفظت");
          }}>احفظ النسخ</Btn></div>
          {msg && <span style={{ fontSize: 13, color: C.lime }}>{msg}</span>}
        </section>

        <section style={{ ...card, gap: 14 }}>
          <h2 style={h2}>الدعم والمتجر</h2>
          <label style={label}>إيميل الدعم («ابعتلنا رأيك»)<input dir="ltr" type="email" value={sup.email} onChange={(e) => setSup({ ...sup, email: e.target.value })} placeholder="support@your-domain.com" style={input} /></label>
          <label style={label}>رابط Google Play<input dir="ltr" value={sup.store} onChange={(e) => setSup({ ...sup, store: e.target.value })} style={input} /></label>
          <span style={{ fontSize: 12, color: C.text2 }}>لو الإيميل فاضي، زرار «ابعتلنا رأيك» مش بيظهر.</span>
          <div><Btn onClick={async () => { await patch({ support_email: sup.email.trim() }, null, "اتحفظ"); await patch({ store_url: sup.store.trim() }, "android", "اتحفظ"); }}>احفظ</Btn></div>
        </section>
      </Grid>
    </Page>
  );
}

function untilIso(k: string): string | null {
  const now = new Date();
  if (k === "2h") return new Date(now.getTime() + 2 * 3600e3).toISOString();
  if (k === "1d") return new Date(now.getTime() + 864e5).toISOString();
  if (k === "tonight") { const d = new Date(now); d.setHours(24, 0, 0, 0); return d.toISOString(); }
  return null;
}
