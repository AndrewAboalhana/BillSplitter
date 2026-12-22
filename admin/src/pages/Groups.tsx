/**
 * 06 الجروبات — canvas artboard "Groups.dc.html". Read-only: the dashboard never edits group money.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { AxisLabels, Bars, Btn, C, Card, Chip, ErrorBox, Grid, Kpi, Loading, MeterRows, Page, Table, td, tr } from "../ui";
import { ago, egp, n, pct } from "../format";

type G = { count: number; avg_members: number | null; cents_30d: number; sizes: Record<string, number>; expenses_12w: { week: string; n: number }[];
  groups: { id: string; name: string; owner: string | null; members: number; expenses: number; cents: number; last_activity: string | null }[] };

export function Groups() {
  const g = useRpc<G>("admin_groups", { p_limit: 50, p_offset: 0 });
  const [open, setOpen] = useState<string | null>(null);
  const o = useRpc<{ groups_7d: number }>("admin_overview");
  if (g.error) return <Page title="الجروبات"><ErrorBox error={g.error} /></Page>;
  if (!g.data) return <Page title="الجروبات"><Loading /></Page>;
  const d = g.data;
  const weeks = Array.from({ length: 12 }, (_, i) => {
    const w = weekStart(new Date(Date.now() - (11 - i) * 7 * 864e5));
    return d.expenses_12w.find((x) => x.week === w)?.n ?? 0;
  });
  const sizeTotal = Object.values(d.sizes).reduce((a, b) => a + b, 0);
  const SIZES: [string, string][] = [["2-3", "2–3"], ["4-6", "4–6"], ["7-10", "7–10"], ["11+", "أكتر من 10"]];
  return (
    <Page title="الجروبات" sub="الحد المجاني: جروب واحد لكل مستخدم">
      <Grid cols={4}>
        <Kpi label="كل الجروبات" value={n(d.count)} delta={o.data ? `+${n(o.data.groups_7d)} الأسبوع ده` : ""} tone="up" />
        <Kpi label="متوسط الأعضاء" value={d.avg_members ?? "—"} delta="لكل جروب" />
        <Kpi label="فلوس اتقسمت" value={egp(d.cents_30d)} delta="آخر 30 يوم" />
        <Kpi label="مصاريف الأسبوع ده" value={n(weeks[11])} delta="مصروف اتسجل" />
      </Grid>
      <Grid cols={3}>
        <Card title="مصاريف اتسجلت في الأسبوع" span={2}>
          <Bars values={weeks} color={C.lime} label="مصاريف الجروبات آخر 12 أسبوع" />
          <AxisLabels start="من 12 أسبوع" end="الأسبوع ده" />
        </Card>
        <Card title="عدد الأعضاء في الجروب">
          <MeterRows rows={SIZES.map(([k, t]) => ({ label: t, value: n(d.sizes[k] ?? 0), pct: pct(d.sizes[k] ?? 0, sizeTotal) }))} />
        </Card>
      </Grid>
      <Card title="الجروبات">
        <Table cols={["الجروب", "صاحبه", "الأعضاء", "آخر نشاط", "المصاريف", "اتحرك"]} minWidth={760}>
          {d.groups.map((x) => (
            <tr key={x.id} style={{ ...tr, cursor: "pointer", background: open === x.id ? C.inner : undefined }} onClick={() => setOpen(open === x.id ? null : x.id)}>
              <td style={{ ...td, fontWeight: 600 }}>{x.name}</td><td style={{ ...td, color: C.text3 }}>{x.owner ?? "—"}</td>
              <td style={td}>{x.members}</td><td style={{ ...td, color: C.text3 }}>{ago(x.last_activity)}</td>
              <td style={td}>{x.expenses}</td><td style={td}>{egp(x.cents)}</td>
            </tr>))}
        </Table>
        <span style={{ fontSize: 12, color: C.text2 }}>دوس على جروب تشوف تفاصيله. الداشبورد مش بتعدّل على الفلوس — بس تقدر تقفل جروب فيه سبام.</span>
      </Card>
      {open && <GroupPanel id={open} />}
    </Page>
  );
}

type GD = { id: string; name: string; currency: string; locked: boolean; created_at: string; settlements: number;
  members: { id: string; user_id: string | null; name: string; role: string; ghost: boolean; joined_at: string }[];
  expenses: { id: string; title: string; amount_cents: number; expense_date: string; added_by: string }[] };

/** Read-only group detail for support + lock (no expenses or settlements while locked). */
function GroupPanel({ id }: { id: string }) {
  const d = useRpc<GD>("admin_group", { p_group: id });
  const [busy, setBusy] = useState(false);
  if (d.error) return <Card><ErrorBox error={d.error} /></Card>;
  if (!d.data) return <Card><Loading /></Card>;
  const g = d.data;
  const lock = async (v: boolean) => {
    if (v && !confirm("تقفل الجروب؟ محدش هيقدر يضيف مصاريف أو يسوّي لحد ما تفتحه.")) return;
    setBusy(true); try { await rpc("admin_lock_group", { p_group: id, p_locked: v }); d.reload(); } finally { setBusy(false); }
  };
  return (
    <Card title={g.name} right={g.locked ? <Chip kind="r">مقفول</Chip> : <Chip kind="g">شغال</Chip>}>
      <Grid cols={2}>
        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
          <b style={{ fontSize: 14 }}>الأعضاء ({g.members.length})</b>
          {g.members.map((m) => <div key={m.id} style={{ display: "flex", justifyContent: "space-between", fontSize: 14, background: C.inner, borderRadius: 12, padding: 10 }}>
            <span>{m.name}{m.ghost ? " · اسم بس" : ""}</span><span style={{ color: C.text2 }}>{m.role === "owner" ? "صاحب الجروب" : "عضو"}</span></div>)}
        </div>
        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
          <b style={{ fontSize: 14 }}>آخر المصاريف · {g.settlements} تسوية</b>
          {g.expenses.length ? g.expenses.slice(0, 15).map((e) => <div key={e.id} style={{ display: "flex", justifyContent: "space-between", fontSize: 14, background: C.inner, borderRadius: 12, padding: 10 }}>
            <span>{e.title} <span style={{ color: C.text2 }}>· {e.added_by || "—"} · {e.expense_date}</span></span><b>{egp(e.amount_cents)}</b></div>) : <span style={{ fontSize: 14 }}>مفيش مصاريف</span>}
        </div>
      </Grid>
      <div style={{ display: "flex", gap: 8 }}>
        {g.locked ? <Btn kind="secondary" disabled={busy} onClick={() => lock(false)}>افتح الجروب</Btn> : <Btn kind="danger" disabled={busy} onClick={() => lock(true)}>اقفل الجروب</Btn>}
      </div>
    </Card>
  );
}

/** Monday-based week start like Postgres date_trunc('week'), as YYYY-MM-DD (UTC). */
function weekStart(d: Date): string {
  const u = new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate()));
  u.setUTCDate(u.getUTCDate() - ((u.getUTCDay() + 6) % 7));
  return u.toISOString().slice(0, 10);
}
