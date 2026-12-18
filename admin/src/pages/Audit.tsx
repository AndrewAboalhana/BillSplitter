/**
 * 10 الباك أب والسجل — canvas artboard "Audit.dc.html". Backups run in GitHub Actions (db-backup.yml);
 * the dashboard links there (GitHub's API would need a token in the browser, which we don't ship).
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useRpc } from "../useRpc";
import { C, Card, ErrorBox, Grid, Loading, Page, Table, td, tr } from "../ui";
import { time } from "../format";
import { describe } from "./Overview";

type Log = { id: number; at: string; admin: string; action: string; target: string; payload: Record<string, unknown> };
const ACTIONS: Record<string, string> = { ban: "أوقف حساب", unban: "رجّع حساب", reset_scans: "صفّر المسح", update_config: "غيّر الإعدادات", save_campaign: "حفظ إشعار", save_offer: "حفظ عرض", grant_pro: "إدّى Pro" };
const REPO = "https://github.com/AndrewAboalhana/BillSplitter/actions/workflows/db-backup.yml";

export function Audit() {
  const log = useRpc<Log[]>("admin_audit_log", { p_limit: 200 });
  return (
    <Page title="الباك أب والسجل" sub="كل تعديل من الداشبورد بيتسجل هنا ومش بيتمسح">
      <Grid cols={3}>
        <Card title="الباك أب">
          <span style={{ fontSize: 24, fontWeight: 700 }}>كل يوم 3:17 ص</span>
          <span style={{ fontSize: 13, color: C.green }}>مشفّر · بيفضل 30 يوم</span>
          <span style={{ fontSize: 12, color: C.text2 }}>بيتعمل على GitHub Actions، وحالة كل يوم هناك.</span>
          <a href={REPO} target="_blank" rel="noreferrer" style={{ fontSize: 14, minHeight: 44, display: "flex", alignItems: "center" }}>افتح النسخ على GitHub</a>
        </Card>
        <Card title="ترجّع نسخة إزاي" span={2}>
          <span style={{ fontSize: 14, color: C.text3 }}>حمّل الـ artifact من GitHub، وبعدين:</span>
          <code dir="ltr" style={{ background: C.inner, borderRadius: 14, padding: "12px 14px", fontSize: 13, color: C.text, overflowX: "auto", whiteSpace: "nowrap" }}>gpg -d backup-XXXX.sql.gz.gpg | gunzip | psql "&lt;db url&gt;"</code>
          <span style={{ fontSize: 12, color: C.text2 }}>الباسورد هو BACKUP_PASSPHRASE اللي حطيته في GitHub.</span>
        </Card>
      </Grid>
      <Card title="سجل الأدمن">
        {log.error ? <ErrorBox error={log.error} /> : !log.data ? <Loading /> :
          <Table cols={["الوقت", "الأدمن", "العملية", "على", "التفاصيل"]} minWidth={820}>
            {log.data.map((e) => (
              <tr key={e.id} style={tr}>
                <td style={{ ...td, color: C.text3, whiteSpace: "nowrap" }}>{time(e.at)}</td><td style={td}>{e.admin ?? "—"}</td>
                <td style={{ ...td, fontWeight: 600 }}>{ACTIONS[e.action] ?? e.action}</td>
                <td style={{ ...td, color: C.text3, direction: e.target.length > 30 ? "ltr" : undefined }}>{e.target.length > 30 ? e.target.slice(0, 8) + "…" : e.target}</td>
                <td style={{ ...td, color: C.text2 }}>{describe(e)}</td>
              </tr>))}
            {!log.data.length && <tr><td colSpan={5} style={{ ...td, color: C.text2 }}>مفيش حاجة لسه</td></tr>}
          </Table>}
      </Card>
    </Page>
  );
}
