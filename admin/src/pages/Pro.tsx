/**
 * 09 Pro والإيرادات — canvas artboard "Pro.dc.html". Pro build only (admin_pro_stats exists).
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { AxisLabels, Bars, Btn, C, Card, Chip, ErrorBox, Grid, Kpi, Loading, Page, Table, input, label, td, tr } from "../ui";
import { date, n } from "../format";

type P = { active: number; granted: number; canceled_30d: number; renew_7d: number; new_12w: { week: string; n: number }[];
  recent: { user_id: string; display_name: string | null; product_id: string; status: string; expires_at: string; updated_at: string }[] };
const ST: Record<string, [string, "g" | "r" | "m"]> = { active: ["شغال", "g"], grace: ["مهلة دفع", "m"], canceled: ["اتلغى", "r"], expired: ["خلص", "r"], revoked: ["اترجع", "r"] };

export function Pro() {
  const p = useRpc<P>("admin_pro_stats");
  const [g, setG] = useState({ email: "", days: "30" });
  const [msg, setMsg] = useState<string | null>(null);
  if (p.error) return <Page title="Pro والإيرادات"><ErrorBox error={p.error} /></Page>;
  if (!p.data) return <Page title="Pro والإيرادات"><Loading /></Page>;
  const d = p.data;
  const weeks = d.new_12w.slice(-12).map((x) => x.n);
  while (weeks.length < 12) weeks.unshift(0);
  return (
    <Page title="Pro والإيرادات" sub={<>اشتراكات Google Play{msg && <span style={{ color: C.lime }}> · {msg}</span>}</>}>
      <Grid cols={4}>
        <Kpi label="مشتركين" value={n(d.active)} delta={`منهم ${n(d.granted)} منحة من الأدمن`} />
        <Kpi label="اللي لغوا" value={n(d.canceled_30d)} delta="آخر 30 يوم" tone={d.canceled_30d ? "down" : "mute"} />
        <Kpi label="تجديد في 7 أيام" value={n(d.renew_7d)} />
        <Kpi label="الدخل" value="—" delta="شوفه في Play Console" />
      </Grid>
      <Grid cols={3}>
        <Card title="مشتركين جداد في الأسبوع" span={2}>
          <Bars values={weeks} color={C.green} label="مشتركين جداد آخر 12 أسبوع" />
          <AxisLabels start="من 12 أسبوع" end="الأسبوع ده" />
        </Card>
        <Card title="إدّي Pro بإيدك">
          <label style={label}>الإيميل<input dir="ltr" type="email" value={g.email} onChange={(e) => setG({ ...g, email: e.target.value })} style={input} /></label>
          <label style={label}>عدد الأيام<input inputMode="numeric" value={g.days} onChange={(e) => setG({ ...g, days: e.target.value.replace(/\D/g, "") })} style={input} /></label>
          <Btn onClick={async () => {
            try {
              const rows = await rpc<{ id: string; email: string }[]>("admin_users", { p_query: g.email.trim(), p_filter: "all", p_limit: 5, p_offset: 0 });
              const u = rows.find((r) => r.email?.toLowerCase() === g.email.trim().toLowerCase());
              if (!u) throw new Error(`مفيش حساب بالإيميل ${g.email.trim()} — اتأكد من الكتابة`);
              await rpc("admin_grant_pro", { p_user: u.id, p_days: Number(g.days) });
              setMsg(`اتدّى Pro ${g.days} يوم`); p.reload();
            } catch (e) { setMsg(String((e as Error).message)); }
          }}>إدّيله Pro</Btn>
          {msg && <span style={{ fontSize: 13, color: C.lime }}>{msg}</span>}
        </Card>
      </Grid>
      <Card title="آخر عمليات الشراء">
        <Table cols={["المستخدم", "المنتج", "الحالة", "بيتجدد / بينتهي", "آخر تحديث"]}>
          {d.recent.map((r) => (
            <tr key={r.user_id} style={tr}>
              <td style={{ ...td, fontWeight: 600 }}>{r.display_name ?? r.user_id.slice(0, 8)}</td>
              <td style={td}>{r.product_id === "admin_grant" ? "منحة من الأدمن" : r.product_id}</td>
              <td style={td}><Chip kind={ST[r.status]?.[1] ?? "m"}>{ST[r.status]?.[0] ?? r.status}</Chip></td>
              <td style={{ ...td, color: C.text3 }}>{date(r.expires_at, true)}</td>
              <td style={{ ...td, color: C.text3 }}>{date(r.updated_at)}</td>
            </tr>))}
          {!d.recent.length && <tr><td colSpan={5} style={{ ...td, color: C.text2 }}>مفيش اشتراكات لسه</td></tr>}
        </Table>
        <span style={{ fontSize: 12, color: C.text2 }}>البيانات جاية من verify-purchase وإشعارات Google Play (RTDN).</span>
      </Card>
    </Page>
  );
}
