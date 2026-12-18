/**
 * Split Admin — shared UI pieces. Every size/color mirrors the Claude Design canvas "Split Admin dashboard"
 * (https://claude.ai/artifact/8P5fay3rXL3uoNLHXLTxzE). Change the design first, then here.
 *
 * Created by Andrew Abo Alhana — AA
 */
import type { CSSProperties, ReactNode } from "react";

export const C = {
  bg: "#0B1511", side: "#0E1A15", card: "#14211B", inner: "#1C2E25", border: "#24372D", rowLine: "#1C2E25",
  text: "#EEF3EE", text2: "#9AAAA1", text3: "#C9D4CD", lime: "#C6F24E", onLime: "#0F3D2E",
  green: "#4CC39F", red: "#FF8F73", redBg: "#3A1F18", redText: "#FFC2B2", mint: "#16302A", mintText: "#BDEBDC",
  grey: "#5E6B63", dotOff: "#3A5146", trackOff: "#2E4238",
};

export const card: CSSProperties = { background: C.card, border: `1px solid ${C.border}`, borderRadius: 24, padding: 22, display: "flex", flexDirection: "column", gap: 12 };
export const input: CSSProperties = { background: C.inner, border: `1px solid ${C.border}`, borderRadius: 16, padding: "12px 14px", color: C.text, font: "inherit", fontSize: 15, minHeight: 44, boxSizing: "border-box" };
export const label: CSSProperties = { display: "flex", flexDirection: "column", gap: 6, fontSize: 13, color: C.text2 };
export const h2: CSSProperties = { margin: 0, fontSize: 17 };

export function Page({ title, sub, actions, children }: { title: string; sub?: ReactNode; actions?: ReactNode; children: ReactNode }) {
  return (
    <main style={{ flex: "999 1 560px", minWidth: 0, padding: "32px 36px", boxSizing: "border-box", display: "flex", flexDirection: "column", gap: 20 }}>
      <header style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
        <div>
          <h1 style={{ margin: 0, fontSize: 30, fontWeight: 700 }}>{title}</h1>
          {sub && <p style={{ margin: "6px 0 0", color: C.text2, fontSize: 14 }}>{sub}</p>}
        </div>
        {actions && <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>{actions}</div>}
      </header>
      {children}
    </main>
  );
}

export function Card({ title, span, style, children, right }: { title?: string; span?: number; style?: CSSProperties; right?: ReactNode; children?: ReactNode }) {
  return (
    <section style={{ ...card, ...(span ? { gridColumn: `span ${span}` } : {}), ...style }}>
      {(title || right) && (
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10 }}>
          {title && <h2 style={h2}>{title}</h2>}{right}
        </div>
      )}
      {children}
    </section>
  );
}

export const Grid = ({ cols, children, gap = 14 }: { cols: number; children: ReactNode; gap?: number }) =>
  <div className="grid" style={{ display: "grid", gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`, gap }}>{children}</div>;

export type Tone = "up" | "down" | "mute";
export function Kpi({ label: l, value, delta, tone = "mute" }: { label: string; value: ReactNode; delta?: ReactNode; tone?: Tone }) {
  const color = tone === "up" ? C.green : tone === "down" ? C.red : C.text2;
  return (
    <div style={{ background: C.card, border: `1px solid ${C.border}`, borderRadius: 24, padding: 20, display: "flex", flexDirection: "column", gap: 8 }}>
      <span style={{ fontSize: 13, color: C.text2 }}>{l}</span>
      <span style={{ fontSize: 30, fontWeight: 700, letterSpacing: -0.5 }}>{value}</span>
      <span style={{ fontSize: 13, color, minHeight: 18 }}>{delta}</span>
    </div>
  );
}

/** Pill toggle. `on` = lime. `dim` = the inner-card background used inside cards (design: #1C2E25). */
export function Pill({ on, onClick, children, dim }: { on: boolean; onClick: () => void; children: ReactNode; dim?: boolean }) {
  return (
    <button onClick={onClick} style={{
      border: `1px solid ${C.border}`, borderRadius: 999, padding: "10px 16px", font: "inherit", fontSize: 14, cursor: "pointer", minHeight: 44,
      ...(on ? { background: C.lime, color: C.onLime, fontWeight: 600 } : { background: dim ? C.inner : C.card, color: C.text }),
    }}>{children}</button>
  );
}

export function Pills<T extends string>({ options, value, onChange, dim }: { options: [T, string][]; value: T; onChange: (v: T) => void; dim?: boolean }) {
  return <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>{options.map(([id, t]) => <Pill key={id} on={value === id} dim={dim} onClick={() => onChange(id)}>{t}</Pill>)}</div>;
}

export type ChipKind = "g" | "r" | "m";
export function Chip({ kind = "m", children }: { kind?: ChipKind; children: ReactNode }) {
  const s = kind === "r" ? { background: C.redBg, color: C.redText } : kind === "g" ? { background: C.mint, color: C.green } : { background: C.inner, color: C.text3 };
  return <span style={{ fontSize: 12, borderRadius: 999, padding: "5px 10px", whiteSpace: "nowrap", ...s }}>{children}</span>;
}

export function Btn({ kind = "primary", onClick, children, disabled, type }: { kind?: "primary" | "secondary" | "danger" | "ghost"; onClick?: () => void; children: ReactNode; disabled?: boolean; type?: "submit" | "button" }) {
  const k = kind === "primary" ? { background: C.lime, color: C.onLime, border: 0, fontWeight: 600 }
    : kind === "danger" ? { background: C.redBg, color: C.redText, border: 0 }
    : kind === "ghost" ? { background: C.inner, color: C.text, border: `1px solid ${C.border}` }
    : { background: C.card, color: C.text, border: `1px solid ${C.border}` };
  return <button type={type ?? "button"} disabled={disabled} onClick={onClick} style={{ ...k, borderRadius: 20, padding: "12px 20px", font: "inherit", fontSize: 15, minHeight: 44, cursor: disabled ? "default" : "pointer", opacity: disabled ? 0.6 : 1 }}>{children}</button>;
}

export function Bars({ values, color, height = 180, label: aria, stacked }: { values: number[]; color: string; height?: number; label: string; stacked?: { values: number[][]; colors: string[] } }) {
  const max = Math.max(1, ...(stacked ? stacked.values.map((v) => v.reduce((a, b) => a + b, 0)) : values));
  return (
    <div role="img" aria-label={aria} style={{ display: "flex", alignItems: "flex-end", gap: stacked ? 10 : 8, height, borderBottom: `1px solid ${C.border}`, paddingBottom: 6 }}>
      {stacked
        ? stacked.values.map((parts, i) => (
          <div key={i} style={{ flex: 1, display: "flex", flexDirection: "column", justifyContent: "flex-end", gap: 2, height: "100%" }}>
            {[...parts].reverse().map((v, j) => {
              const k = parts.length - 1 - j;
              return <div key={j} style={{ height: `${(v / max) * 100}%`, background: stacked.colors[k], borderRadius: k === 0 || k === parts.length - 1 ? "4px 4px 0 0" : 0 }} />;
            })}
          </div>))
        : values.map((v, i) => (
          <div key={i} style={{ flex: 1, display: "flex", flexDirection: "column", justifyContent: "flex-end", height: "100%" }}>
            <div style={{ height: `${(v / max) * 100}%`, background: color, borderRadius: "4px 4px 0 0" }} />
          </div>))}
    </div>
  );
}

export function AxisLabels({ start, end }: { start: string; end: string }) {
  return <div style={{ display: "flex", justifyContent: "space-between", fontSize: 12, color: C.text2 }}><span>{start}</span><span>{end}</span></div>;
}

export function MeterRows({ rows, color = C.lime, thick = 8 }: { rows: { label: string; value: ReactNode; pct: number }[]; color?: string; thick?: number }) {
  return <>{rows.map((r) => (
    <div key={r.label} style={{ display: "flex", flexDirection: "column", gap: 6 }}>
      <div style={{ display: "flex", justifyContent: "space-between", fontSize: 13 }}><span>{r.label}</span><span style={{ color: C.text2 }}>{r.value}</span></div>
      <div style={{ height: thick, borderRadius: 99, background: C.inner }}><div style={{ height: thick, borderRadius: 99, background: color, width: `${Math.max(0, Math.min(100, r.pct))}%` }} /></div>
    </div>))}</>;
}

export function Table({ cols, minWidth = 640, children }: { cols: string[]; minWidth?: number; children: ReactNode }) {
  return (
    <div style={{ overflowX: "auto" }}>
      <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 14, minWidth }}>
        <thead><tr style={{ color: C.text2, fontSize: 12, textAlign: "right" }}>{cols.map((c, i) => <th key={i} style={{ padding: "12px 14px", fontWeight: 500 }}>{c}</th>)}</tr></thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}
export const td: CSSProperties = { padding: "12px 14px" };
export const tr: CSSProperties = { borderTop: `1px solid ${C.rowLine}` };

export function Toggle({ on, onChange, label: l }: { on: boolean; onChange: (v: boolean) => void; label: string }) {
  return (
    <button onClick={() => onChange(!on)} aria-label={l} aria-pressed={on} style={{ width: 52, height: 30, flexShrink: 0, borderRadius: 99, border: 0, padding: 3, cursor: "pointer", display: "flex", boxSizing: "border-box", justifyContent: on ? "flex-start" : "flex-end", background: on ? C.lime : C.trackOff }}>
      <span style={{ width: 24, height: 24, borderRadius: 99, background: on ? C.onLime : C.text2 }} />
    </button>
  );
}

export const Avatar = ({ name, size = 34 }: { name: string; size?: number }) =>
  <span style={{ width: size, height: size, flexShrink: 0, borderRadius: 99, background: C.inner, display: "flex", alignItems: "center", justifyContent: "center", fontSize: size > 40 ? 20 : 13 }}>{(name || "?").trim().charAt(0)}</span>;

export const Muted = ({ children }: { children: ReactNode }) => <span style={{ fontSize: 12, color: C.text2 }}>{children}</span>;

export function Alert({ tone, children }: { tone: "red" | "lime" | "grey"; children: ReactNode }) {
  const s = tone === "red" ? { background: C.redBg, color: C.redText } : { background: C.inner, color: C.text3 };
  const dot = tone === "red" ? C.red : tone === "lime" ? C.lime : C.text2;
  return <div style={{ display: "flex", alignItems: "center", gap: 10, borderRadius: 16, padding: "12px 16px", fontSize: 14, ...s }}><span style={{ width: 8, height: 8, borderRadius: 9, background: dot }} />{children}</div>;
}

export function Loading() { return <div style={{ color: C.text2, fontSize: 14, padding: 8 }}>بيحمّل…</div>; }
export function ErrorBox({ error }: { error: unknown }) {
  return <div style={{ background: C.redBg, color: C.redText, borderRadius: 16, padding: "12px 16px", fontSize: 14 }}>حصل خطأ: {String((error as { message?: string })?.message ?? error)}</div>;
}
