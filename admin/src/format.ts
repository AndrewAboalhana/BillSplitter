/**
 * Arabic-friendly formatting helpers (numbers stay Latin digits like the design).
 *
 * Created by Andrew Abo Alhana — AA
 */
export const n = (v: unknown) => (typeof v === "number" ? v : Number(v ?? 0)).toLocaleString("en-US");
export const pct = (a: number, b: number) => (b > 0 ? Math.round((a / b) * 100) : 0);
export const egp = (cents: number) => {
  const v = cents / 100;
  if (v >= 1_000_000) return `${(v / 1_000_000).toFixed(2).replace(/\.?0+$/, "")}M ج`;
  return `${Math.round(v).toLocaleString("en-US")} ج`;
};

export function ago(iso?: string | null): string {
  if (!iso) return "—";
  const s = (Date.now() - new Date(iso).getTime()) / 1000;
  if (s < 60) return "دلوقتي";
  const m = Math.floor(s / 60);
  if (m < 60) return m === 1 ? "من دقيقة" : m === 2 ? "من دقيقتين" : `من ${m} ${m <= 10 ? "دقايق" : "دقيقة"}`;
  const h = Math.floor(m / 60);
  if (h < 24) return h === 1 ? "من ساعة" : h === 2 ? "من ساعتين" : `من ${h} ${h <= 10 ? "ساعات" : "ساعة"}`;
  const d = Math.floor(h / 24);
  if (d === 1) return "امبارح";
  if (d === 2) return "من يومين";
  if (d < 7) return `من ${d} أيام`;
  if (d < 14) return "من أسبوع";
  return date(iso);
}

const MONTHS = ["يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"];
export function date(iso?: string | null, withYear = false): string {
  if (!iso) return "—";
  const d = new Date(iso);
  return `${d.getDate()} ${MONTHS[d.getMonth()]}${withYear ? " " + d.getFullYear() : ""}`;
}
export function time(iso: string): string {
  const d = new Date(iso);
  const today = new Date().toDateString() === d.toDateString();
  if (!today) return ago(iso);
  return `${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
}
