/**
 * 03 إشعار جديد — canvas artboard "Campaigns.dc.html": composer with phone preview, plus the campaigns list.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useMemo, useState } from "react";
import { rpc, supabase } from "../supabase";
import { useRpc } from "../useRpc";
import { Btn, C, Chip, Pills, Table, card, h2, input, label, td, tr } from "../ui";
import { date, n } from "../format";

type Route = "home" | "scan" | "groups" | "history" | "pro" | "settings";
type Aud = "all" | "free" | "pro";
type Plat = "all" | "android" | "ios";
type Camp = { id: string; title_ar: string; audience: string; platforms: string[] | null; send_at: string; repeat: string; active: boolean; sent_at: string | null };

const ROUTES: [Route, string][] = [["home", "الرئيسية"], ["scan", "المسح"], ["groups", "الجروبات"], ["history", "الفواتير"], ["pro", "Pro"], ["settings", "حسابي"]];
const ta = { ...input, resize: "vertical" as const, minHeight: 88 };

export function Campaigns() {
  const preUser = new URLSearchParams(location.hash.split("?")[1] ?? "").get("user") ?? "";
  const [f, setF] = useState({ title_ar: "", title_en: "", body_ar: "", body_en: "", users: preUser });
  const [route, setRoute] = useState<Route>("home");
  const [aud, setAud] = useState<Aud>("all");
  const [plat, setPlat] = useState<Plat>("all");
  const [when, setWhen] = useState<"now" | "later">("now");
  const [at, setAt] = useState(() => new Date(Date.now() + 3600e3).toISOString().slice(0, 16));
  const [rep, setRep] = useState<"none" | "daily" | "weekly">("none");
  const [msg, setMsg] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const o = useRpc<{ users: number; platforms: Record<string, number> }>("admin_overview");
  const list = useRpc<Camp[]>("admin_list_campaigns");

  const userIds = f.users.split(/[,\s]+/).map((s) => s.trim()).filter(Boolean);
  const reach = useMemo(() => {
    if (userIds.length) return userIds.length;
    if (!o.data) return 0;
    const total = o.data.users, pl = o.data.platforms;
    const base = plat === "all" ? total : (pl[plat] ?? 0);
    return aud === "pro" ? 0 : base; // Pro audience size lives on the Pro page (Pro build)
  }, [o.data, plat, aud, userIds.length]);

  const save = async (testToMe: boolean) => {
    if (!f.title_ar.trim() || !f.title_en.trim()) { setMsg("اكتب العنوان بالعربي والإنجليزي"); return; }
    setBusy(true); setMsg(null);
    try {
      const me = (await supabase.auth.getUser()).data.user?.id;
      const ids = testToMe ? [me] : await resolveUsers(userIds);
      await rpc("admin_save_campaign", { p: {
        title_ar: f.title_ar, title_en: f.title_en, body_ar: f.body_ar, body_en: f.body_en, route,
        audience: testToMe ? "all" : aud, platforms: testToMe || plat === "all" ? null : [plat], user_ids: ids.length ? ids : null,
        send_at: testToMe || when === "now" ? new Date().toISOString() : new Date(at).toISOString(), repeat: testToMe ? "none" : rep,
      } });
      setMsg(testToMe ? "اتبعتت تجربة ليك (بتوصل في خلال دقيقة)" : when === "now" ? "هيتبعت في خلال دقيقة" : "اتجدول");
      list.reload();
    } catch (e) { setMsg(String((e as Error).message)); } finally { setBusy(false); }
  };

  return (
    <main style={{ flex: "999 1 560px", minWidth: 0, padding: "32px 36px", boxSizing: "border-box", display: "flex", flexDirection: "column", gap: 20 }}>
      <header style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
        <div><h1 style={{ margin: 0, fontSize: 30, fontWeight: 700 }}>إشعار جديد</h1>
          <p style={{ margin: "6px 0 0", color: C.text2, fontSize: 14 }}>هيتبعت لـ <span style={{ color: C.text, fontWeight: 600 }}>{n(reach)}</span> مستخدم تقريباً{msg && <span style={{ color: C.lime }}> · {msg}</span>}</p></div>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          <Btn kind="secondary" disabled={busy} onClick={() => save(true)}>ابعت تجربة ليّا</Btn>
          <Btn disabled={busy} onClick={() => save(false)}>{when === "later" ? "جدول الإشعار" : "ابعت دلوقتي"}</Btn>
        </div>
      </header>
      <div style={{ display: "flex", flexWrap: "wrap", gap: 20, alignItems: "flex-start" }}>
        <div style={{ flex: "999 1 520px", minWidth: 0, display: "flex", flexDirection: "column", gap: 16 }}>
          <section className="grid" style={{ ...card, display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 14 }}>
            <h2 style={{ ...h2, gridColumn: "span 2" }}>الرسالة</h2>
            <label style={label}>العنوان بالعربي<input value={f.title_ar} maxLength={80} onChange={(e) => setF({ ...f, title_ar: e.target.value })} style={input} /></label>
            <label style={label}>Title (English)<input dir="ltr" value={f.title_en} maxLength={80} onChange={(e) => setF({ ...f, title_en: e.target.value })} style={input} /></label>
            <label style={label}>النص بالعربي<textarea rows={3} value={f.body_ar} maxLength={240} onChange={(e) => setF({ ...f, body_ar: e.target.value })} style={ta} /></label>
            <label style={label}>Body (English)<textarea dir="ltr" rows={3} value={f.body_en} maxLength={240} onChange={(e) => setF({ ...f, body_en: e.target.value })} style={ta} /></label>
            <div style={{ gridColumn: "span 2", display: "flex", flexDirection: "column", gap: 8 }}><span style={{ fontSize: 13, color: C.text2 }}>لما يدوس يفتح</span>
              <Pills dim options={ROUTES} value={route} onChange={setRoute} /></div>
          </section>
          <section style={{ ...card, gap: 14 }}>
            <h2 style={h2}>مين يوصله</h2>
            <Pills dim options={[["all", "الكل"], ["free", "المجاني"], ["pro", "Pro"]]} value={aud} onChange={setAud} />
            <Pills dim options={[["all", "كل المنصات"], ["android", "Android"], ["ios", "iOS"]]} value={plat} onChange={setPlat} />
            <label style={label}>حسابات معيّنة (اختياري)<input value={f.users} onChange={(e) => setF({ ...f, users: e.target.value })} placeholder="إيميل أو id، افصل بفاصلة" style={input} /></label>
          </section>
          <section style={{ ...card, gap: 14 }}>
            <h2 style={h2}>إمتى</h2>
            <Pills dim options={[["now", "ابعت دلوقتي"], ["later", "حدد ميعاد"]]} value={when} onChange={setWhen} />
            {when === "later" && <label style={label}>الميعاد (توقيت القاهرة)<input type="datetime-local" value={at} onChange={(e) => setAt(e.target.value)} style={{ ...input, maxWidth: 320 }} /></label>}
            <Pills dim options={[["none", "مرة واحدة"], ["daily", "كل يوم"], ["weekly", "كل أسبوع"]]} value={rep} onChange={setRep} />
          </section>
        </div>
        <aside aria-label="معاينة" style={{ flex: "1 1 320px", maxWidth: 380, display: "flex", flexDirection: "column", gap: 12, alignItems: "center" }}>
          <span style={{ fontSize: 13, color: C.text2, alignSelf: "flex-start" }}>معاينة على الموبايل</span>
          <div style={{ width: 320, height: 560, borderRadius: 44, background: C.inner, border: `8px solid ${C.border}`, boxSizing: "border-box", padding: "56px 14px", display: "flex", flexDirection: "column", gap: 10 }}>
            <div style={{ textAlign: "center", fontSize: 44, fontWeight: 300 }}>9:41</div>
            <div style={{ textAlign: "center", fontSize: 13, color: C.text2, marginBottom: 16 }}>{previewDay(when === "later" ? new Date(at) : new Date())}</div>
            <div style={{ background: "rgba(238,243,238,0.12)", borderRadius: 20, padding: "12px 14px", display: "flex", gap: 10, alignItems: "flex-start" }}>
              <div style={{ width: 34, height: 34, flexShrink: 0, borderRadius: 10, background: C.lime, color: C.onLime, display: "flex", alignItems: "center", justifyContent: "center", fontWeight: 700 }}>S</div>
              <div style={{ display: "flex", flexDirection: "column", gap: 3, minWidth: 0 }}>
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 12, color: C.text2 }}><span>Split</span><span>دلوقتي</span></div>
                <span style={{ fontSize: 14, fontWeight: 600 }}>{f.title_ar || "العنوان"}</span><span style={{ fontSize: 13, color: C.text3 }}>{f.body_ar || "النص"}</span></div>
            </div>
          </div>
        </aside>
      </div>
      <section style={card}>
        <h2 style={h2}>الإشعارات</h2>
        <Table cols={["العنوان", "لمين", "الميعاد", "التكرار", "الحالة", ""]} minWidth={720}>
          {(list.data ?? []).map((c) => (
            <tr key={c.id} style={tr}>
              <td style={{ ...td, fontWeight: 600 }}>{c.title_ar}</td>
              <td style={{ ...td, color: C.text3 }}>{({ all: "الكل", free: "المجاني", pro: "Pro" } as Record<string, string>)[c.audience]}{c.platforms ? ` · ${c.platforms.join("، ")}` : ""}</td>
              <td style={{ ...td, color: C.text3, whiteSpace: "nowrap" }}>{date(c.send_at)} {new Date(c.send_at).toLocaleTimeString("ar-EG-u-nu-latn", { hour: "numeric", minute: "2-digit" })}</td>
              <td style={{ ...td, color: C.text3 }}>{({ none: "مرة واحدة", daily: "كل يوم", weekly: "كل أسبوع" } as Record<string, string>)[c.repeat]}</td>
              <td style={td}>{!c.active ? (c.sent_at ? <Chip kind="g">اتبعت</Chip> : <Chip kind="r">متوقف</Chip>) : c.sent_at && c.repeat !== "none" ? <Chip kind="g">شغال</Chip> : <Chip>مجدول</Chip>}</td>
              <td style={td}>{c.active && <button onClick={async () => { await rpc("admin_save_campaign", { p: { id: c.id, active: false } }); list.reload(); }} style={{ background: C.redBg, color: C.redText, border: 0, borderRadius: 14, padding: "8px 12px", font: "inherit", fontSize: 13, minHeight: 36, cursor: "pointer" }}>أوقف</button>}</td>
            </tr>))}
          {!list.data?.length && <tr><td colSpan={6} style={{ ...td, color: C.text2 }}>مفيش إشعارات لسه</td></tr>}
        </Table>
      </section>
    </main>
  );
}

const DAYS = ["الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة", "السبت"];
const previewDay = (d: Date) => (isNaN(d.getTime()) ? "" : `${DAYS[d.getDay()]} ${date(d.toISOString())}`);

/** Emails → ids via admin_users (exact match). ids pass through. */
async function resolveUsers(items: string[]): Promise<string[]> {
  const out: string[] = [];
  for (const it of items) {
    if (/^[0-9a-f-]{36}$/i.test(it)) { out.push(it); continue; }
    const rows = await rpc<{ id: string; email: string }[]>("admin_users", { p_query: it, p_filter: "all", p_limit: 5, p_offset: 0 });
    const hit = rows.find((r) => r.email?.toLowerCase() === it.toLowerCase());
    if (!hit) throw new Error(`مفيش حساب بالإيميل ${it}`);
    out.push(hit.id);
  }
  return out;
}
