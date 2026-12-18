/**
 * 01 نظرة عامة — canvas artboard "Main.dc.html".
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { useRpc } from "../useRpc";
import { AxisLabels, Alert, Bars, C, Card, ErrorBox, Grid, Kpi, Loading, MeterRows, Page, Pills, date, td } from "../uiAll";
import { ago, n, pct } from "../format";

type Day = { day: string; ok: number; fail: number; limit: number };
type Hour = { hour: string; ok: number; fail: number; limit: number };
type O = {
  users: number; new_today: number; new_7d: number; dau: number; mau: number; scans_today: number; scans_ok_today: number;
  scans_limit_today: number; scans_fail_1h: number; scans_1h: number; groups: number; groups_7d: number; bills_saved: number; bills_7d: number;
  pushes_7d: number; banned: number; platforms: Record<string, number>; below_min: number;
  funnel: { signed_in: number; scanned: number; saved_bill: number; in_group: number }; scans_30d: Day[]; scans_24h: Hour[];
};
type Cfg = { platform: string; flags: Record<string, boolean>; banner_ar: string; banner_until: string | null };
type Log = { id: number; at: string; admin: string; action: string; target: string; payload: Record<string, unknown> };

const FLAG_NAMES: Record<string, string> = { scan: "المسح", groups: "الجروبات", offers: "العروض", pro: "Pro" };

export function Overview() {
  const [range, setRange] = useState<"today" | "7d" | "30d">("7d");
  const o = useRpc<O>("admin_overview");
  const cfg = useRpc<Cfg[]>("admin_config");
  const log = useRpc<Log[]>("admin_audit_log", { p_limit: 4 });
  if (o.error) return <Page title="نظرة عامة"><ErrorBox error={o.error} /></Page>;
  if (!o.data) return <Page title="نظرة عامة"><Loading /></Page>;
  const d = { ...o.data, scans_24h: o.data.scans_24h ?? [], scans_30d: o.data.scans_30d ?? [], platforms: o.data.platforms ?? {}, funnel: o.data.funnel ?? { signed_in: 0, scanned: 0, saved_bill: 0, in_group: 0 } };

  // Chart: same stacked bars as the design (ok / failed / hit the limit).
  const series = range === "today"
    ? d.scans_24h.map((h) => [h.ok, h.fail, h.limit])
    : fillDays(d.scans_30d, range === "7d" ? 7 : 30).map((x) => [x.ok, x.fail, x.limit]);
  const axis = range === "today" ? ["من 24 ساعة", "دلوقتي"] : [date(daysAgo(range === "7d" ? 6 : 29)), "النهارده"];

  const alerts: { tone: "red" | "lime" | "grey"; text: string }[] = [];
  const failPct = pct(d.scans_fail_1h, d.scans_1h);
  if (d.scans_1h >= 5 && failPct >= 10) alerts.push({ tone: "red", text: `نسبة فشل المسح ${failPct}% في آخر ساعة` });
  const c0 = cfg.data?.[0];
  if (c0?.banner_ar && (!c0.banner_until || new Date(c0.banner_until) > new Date()))
    alerts.push({ tone: "lime", text: c0.banner_until ? `بانر شغال لحد ${new Date(c0.banner_until).toLocaleTimeString("ar-EG-u-nu-latn", { hour: "numeric", minute: "2-digit" })}` : "بانر شغال" });
  for (const [k, v] of Object.entries(c0?.flags ?? {})) if (v === false) alerts.push({ tone: "grey", text: `مفتاح «${FLAG_NAMES[k] ?? k}» متوقف` });

  const totalPlat = Object.values(d.platforms).reduce((a, b) => a + b, 0);
  const f = d.funnel;
  return (
    <Page title="نظرة عامة" sub={`آخر تحديث ${ago(new Date().toISOString())}`}
      actions={<Pills options={[["today", "النهارده"], ["7d", "7 أيام"], ["30d", "30 يوم"]]} value={range} onChange={setRange} />}>
      {alerts.length > 0 && <section aria-label="تنبيهات" style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>{alerts.map((a) => <Alert key={a.text} tone={a.tone}>{a.text}</Alert>)}</section>}

      <Grid cols={4}>
        <Kpi label="كل المستخدمين" value={n(d.users)} delta={`+${n(d.new_7d)} الأسبوع ده`} tone="up" />
        <Kpi label="نشطين النهارده" value={n(d.dau)} delta={`${n(d.new_today)} جديد النهارده`} tone={d.new_today > 0 ? "up" : "mute"} />
        <Kpi label="نشطين في الشهر" value={n(d.mau)} delta={`${pct(d.mau, d.users)}% من الكل`} />
        <Kpi label="مسح النهارده" value={n(d.scans_today - d.scans_limit_today)} delta={`نجاح ${pct(d.scans_ok_today, d.scans_today - d.scans_limit_today)}%`} />
        <Kpi label="جروبات" value={n(d.groups)} delta={`+${n(d.groups_7d)} الأسبوع ده`} tone="up" />
        <Kpi label="حسابات موقوفة" value={n(d.banned)} />
        <Kpi label="فواتير محفوظة" value={n(d.bills_saved)} delta={`+${n(d.bills_7d)}`} tone="up" />
        <Kpi label="إشعارات اتبعتت" value={n(d.pushes_7d)} delta="آخر 7 أيام" />
      </Grid>

      <Grid cols={3}>
        <Card title="المسح" span={2} style={{ gap: 16 }} right={
          <div style={{ display: "flex", gap: 14, fontSize: 12, color: C.text2 }}>
            <Legend color={C.green} t="نجح" /><Legend color={C.red} t="فشل" /><Legend color={C.grey} t="وصل للحد" />
          </div>}>
          <Bars values={[]} color="" height={220} label="رسم أعمدة للمسح" stacked={{ values: series, colors: [C.green, C.red, C.grey] }} />
          <AxisLabels start={axis[0]} end={axis[1]} />
        </Card>
        <Card title="رحلة المستخدم" style={{ gap: 14 }}>
          <MeterRows thick={10} rows={[
            { label: "سجلوا دخول", value: n(f.signed_in), pct: 100 },
            { label: "أول مسح", value: n(f.scanned), pct: pct(f.scanned, f.signed_in) },
            { label: "أول تقسيم اتحفظ", value: n(f.saved_bill), pct: pct(f.saved_bill, f.signed_in) },
            { label: "أول جروب", value: n(f.in_group), pct: pct(f.in_group, f.signed_in) },
          ]} />
        </Card>
      </Grid>

      <Grid cols={3}>
        <Card title="المنصات والنسخ">
          {Object.entries(d.platforms).map(([p, c]) => (
            <div key={p} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}><span>{p === "android" ? "Android" : p === "ios" ? "iOS" : "مش معروف"}</span><span>{pct(c, totalPlat)}%</span></div>))}
          <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, color: C.redText }}><span>على نسخة أقدم من الحد الأدنى</span><span>{n(d.below_min)}</span></div>
        </Card>
        <Card title="آخر الأحداث" span={2} style={{ gap: 10 }} right={<a href="#/audit" style={{ fontSize: 13 }}>السجل كامل</a>}>
          {log.data?.length ? log.data.map((e) => (
            <div key={e.id} style={{ display: "flex", justifyContent: "space-between", gap: 12, fontSize: 14, padding: "10px 0", borderTop: `1px solid ${C.rowLine}` }}>
              <span>{describe(e)}</span><span style={{ color: C.text2, whiteSpace: "nowrap" }}>{ago(e.at)}</span>
            </div>)) : <span style={{ ...td, padding: 0, fontSize: 14, color: C.text2 }}>مفيش أحداث لسه</span>}
        </Card>
      </Grid>
    </Page>
  );
}

const Legend = ({ color, t }: { color: string; t: string }) =>
  <span style={{ display: "flex", alignItems: "center", gap: 6 }}><span style={{ width: 10, height: 10, borderRadius: 3, background: color }} />{t}</span>;

const daysAgo = (k: number) => new Date(Date.now() - k * 864e5).toISOString();
function fillDays(rows: Day[], count: number): Day[] {
  const by = new Map(rows.map((r) => [r.day, r]));
  return Array.from({ length: count }, (_, i) => {
    const key = daysAgo(count - 1 - i).slice(0, 10);
    return by.get(key) ?? { day: key, ok: 0, fail: 0, limit: 0 };
  });
}

export function describe(e: Log): string {
  const p = e.payload ?? {};
  switch (e.action) {
    case "ban": return `${e.admin ?? "أدمن"} وقف حساب — ${String(p.reason ?? "")}`;
    case "unban": return `${e.admin ?? "أدمن"} رجّع حساب`;
    case "reset_scans": return `${e.admin ?? "أدمن"} صفّر مسح النهارده لمستخدم`;
    case "update_config": return `${e.admin ?? "أدمن"} غيّر إعدادات التطبيق`;
    case "save_campaign": return `${e.admin ?? "أدمن"} حفظ إشعار «${String(p.title_ar ?? "")}»`;
    case "save_offer": return `${e.admin ?? "أدمن"} حفظ عرض «${String(p.title_ar ?? p.shop_name ?? "")}»`;
    case "grant_pro": return `${e.admin ?? "أدمن"} إدّى Pro لمدة ${String(p.days)} يوم`;
    default: return `${e.admin ?? "أدمن"} · ${e.action}`;
  }
}
