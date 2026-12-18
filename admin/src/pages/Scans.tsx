/**
 * 05 المسح والـ AI — canvas artboard "Scans.dc.html".
 *
 * Created by Andrew Abo Alhana — AA
 */
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { AxisLabels, Bars, C, Card, Chip, ErrorBox, Grid, Kpi, Loading, MeterRows, Page, Table, td, tr } from "../ui";
import { n, pct } from "../format";

type S = {
  today: number; ok_today: number; total: number; ok: number; avg_ms: number | null; avg_items: number | null;
  errors: Record<string, number>; limits_today: Record<string, number>; by_hour: { hour: number; n: number; avg_ms: number | null }[];
  top_today: { kind: "account" | "ip" | "device"; id?: string; label: string; n: number; banned?: boolean; at_limit: boolean }[];
};
const ERR: Record<string, string> = { ai_failed: "الـ AI مقدرش يقرا الفاتورة" };
const KIND: Record<string, string> = { account: "حساب", ip: "IP", device: "جهاز" };

export function Scans() {
  const s = useRpc<S>("admin_scan_stats", { p_days: 7 });
  if (s.error) return <Page title="المسح والـ AI"><ErrorBox error={s.error} /></Page>;
  if (!s.data) return <Page title="المسح والـ AI"><Loading /></Page>;
  const d = { ...s.data, errors: s.data.errors ?? {}, limits_today: s.data.limits_today ?? {}, by_hour: s.data.by_hour ?? [], top_today: s.data.top_today ?? [], today: s.data.today ?? s.data.total ?? 0, ok_today: s.data.ok_today ?? 0 };
  const lim = d.limits_today;
  const limTotal = Object.values(lim).reduce((a, b) => a + b, 0);
  const hours = Array.from({ length: 24 }, (_, h) => d.by_hour.find((x) => x.hour === h)?.avg_ms ?? 0).map((ms) => ms / 1000);
  const errTotal = Object.values(d.errors).reduce((a, b) => a + b, 0);

  return (
    <Page title="المسح والـ AI" sub="نجاح المسح والسرعة والاستخدام الزيادة · آخر 7 أيام">
      <Grid cols={4}>
        <Kpi label="مسح النهارده" value={n(d.today)} delta={`نجاح ${pct(d.ok_today, d.today)}%`} />
        <Kpi label="متوسط الوقت" value={d.avg_ms ? `${(d.avg_ms / 1000).toFixed(1)} ث` : "—"} delta="آخر 7 أيام" />
        <Kpi label="متوسط الأصناف" value={d.avg_items ?? "—"} delta="لكل فاتورة" />
        <Kpi label="وصلوا للحد" value={n(limTotal)} delta={`الحساب ${lim.limit_account ?? 0} · الجهاز ${lim.limit_device ?? 0} · IP ${lim.limit_ip ?? 0}`} />
      </Grid>
      <Grid cols={3}>
        <Card title="متوسط وقت المسح (ثانية) حسب الساعة" span={2}>
          <Bars values={hours} color={C.green} label="وقت المسح على مدار اليوم" />
          <AxisLabels start="12 ص" end="11 م" />
        </Card>
        <Card title="أسباب الفشل">
          {errTotal ? <MeterRows color={C.red} rows={Object.entries(d.errors).sort((a, b) => b[1] - a[1]).map(([k, v]) => ({ label: ERR[k] ?? k, value: v, pct: pct(v, errTotal) }))} />
            : <span style={{ fontSize: 14, color: C.text2 }}>مفيش فشل في آخر 7 أيام</span>}
        </Card>
      </Grid>
      <Grid cols={3}>
        <Card title="أكتر حسابات و أجهزة و IPs استخداماً النهارده" span={2}>
          <Table cols={["المصدر", "النوع", "مسح", "الحالة", ""]}>
            {d.top_today.map((r, i) => (
              <tr key={i} style={tr}>
                <td style={{ ...td, ...(r.kind === "account" ? {} : { direction: "ltr", textAlign: "right" }) }}>{r.label}</td>
                <td style={{ ...td, color: C.text3 }}>{KIND[r.kind]}</td>
                <td style={td}>{r.n}</td>
                <td style={td}>{r.banned ? <Chip kind="r">موقوف</Chip> : r.at_limit ? <Chip kind="r">وصل للحد</Chip> : <Chip kind="g">عادي</Chip>}</td>
                <td style={td}>{r.kind === "account" && !r.banned && <button onClick={async () => {
                  const why = prompt("سبب الإيقاف؟"); if (!why?.trim()) return;
                  await rpc("admin_set_ban", { p_user: r.id, p_banned: true, p_reason: why.trim() }); s.reload();
                }} style={{ background: C.redBg, color: C.redText, border: 0, borderRadius: 14, padding: "8px 12px", font: "inherit", fontSize: 13, minHeight: 36, cursor: "pointer" }}>أوقف الحساب</button>}</td>
              </tr>))}
            {!d.top_today.length && <tr><td colSpan={5} style={{ ...td, color: C.text2 }}>مفيش مسح النهارده</td></tr>}
          </Table>
        </Card>
        <Card title="الحد اليومي">
          <Line k="مجاني" v="3 مسح" /><Line k="Pro" v="30 مسح" /><Line k="لكل IP" v="10 مسح" />
          <span style={{ fontSize: 12, color: C.text2 }}>بيتغير من مكان واحد: scan_daily_limit() في الداتابيز</span>
        </Card>
      </Grid>
    </Page>
  );
}
const Line = ({ k, v }: { k: string; v: string }) => <div style={{ display: "flex", justifyContent: "space-between", fontSize: 15 }}><span>{k}</span><span style={{ fontWeight: 700 }}>{v}</span></div>;
