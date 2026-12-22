/**
 * البلاغات — reported public profiles (name / photo / title). "امسح" resets the name to "User" and clears
 * @username, title and photo; "تجاهل" closes the reports. Both are logged in the audit.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { rpc, supabase } from "../supabase";
import { useRpc } from "../useRpc";
import { Btn, C, Card, Chip, ErrorBox, Loading, Muted, Page, Table, td, tr } from "../ui";
import { date } from "../format";

type Report = { id: string; name: string; username: string | null; avatar_ver: number; title: string | null; n: number; last: string; reasons: string[] };
const REASON: Record<string, string> = { name: "اسم", photo: "صورة", spam: "سبام", other: "تاني" };

const avatarUrl = (id: string, v: number) => {
  const base = (import.meta.env.VITE_SUPABASE_URL as string | undefined)?.replace(/\/$/, "");
  return base && v > 0 ? `${base}/storage/v1/object/public/avatars/${id}/avatar.jpg?v=${v}` : null;
};

export function Reports() {
  const q = useRpc<Report[]>("admin_profile_reports", { p_limit: 200 });
  const [busy, setBusy] = useState<string | null>(null);
  const act = async (id: string, action: "reset" | "dismiss") => {
    if (action === "reset" && !confirm("هتمسح الاسم واللقب والصورة والـ @username بتوعه. تكمل؟")) return;
    setBusy(id);
    try {
      if (action === "reset") await supabase.storage.from("avatars").remove([`${id}/avatar.jpg`]).catch(() => undefined);
      await rpc("admin_resolve_profile", { p_target: id, p_action: action });
      q.reload();
    } finally { setBusy(null); }
  };
  return (
    <Page title="البلاغات" sub="بروفايلات اتبلّغ عنها">
      <Card>
        {q.loading && !q.data ? <Loading /> : q.error ? <ErrorBox error={q.error} /> : !q.data?.length ? <Muted>مفيش بلاغات مفتوحة 🎉</Muted> : (
          <Table cols={["البروفايل", "السبب", "عدد", "آخر بلاغ", ""]}>
            {q.data.map((r) => {
              const img = avatarUrl(r.id, r.avatar_ver);
              return (
                <tr key={r.id} style={tr}>
                  <td style={td}>
                    <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
                      {img ? <img src={img} alt="" width={36} height={36} style={{ borderRadius: 99, objectFit: "cover" }} /> : <span style={{ width: 36, height: 36, borderRadius: 99, background: C.inner, display: "inline-block" }} />}
                      <div style={{ display: "flex", flexDirection: "column" }}>
                        <b>{r.name}</b>
                        <Muted>{r.username ? `@${r.username}` : "—"}{r.title ? ` · ${r.title}` : ""}</Muted>
                      </div>
                    </div>
                  </td>
                  <td style={td}><div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>{r.reasons.map((x) => <Chip key={x} kind="r">{REASON[x] ?? x}</Chip>)}</div></td>
                  <td style={td}>{r.n}</td>
                  <td style={td}>{date(r.last)}</td>
                  <td style={td}>
                    <div style={{ display: "flex", gap: 8 }}>
                      <Btn kind="danger" disabled={busy === r.id} onClick={() => act(r.id, "reset")}>امسح</Btn>
                      <Btn kind="ghost" disabled={busy === r.id} onClick={() => act(r.id, "dismiss")}>تجاهل</Btn>
                    </div>
                  </td>
                </tr>
              );
            })}
          </Table>
        )}
      </Card>
    </Page>
  );
}
