/**
 * الأمان والتكلفة — runtime controls without a deploy: integrity mode, daily scan limits, AI budget + token prices,
 * Gemini model; integrity failures by reason, recent ones, devices with many accounts/limits, device blocks.
 * Every change goes through admin_settings_set / admin_block_device and is audited.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useEffect, useState } from "react";
import { rpc } from "../supabase";
import { useRpc } from "../useRpc";
import { Btn, C, Card, Chip, ErrorBox, Grid, Kpi, Loading, Muted, Page, Pills, Table, input, label, td, tr } from "../ui";
import { ago } from "../format";

type S = { scan_limit_free: number; scan_limit_pro: number; ai_daily_budget_usd: number; price_in_per_m: number; price_out_per_m: number;
  gemini_model: string; integrity_mode: string; ai_spend_today_usd: number };
type I = { mode: string; by_reason: { reason: string; platform: string | null; n: number; blocked: number }[];
  recent: { at: string; platform: string | null; reason: string; blocked: boolean; device: string | null; name: string | null }[];
  top_devices: { device: string; scans: number; limited: number; accounts: number; blocked: boolean }[];
  blocked: { device: string; reason: string; at: string }[] };

const MODES: ["" | "off" | "log" | "enforce", string][] = [["", "من الـ secret"], ["off", "مقفول"], ["log", "تسجيل بس"], ["enforce", "منع"]];
const short = (h: string | null) => (h ? h.slice(0, 10) + "…" : "—");

export function Security() {
  const s = useRpc<S>("admin_settings_get");
  const i = useRpc<I>("admin_integrity", { p_days: 7 });
  const [form, setForm] = useState<S | null>(null);
  const [msg, setMsg] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  useEffect(() => { if (s.data) setForm(s.data); }, [s.data]);

  const save = async (key: keyof S, value: unknown) => {
    setBusy(true); setMsg(null);
    try { await rpc("admin_settings_set", { p_key: key, p_value: value }); setMsg("اتحفظ ✓"); s.reload(); i.reload(); }
    catch (e) { setMsg(String((e as Error).message)); } finally { setBusy(false); }
  };
  const block = async (device: string, v: boolean) => {
    const reason = v ? prompt("سبب الحظر؟") ?? "" : "";
    if (v && !reason.trim()) return;
    setBusy(true); try { await rpc("admin_block_device", { p_device_hex: device, p_block: v, p_reason: reason }); i.reload(); } finally { setBusy(false); }
  };

  if (s.error) return <Page title="الأمان والتكلفة"><ErrorBox error={s.error} /></Page>;
  if (!form || !s.data) return <Page title="الأمان والتكلفة"><Loading /></Page>;
  const budget = Number(s.data.ai_daily_budget_usd);
  const spend = Number(s.data.ai_spend_today_usd);
  const num = (k: keyof S, l: string, step = "1") => (
    <label style={label}>{l}
      <div style={{ display: "grid", gridTemplateColumns: "minmax(0, 1fr) auto", gap: 8 }}>
        <input type="number" step={step} min={0} value={String(form[k])} style={{ ...input, width: "100%", minWidth: 0 }} onChange={(e) => setForm({ ...form, [k]: e.target.value } as S)} />
        <Btn kind="secondary" disabled={busy || String(form[k]) === String(s.data![k])} onClick={() => save(k, Number(form[k]))}>احفظ</Btn>
      </div>
    </label>);

  return (
    <Page title="الأمان والتكلفة" sub="بتتغيّر على طول من غير deploy، وكل تغيير بيتسجل في السجل">
      <Grid cols={4}>
        <Kpi label="صرف الـ AI النهارده" value={`$${spend.toFixed(2)}`} delta={budget > 0 ? `من $${budget.toFixed(2)}` : "مفيش حد"} tone={budget > 0 && spend >= budget ? "down" : "mute"} />
        <Kpi label="فحص الأصالة" value={MODES.find(([m]) => m === s.data!.integrity_mode)?.[1] ?? "—"} delta="Play Integrity / DeviceCheck" />
        <Kpi label="فشل الفحص (7 أيام)" value={i.data ? i.data.by_reason.reduce((a, b) => a + b.n, 0) : "…"} delta={i.data ? `${i.data.by_reason.reduce((a, b) => a + b.blocked, 0)} اتمنعوا` : ""} />
        <Kpi label="أجهزة محظورة" value={i.data ? i.data.blocked.length : "…"} />
      </Grid>
      <Grid cols={2}>
        <Card title="فحص أصالة التطبيق">
          <Pills options={MODES} value={(form.integrity_mode ?? "") as "" | "off" | "log" | "enforce"} onChange={(v) => { setForm({ ...form, integrity_mode: v }); save("integrity_mode", v); }} />
          <Muted>«تسجيل بس» بيسجّل اللي فشل من غير ما يمنع. حوّله لـ «منع» بعد ما السجل يبقى نضيف كام يوم.</Muted>
        </Card>
        <Card title="حدود المسح في اليوم">
          <Grid cols={2}>{num("scan_limit_free", "مجاني")}{num("scan_limit_pro", "Pro")}</Grid>
          <Muted>حد الجهاز والشبكة بيمشي ورا حد المجاني.</Muted>
        </Card>
        <Card title="ميزانية الـ AI">
          {num("ai_daily_budget_usd", "أقصى صرف في اليوم بالدولار (0 = مفيش حد)", "0.5")}
          <Grid cols={2}>{num("price_in_per_m", "سعر مليون input token ($)", "0.01")}{num("price_out_per_m", "سعر مليون output token ($)", "0.01")}</Grid>
          <Muted>لما الصرف يوصل للحد، المسح بيقف لحد نص الليل بتوقيت القاهرة، واليوزر يقدر يضيف الأصناف بإيده.</Muted>
        </Card>
        <Card title="موديل Gemini">
          <label style={label}>اسم الموديل (فاضي = الـ secret)
            <div style={{ display: "grid", gridTemplateColumns: "minmax(0, 1fr) auto", gap: 8 }}>
              <input dir="ltr" value={form.gemini_model} placeholder="gemini-3.5-flash" style={{ ...input, width: "100%", minWidth: 0 }} onChange={(e) => setForm({ ...form, gemini_model: e.target.value.trim() })} />
              <Btn kind="secondary" disabled={busy || form.gemini_model === s.data.gemini_model} onClick={() => save("gemini_model", form.gemini_model)}>احفظ</Btn>
            </div>
          </label>
          <Muted>لو جوجل وقفت موديل، غيّره من هنا ويشتغل على طول.</Muted>
        </Card>
      </Grid>
      {msg && <Muted>{msg}</Muted>}
      {i.error ? <ErrorBox error={i.error} /> : !i.data ? <Loading /> : <>
        <Grid cols={2}>
          <Card title="أسباب الفشل (7 أيام)">
            {i.data.by_reason.length ? <Table cols={["السبب", "المنصة", "عدد", "اتمنع"]} minWidth={360}>
              {i.data.by_reason.map((r) => <tr key={r.reason + r.platform} style={tr}><td style={{ ...td, direction: "ltr" }}>{r.reason}</td><td style={td}>{r.platform ?? "—"}</td><td style={td}>{r.n}</td><td style={td}>{r.blocked}</td></tr>)}
            </Table> : <Muted>مفيش فشل 🎉</Muted>}
          </Card>
          <Card title="آخر محاولات فشلت">
            {i.data.recent.length ? <Table cols={["إمتى", "مين", "السبب", ""]} minWidth={360}>
              {i.data.recent.slice(0, 15).map((r, k) => <tr key={k} style={tr}><td style={td}>{ago(r.at)}</td><td style={td}>{r.name ?? "—"}</td><td style={{ ...td, direction: "ltr" }}>{r.reason}</td><td style={td}>{r.blocked ? <Chip kind="r">اتمنع</Chip> : <Chip>اتسجل</Chip>}</td></tr>)}
            </Table> : <Muted>مفيش</Muted>}
          </Card>
        </Grid>
        <Card title="أجهزة تستاهل نظرة (7 أيام)">
          <Table cols={["الجهاز", "مسحات", "وصل للحد", "حسابات", ""]} minWidth={560}>
            {i.data.top_devices.map((x) => <tr key={x.device} style={tr}>
              <td style={{ ...td, direction: "ltr", fontFamily: "monospace" }}>{short(x.device)}</td><td style={td}>{x.scans}</td><td style={td}>{x.limited}</td>
              <td style={{ ...td, color: x.accounts > 2 ? C.redText : undefined, fontWeight: x.accounts > 2 ? 700 : 400 }}>{x.accounts}</td>
              <td style={td}>{x.blocked ? <Btn kind="ghost" disabled={busy} onClick={() => block(x.device, false)}>فك الحظر</Btn> : <Btn kind="danger" disabled={busy} onClick={() => block(x.device, true)}>احظر</Btn>}</td>
            </tr>)}
          </Table>
          <Muted>جهاز عليه أكتر من حسابين غالباً حد بيعمل أكونتات علشان يلف على الحد.</Muted>
        </Card>
        {i.data.blocked.length > 0 && <Card title="أجهزة محظورة">
          <Table cols={["الجهاز", "السبب", "من إمتى", ""]} minWidth={480}>
            {i.data.blocked.map((b) => <tr key={b.device} style={tr}><td style={{ ...td, direction: "ltr", fontFamily: "monospace" }}>{short(b.device)}</td><td style={td}>{b.reason}</td><td style={td}>{ago(b.at)}</td>
              <td style={td}><Btn kind="ghost" disabled={busy} onClick={() => block(b.device, false)}>فك الحظر</Btn></td></tr>)}
          </Table>
        </Card>}
      </>}
    </Page>
  );
}
