/**
 * 08 الرأي والأعطال — canvas artboard "Feedback.dc.html". v1: feedback arrives by email (support_email) and
 * crashes/ratings live in Firebase Crashlytics / Play Console, so this page links out instead of copying them.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useRpc } from "../useRpc";
import { C, Card, Grid, Page } from "../ui";

const A = ({ href, children }: { href: string; children: string }) =>
  <a href={href} target="_blank" rel="noreferrer" style={{ fontSize: 14, minHeight: 44, display: "flex", alignItems: "center" }}>{children}</a>;

export function Feedback() {
  const cfg = useRpc<{ support_email: string }[]>("admin_config");
  const email = cfg.data?.[0]?.support_email;
  return (
    <Page title="الرأي والأعطال" sub="آراء المستخدمين وثبات التطبيق">
      <Grid cols={3}>
        <Card title="آراء وصلت" span={2}>
          <span style={{ fontSize: 14 }}>{email ? <>زرار «ابعتلنا رأيك» بيبعت على <b dir="ltr">{email}</b>.</> : "مفيش إيميل دعم متحدد، فزرار «ابعتلنا رأيك» مستخبي. حطه من صفحة التحكم."}</span>
          {email && <A href={`mailto:${email}`}>افتح الإيميل</A>}
          <span style={{ fontSize: 12, color: C.text2 }}>في النسخة الأولى الآراء بتوصل على إيميل الدعم؛ الصندوق ده لما نعمل فورم جوه التطبيق.</span>
        </Card>
        <Card title="الأعطال والتقييمات">
          <span style={{ fontSize: 14, color: C.text3 }}>الأعطال في Firebase Crashlytics، والتقييمات في Play Console.</span>
          <A href="https://console.firebase.google.com/">افتح Crashlytics</A>
          <A href="https://play.google.com/console">افتح Play Console</A>
        </Card>
      </Grid>
    </Page>
  );
}
