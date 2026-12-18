/**
 * 06 الجروبات — canvas artboard "Groups.dc.html". Read-only: the dashboard never edits group money.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useRpc } from "../useRpc";
import { AxisLabels, Bars, C, Card, ErrorBox, Grid, Kpi, Loading, MeterRows, Page, Table, td, tr } from "../ui";
import { ago, egp, n, pct } from "../format";

type G = { count: number; avg_members: number | null; cents_30d: number; sizes: Record<string, number>; expenses_12w: { week: string; n: number }[];
  groups: { id: string; name: string; owner: string | null; members: number; expenses: number; cents: number; last_activity: string | null }[] };

export function Groups() {
  const g = useRpc<G>("admin_groups", { p_limit: 50, p_offset: 0 });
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
            <tr key={x.id} style={tr}>
              <td style={{ ...td, fontWeight: 600 }}>{x.name}</td><td style={{ ...td, color: C.text3 }}>{x.owner ?? "—"}</td>
              <td style={td}>{x.members}</td><td style={{ ...td, color: C.text3 }}>{ago(x.last_activity)}</td>
              <td style={td}>{x.expenses}</td><td style={td}>{egp(x.cents)}</td>
            </tr>))}
        </Table>
        <span style={{ fontSize: 12, color: C.text2 }}>للعرض بس: الداشبورد مش بتعدّل على فلوس الجروبات.</span>
      </Card>
    </Page>
  );
}

/** Monday-based week start like Postgres date_trunc('week'), as YYYY-MM-DD (UTC). */
function weekStart(d: Date): string {
  const u = new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate()));
  u.setUTCDate(u.getUTCDate() - ((u.getUTCDay() + 6) % 7));
  return u.toISOString().slice(0, 10);
}
