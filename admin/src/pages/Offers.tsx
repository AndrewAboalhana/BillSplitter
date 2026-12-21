/**
 * 07 العروض — canvas artboard "Offers.dc.html": list with targeting chips + editor with Home-card preview.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { Btn, C, Chip, Page, Pill, Table, card, h2, input, label, td, tr } from "../ui";
import { date } from "../format";

type Offer = { id: string; shop_name: string; title_ar: string; title_en: string; subtitle_ar: string; subtitle_en: string; starts_at: string; ends_at: string | null; active: boolean;
  audience: string; platforms: string[] | null; langs: string[] | null; min_version: number | null; max_version: number | null;
  place_type: string | null; address_ar: string; address_en: string; maps_url: string | null; lat: number | null; lng: number | null; phone: string;
  details_ar: string; details_en: string; badge_ar: string; badge_en: string; clicks: number };
const EMPTY = { shop_name: "", title_ar: "", title_en: "", subtitle_ar: "", subtitle_en: "", starts_at: new Date().toISOString().slice(0, 10), ends_at: "", audience: "all", platforms: [] as string[], langs: [] as string[], min_version: "", max_version: "",
  place_type: "", address_ar: "", address_en: "", maps_url: "", lat: "", lng: "", phone: "", details_ar: "", details_en: "", badge_ar: "", badge_en: "" };
type Form = typeof EMPTY & { id?: string };

export function Offers() {
  const list = useRpc<Offer[]>("admin_list_offers");
  const [f, setF] = useState<Form>(EMPTY);
  const [msg, setMsg] = useState<string | null>(null);
  const edit = (o: Offer) => setF({ id: o.id, shop_name: o.shop_name, title_ar: o.title_ar, title_en: o.title_en, subtitle_ar: o.subtitle_ar, subtitle_en: o.subtitle_en,
    starts_at: o.starts_at.slice(0, 10), ends_at: o.ends_at?.slice(0, 10) ?? "", audience: o.audience, platforms: o.platforms ?? [], langs: o.langs ?? [],
    min_version: o.min_version?.toString() ?? "", max_version: o.max_version?.toString() ?? "",
    place_type: o.place_type ?? "", address_ar: o.address_ar ?? "", address_en: o.address_en ?? "", maps_url: o.maps_url ?? "", lat: o.lat?.toString() ?? "", lng: o.lng?.toString() ?? "",
    phone: o.phone ?? "", details_ar: o.details_ar ?? "", details_en: o.details_en ?? "", badge_ar: o.badge_ar ?? "", badge_en: o.badge_en ?? "" });
  const toggle = (k: "platforms" | "langs", v: string) => setF({ ...f, [k]: f[k].includes(v) ? f[k].filter((x) => x !== v) : [...f[k], v] });
  const save = async (extra: Record<string, unknown> = {}) => {
    if (!f.shop_name.trim() || !f.title_ar.trim()) { setMsg("اكتب اسم المحل والعنوان"); return; }
    if (f.maps_url.trim() && !/^https:\/\//i.test(f.maps_url.trim())) { setMsg("لينك الخريطة لازم يبدأ بـ https://"); return; }
    const num = (v: string) => (v.trim() === "" ? null : Number(v));
    if ((f.lat.trim() === "") !== (f.lng.trim() === "") || [num(f.lat), num(f.lng)].some((x) => x !== null && Number.isNaN(x))) { setMsg("اكتب خط العرض والطول الاتنين، أرقام"); return; }
    try {
      const id = await rpc<string>("admin_save_offer", { p: { ...(f.id ? { id: f.id } : {}), shop_name: f.shop_name, title_ar: f.title_ar, title_en: f.title_en || f.title_ar,
        subtitle_ar: f.subtitle_ar, subtitle_en: f.subtitle_en || f.subtitle_ar, starts_at: new Date(f.starts_at).toISOString(), ends_at: f.ends_at ? new Date(f.ends_at + "T23:59:59").toISOString() : null,
        audience: f.audience, platforms: f.platforms.length ? f.platforms : null, langs: f.langs.length ? f.langs : null,
        min_version: f.min_version ? Number(f.min_version) : null, max_version: f.max_version ? Number(f.max_version) : null,
        place_type: f.place_type || null, address_ar: f.address_ar, address_en: f.address_en || f.address_ar, maps_url: f.maps_url.trim() || null,
        lat: num(f.lat), lng: num(f.lng), phone: f.phone.trim(), details_ar: f.details_ar, details_en: f.details_en || f.details_ar,
        badge_ar: f.badge_ar, badge_en: f.badge_en || f.badge_ar, ...extra } });
      setF({ ...f, id }); setMsg("اتحفظ"); list.reload();
    } catch (e) { setMsg(String((e as Error).message)); }
  };
  const status = (o: Offer) => !o.active ? <Chip kind="r">متوقف</Chip> : o.ends_at && new Date(o.ends_at) < new Date() ? <Chip kind="r">خلص</Chip>
    : new Date(o.starts_at) > new Date() ? <Chip>مجدول</Chip> : <Chip kind="g">شغال</Chip>;
  const tags = (o: Offer) => [({ all: "الكل", free: "المجاني", pro: "Pro" } as Record<string, string>)[o.audience], ...(o.platforms ?? []).map((p) => p === "ios" ? "iOS" : "Android"),
    ...(o.langs ?? []).map((l) => l === "ar" ? "عربي" : "English"), ...(o.min_version ? [`من ${o.min_version}`] : [])];

  return (
    <Page title="العروض" sub={<>العروض اللي بتظهر في الرئيسية ولمين{msg && <span style={{ color: C.lime }}> · {msg}</span>}</>} actions={<Btn onClick={() => { setF(EMPTY); setMsg(null); }}>عرض جديد</Btn>}>
      <div style={{ display: "flex", flexWrap: "wrap", gap: 20, alignItems: "flex-start" }}>
        <section style={{ ...card, flex: "999 1 520px", minWidth: 0 }}>
          <h2 style={h2}>كل العروض</h2>
          <Table cols={["المحل", "العرض", "لمين", "الفترة", "فتحوه", "الحالة"]} minWidth={600}>
            {(list.data ?? []).map((o) => (
              <tr key={o.id} onClick={() => edit(o)} style={{ ...tr, cursor: "pointer", background: o.id === f.id ? C.inner : undefined }}>
                <td style={{ ...td, fontWeight: 600, whiteSpace: "nowrap" }}>{o.shop_name}</td><td style={td}>{o.title_ar}</td>
                <td style={td}><div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>{tags(o).map((t) => <span key={t} style={{ fontSize: 12, borderRadius: 999, padding: "4px 9px", background: C.inner, color: C.text3, whiteSpace: "nowrap" }}>{t}</span>)}</div></td>
                <td style={{ ...td, color: C.text3, whiteSpace: "nowrap" }}>{o.ends_at ? `لحد ${date(o.ends_at)}` : `من ${date(o.starts_at)}`}</td>
                <td style={{ ...td, fontWeight: 600 }}>{o.clicks ?? 0}{(o.maps_url || o.lat != null) && <span title="ليه لوكيشن" style={{ color: C.lime }}> · 📍</span>}</td>
                <td style={td}>{status(o)}</td>
              </tr>))}
            {!list.data?.length && <tr><td colSpan={6} style={{ ...td, color: C.text2 }}>مفيش عروض</td></tr>}
          </Table>
        </section>
        <aside style={{ ...card, flex: "1 1 340px", maxWidth: 420 }}>
          <h2 style={h2}>{f.id ? "تعديل العرض" : "عرض جديد"}</h2>
          <label style={label}>المحل<input value={f.shop_name} onChange={(e) => setF({ ...f, shop_name: e.target.value })} style={input} /></label>
          <label style={label}>العنوان بالعربي<input value={f.title_ar} onChange={(e) => setF({ ...f, title_ar: e.target.value })} style={input} /></label>
          <label style={label}>Title (English)<input dir="ltr" value={f.title_en} onChange={(e) => setF({ ...f, title_en: e.target.value })} style={input} /></label>
          <label style={label}>سطر صغير بالعربي<input value={f.subtitle_ar} onChange={(e) => setF({ ...f, subtitle_ar: e.target.value })} style={input} /></label>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 10 }}>
            <label style={label}>يبدأ<input type="date" value={f.starts_at} onChange={(e) => setF({ ...f, starts_at: e.target.value })} style={input} /></label>
            <label style={label}>ينتهي<input type="date" value={f.ends_at} onChange={(e) => setF({ ...f, ends_at: e.target.value })} style={input} /></label>
            <label style={label}>من نسخة<input inputMode="numeric" value={f.min_version} onChange={(e) => setF({ ...f, min_version: e.target.value.replace(/\D/g, "") })} style={input} /></label>
            <label style={label}>لحد نسخة<input inputMode="numeric" placeholder="أي نسخة" value={f.max_version} onChange={(e) => setF({ ...f, max_version: e.target.value.replace(/\D/g, "") })} style={input} /></label>
          </div>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            {[["all", "الكل"], ["free", "المجاني"], ["pro", "Pro"]].map(([k, t]) => <Pill key={k} dim on={f.audience === k} onClick={() => setF({ ...f, audience: k })}>{t}</Pill>)}
          </div>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            <Pill dim on={f.platforms.includes("android")} onClick={() => toggle("platforms", "android")}>Android</Pill>
            <Pill dim on={f.platforms.includes("ios")} onClick={() => toggle("platforms", "ios")}>iOS</Pill>
            <Pill dim on={f.langs.includes("ar")} onClick={() => toggle("langs", "ar")}>عربي</Pill>
            <Pill dim on={f.langs.includes("en")} onClick={() => toggle("langs", "en")}>English</Pill>
          </div>
          <h2 style={{ ...h2, fontSize: 15 }}>المكان (اختياري)</h2>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            {[["", "مش محدد"], ["restaurant", "مطعم"], ["cafe", "كافيه"], ["other", "تاني"]].map(([k, t]) => <Pill key={k || "none"} dim on={f.place_type === k} onClick={() => setF({ ...f, place_type: k })}>{t}</Pill>)}
          </div>
          <label style={label}>لينك Google Maps<input dir="ltr" placeholder="https://maps.app.goo.gl/…" value={f.maps_url} onChange={(e) => setF({ ...f, maps_url: e.target.value })} style={input} /></label>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 10 }}>
            <label style={label}>خط العرض (lat)<input dir="ltr" inputMode="decimal" placeholder="30.0910" value={f.lat} onChange={(e) => setF({ ...f, lat: e.target.value })} style={input} /></label>
            <label style={label}>خط الطول (lng)<input dir="ltr" inputMode="decimal" placeholder="31.3220" value={f.lng} onChange={(e) => setF({ ...f, lng: e.target.value })} style={input} /></label>
          </div>
          <span style={{ fontSize: 12, color: C.text3 }}>حط اللينك أو الإحداثيات. لو الاتنين فاضيين زرار الخريطة مش هيظهر.</span>
          <label style={label}>العنوان مكتوب<input value={f.address_ar} onChange={(e) => setF({ ...f, address_ar: e.target.value })} style={input} /></label>
          <label style={label}>تليفون<input dir="ltr" value={f.phone} onChange={(e) => setF({ ...f, phone: e.target.value })} style={input} /></label>
          <label style={label}>التفاصيل والشروط<textarea rows={3} value={f.details_ar} onChange={(e) => setF({ ...f, details_ar: e.target.value })} style={{ ...input, resize: "vertical" }} /></label>
          <label style={label}>الشارة على الكارت<input placeholder="مع split." value={f.badge_ar} onChange={(e) => setF({ ...f, badge_ar: e.target.value })} style={input} /></label>
          {f.maps_url.trim().startsWith("https://") || (f.lat && f.lng) ? <a href={f.maps_url.trim() || `https://www.google.com/maps/search/?api=1&query=${f.lat},${f.lng}`} target="_blank" rel="noreferrer" style={{ fontSize: 13, color: C.lime }}>جرّب اللوكيشن على الخريطة ↗</a> : null}
          <span style={{ fontSize: 13, color: C.text2 }}>شكله في الرئيسية</span>
          <div style={{ background: C.mint, borderRadius: 24, padding: 16, display: "flex", flexDirection: "column", gap: 4 }}>
            <span style={{ fontSize: 12, color: C.green }}>{(f.badge_ar || "مع split.") + ((f.maps_url || (f.lat && f.lng)) ? " · على الخريطة" : "")} · {f.shop_name || "المحل"}</span>
            <span style={{ fontSize: 16, fontWeight: 700 }}>{f.title_ar || "عنوان العرض"}</span>
            {f.subtitle_ar && <span style={{ fontSize: 13, color: C.mintText }}>{f.subtitle_ar}</span>}
          </div>
          <div style={{ display: "flex", gap: 10 }}>
            <Btn onClick={() => save()}>احفظ</Btn>
            {f.id && (list.data?.find((o) => o.id === f.id)?.active === false
              ? <Btn kind="secondary" onClick={() => save({ active: true })}>شغّل العرض تاني</Btn>
              : <Btn kind="secondary" onClick={() => save({ active: false })}>أوقف العرض</Btn>)}
          </div>
        </aside>
      </div>
    </Page>
  );
}
