/**
 * 02 المستخدمين — canvas artboard "Users.dc.html": search + filters, table, detail panel with actions.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useEffect, useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { Avatar, Btn, C, Chip, ErrorBox, Loading, Page, Pill, Table, input, td, tr } from "../ui";
import { ago, date, n } from "../format";

type Row = { id: string; email: string; display_name: string; created_at: string; last_seen_at: string | null; platform: string | null; app_version: number | null; scans_7d: number; groups: number; banned: boolean };
type Detail = { profile: { id: string; display_name: string; created_at: string; platform: string | null; app_version: number | null; banned: boolean; ban_reason: string | null }; email: string; scans_today: number; bills: number; groups: { id: string; name: string; role: string }[]; devices: { platform: string; updated_at: string }[] };
type Filter = "all" | "active" | "groups" | "banned" | "old";
const FILTERS: [Filter, string][] = [["all", "الكل"], ["active", "نشطين"], ["groups", "عندهم جروبات"], ["banned", "موقوفين"], ["old", "نسخة قديمة"]];
const plat = (p: string | null) => (p === "android" ? "Android" : p === "ios" ? "iOS" : "—");

export function Users() {
  const [q, setQ] = useState("");
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState<Filter>("all");
  const [sel, setSel] = useState<string | null>(null);
  useEffect(() => { const t = setTimeout(() => setQuery(q.trim()), 300); return () => clearTimeout(t); }, [q]);
  const list = useRpc<Row[]>("admin_users", { p_query: query || null, p_filter: filter, p_limit: 100, p_offset: 0 });
  const overview = useRpc<{ users: number }>("admin_overview");
  const cfg = useRpc<{ platform: string; min_version: number }[]>("admin_config");
  const isOld = (u: Row) => { const c = cfg.data?.find((x) => x.platform === u.platform); return !!(c && u.app_version != null && u.app_version < c.min_version); };
  const rows = list.data ?? [];
  const selected = sel ?? rows[0]?.id ?? null;

  return (
    <main style={{ flex: "999 1 560px", minWidth: 0, padding: "32px 36px", boxSizing: "border-box", display: "flex", flexWrap: "wrap", gap: 20, alignContent: "flex-start" }}>
      <div style={{ flex: "999 1 560px", minWidth: 0, display: "flex", flexDirection: "column", gap: 18 }}>
        <header><h1 style={{ margin: 0, fontSize: 30, fontWeight: 700 }}>المستخدمين</h1><p style={{ margin: "6px 0 0", color: C.text2, fontSize: 14 }}>{overview.data ? `${n(overview.data.users)} مستخدم` : " "}</p></header>
        <div style={{ display: "flex", flexWrap: "wrap", gap: 10, alignItems: "flex-end" }}>
          <label style={{ flex: "1 1 280px", display: "flex", flexDirection: "column", gap: 6, fontSize: 12, color: C.text2 }}>بحث
            <input type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder="إيميل، اسم أو id" style={{ ...input, background: C.card, padding: "12px 16px", fontSize: 14 }} /></label>
          {FILTERS.map(([id, t]) => <Pill key={id} on={filter === id} onClick={() => setFilter(id)}>{t}</Pill>)}
        </div>
        <div style={{ background: C.card, border: `1px solid ${C.border}`, borderRadius: 24 }}>
          {list.error ? <div style={{ padding: 16 }}><ErrorBox error={list.error} /></div> : list.loading && !rows.length ? <div style={{ padding: 16 }}><Loading /></div> :
            <Table cols={["المستخدم", "آخر ظهور", "المنصة", "مسح 7 أيام", "جروبات", "الحالة"]} minWidth={720}>
              {rows.map((u) => (
                <tr key={u.id} onClick={() => setSel(u.id)} style={{ ...tr, cursor: "pointer", background: u.id === selected ? C.inner : undefined }}>
                  <td style={{ ...td, paddingInline: 18 }}><button onClick={() => setSel(u.id)} style={{ all: "unset", display: "flex", alignItems: "center", gap: 10, cursor: "pointer" }}>
                    <Avatar name={u.display_name} /><span style={{ display: "flex", flexDirection: "column" }}><span style={{ fontWeight: 600 }}>{u.display_name}</span><span style={{ fontSize: 12, color: C.text2 }}>{u.email}</span></span></button></td>
                  <td style={{ ...td, color: C.text3 }}>{ago(u.last_seen_at)}</td>
                  <td style={{ ...td, color: C.text3 }}>{plat(u.platform)}{u.app_version ? ` · ${u.app_version}` : ""}</td>
                  <td style={td}>{u.scans_7d}</td><td style={td}>{u.groups}</td>
                  <td style={{ ...td, paddingInline: 18 }}>{u.banned ? <Chip kind="r">موقوف</Chip> : isOld(u) ? <Chip>نسخة قديمة</Chip> : <Chip kind="g">نشط</Chip>}</td>
                </tr>))}
              {!rows.length && <tr><td colSpan={6} style={{ ...td, color: C.text2 }}>مفيش نتايج</td></tr>}
            </Table>}
        </div>
      </div>
      {selected && <UserPanel id={selected} onChanged={list.reload} />}
    </main>
  );
}

function UserPanel({ id, onChanged }: { id: string; onChanged: () => void }) {
  const d = useRpc<Detail>("admin_user", { p_user: id });
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const box = { background: C.inner, borderRadius: 16, padding: 12 };
  const act = async (f: () => Promise<unknown>, ok: string) => {
    setBusy(true); setMsg(null);
    try { await f(); setMsg(ok); d.reload(); onChanged(); } catch (e) { setMsg(String((e as Error).message)); } finally { setBusy(false); }
  };
  return (
    <aside aria-label="تفاصيل المستخدم" style={{ flex: "1 1 340px", maxWidth: 400, background: C.card, border: `1px solid ${C.border}`, borderRadius: 28, padding: 24, boxSizing: "border-box", display: "flex", flexDirection: "column", gap: 16, alignSelf: "flex-start" }}>
      {d.error ? <ErrorBox error={d.error} /> : !d.data ? <Loading /> : <>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}><Avatar name={d.data.profile.display_name} size={52} />
          <div style={{ display: "flex", flexDirection: "column", minWidth: 0 }}><span style={{ fontSize: 20, fontWeight: 700 }}>{d.data.profile.display_name}</span><span style={{ fontSize: 13, color: C.text2, overflowWrap: "anywhere" }}>{d.data.email}</span></div></div>
        <button title="انسخ الـ id" onClick={() => navigator.clipboard.writeText(id).then(() => setMsg("الـ id اتنسخ"), () => setMsg("مقدرتش أنسخ، علّم على الـ id وانسخه"))}
          style={{ ...box, border: 0, cursor: "pointer", textAlign: "start", color: "inherit", fontFamily: "inherit" }}>
          <div style={{ fontSize: 12, color: C.text2 }}>User id · دوس علشان تنسخه</div>
          <div dir="ltr" style={{ fontSize: 12, marginTop: 4, fontFamily: "monospace", overflowWrap: "anywhere", userSelect: "text" }}>{id}</div></button>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 10 }}>
          <div style={box}><div style={{ fontSize: 12, color: C.text2 }}>انضم</div><div style={{ fontSize: 15, marginTop: 4 }}>{date(d.data.profile.created_at)}</div></div>
          <div style={box}><div style={{ fontSize: 12, color: C.text2 }}>النسخة</div><div style={{ fontSize: 15, marginTop: 4 }}>{plat(d.data.profile.platform)}{d.data.profile.app_version ? ` · ${d.data.profile.app_version}` : ""}</div></div>
          <div style={box}><div style={{ fontSize: 12, color: C.text2 }}>مسح النهارده</div><div style={{ fontSize: 15, marginTop: 4 }}>{d.data.scans_today}</div></div>
          <div style={box}><div style={{ fontSize: 12, color: C.text2 }}>فواتير محفوظة</div><div style={{ fontSize: 15, marginTop: 4 }}>{d.data.bills}</div></div>
        </div>
        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}><span style={{ fontSize: 13, color: C.text2 }}>الجروبات</span>
          {d.data.groups.length ? d.data.groups.map((g) => (
            <div key={g.id} style={{ display: "flex", justifyContent: "space-between", fontSize: 14, background: C.inner, borderRadius: 14, padding: 12 }}>{g.name}<span style={{ color: C.text2 }}>{g.role === "owner" ? "أدمن" : "عضو"}</span></div>))
            : <span style={{ fontSize: 14 }}>مفيش جروبات</span>}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}><span style={{ fontSize: 13, color: C.text2 }}>أجهزة الإشعارات</span>
          <span style={{ fontSize: 14 }}>{d.data.devices.length ? d.data.devices.map((x) => `${plat(x.platform)} · آخر تحديث ${ago(x.updated_at)}`).join("، ") : "مفيش"}</span></div>
        {d.data.profile.banned && d.data.profile.ban_reason && <span style={{ fontSize: 13, color: C.redText }}>سبب الإيقاف: {d.data.profile.ban_reason}</span>}
        <div style={{ display: "flex", flexDirection: "column", gap: 10, borderTop: `1px solid ${C.border}`, paddingTop: 16 }}>
          <a href={`#/campaigns?user=${id}`} style={{ background: C.lime, color: C.onLime, borderRadius: 20, padding: 13, fontSize: 15, fontWeight: 600, minHeight: 44, boxSizing: "border-box", textAlign: "center", textDecoration: "none" }}>ابعتله إشعار</a>
          <Btn kind="ghost" disabled={busy} onClick={() => act(() => rpc("admin_reset_scans", { p_user: id }), "اتصفّر")}>صفّر مسح النهارده</Btn>
          <Btn kind="ghost" disabled={busy} onClick={() => { const v = Number(prompt("كام مسحة زيادة النهارده؟", "3")); if (v > 0 && v <= 100) act(() => rpc("admin_adjust_scans", { p_user: id, p_scans: v }), `زاد ${v} مسحات`); }}>زوّد مسحات النهارده</Btn>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
            <Btn kind="secondary" disabled={busy} onClick={() => { const v = Number(prompt("Pro لكام يوم؟", "30")); if (v >= 1 && v <= 366) act(() => rpc("admin_grant_pro", { p_user: id, p_days: v }), `Pro لـ ${v} يوم`); }}>ادّيله Pro</Btn>
            <Btn kind="ghost" disabled={busy} onClick={() => { if (confirm("تشيل Pro منه دلوقتي؟")) act(() => rpc("admin_revoke_pro", { p_user: id }), "Pro اتشال"); }}>شيل Pro</Btn>
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
            <Btn kind="ghost" disabled={busy} onClick={() => { if (confirm("هتمسح الاسم والصورة واللقب والـ @username. تكمل؟")) act(() => rpc("admin_resolve_profile", { p_target: id, p_action: "reset" }), "البروفايل اتمسح"); }}>امسح البروفايل</Btn>
            <Btn kind="ghost" disabled={busy} onClick={() => { if (confirm("تطلّعه من كل الأجهزة؟")) act(() => rpc("admin_force_logout", { p_user: id }), "اتطلّع من كل الأجهزة"); }}>طلّعه من الأجهزة</Btn>
          </div>
          {d.data.profile.banned
            ? <Btn kind="danger" disabled={busy} onClick={() => act(() => rpc("admin_set_ban", { p_user: id, p_banned: false }), "الحساب رجع")}>رجّع الحساب</Btn>
            : <Btn kind="danger" disabled={busy} onClick={() => { const r = prompt("سبب الإيقاف؟"); if (r?.trim()) act(() => rpc("admin_set_ban", { p_user: id, p_banned: true, p_reason: r.trim() }), "اتوقف"); }}>أوقف الحساب</Btn>}
          <span style={{ fontSize: 12, color: C.text2 }}>{msg ?? "الإيقاف بيطلب سبب، وبيتسجل في سجل الأدمن."}</span>
        </div>
      </>}
    </aside>
  );
}
