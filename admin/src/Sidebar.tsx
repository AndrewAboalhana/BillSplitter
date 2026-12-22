/**
 * Sidebar — matches the canvas "Sidebar (component)" artboard.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { C } from "./ui";

export type PageId = "overview" | "users" | "scans" | "groups" | "campaigns" | "offers" | "control" | "feedback" | "pro" | "reports" | "security" | "audit";
export const PAGES: [PageId, string][] = [
  ["overview", "نظرة عامة"], ["users", "المستخدمين"], ["scans", "المسح والـ AI"], ["groups", "الجروبات"],
  ["campaigns", "الإشعارات"], ["offers", "العروض"], ["control", "التحكم في التطبيق"],
  ["feedback", "الرأي والأعطال"], ["pro", "Pro والإيرادات"], ["reports", "البلاغات"], ["security", "الأمان والتكلفة"], ["audit", "الباك أب والسجل"],
];

export function Sidebar({ active, pages, name, onSignOut }: { active: PageId; pages: [PageId, string][]; name: string; onSignOut: () => void }) {
  return (
    <nav aria-label="القائمة" style={{ width: 260, minHeight: "100vh", boxSizing: "border-box", background: C.side, borderLeft: `1px solid ${C.border}`, padding: "28px 18px", display: "flex", flexDirection: "column", gap: 6, flex: "1 1 260px", maxWidth: 260 }}>
      <div style={{ display: "flex", alignItems: "center", gap: 10, padding: "0 10px 24px" }}>
        <div style={{ width: 36, height: 36, borderRadius: 12, background: C.lime, color: C.onLime, display: "flex", alignItems: "center", justifyContent: "center", fontWeight: 700, fontSize: 18 }}>S</div>
        <div style={{ display: "flex", flexDirection: "column" }}><span style={{ fontWeight: 700, fontSize: 18 }}>Split Admin</span><span style={{ fontSize: 12, color: C.text2 }}>لوحة التحكم</span></div>
      </div>
      {pages.map(([id, label]) => {
        const on = id === active;
        return (
          <a key={id} href={`#/${id}`} aria-current={on ? "page" : undefined} style={{ display: "flex", alignItems: "center", gap: 12, padding: "12px 14px", borderRadius: 14, fontSize: 15, minHeight: 44, boxSizing: "border-box", textDecoration: "none", ...(on ? { background: C.inner, color: C.lime, fontWeight: 600 } : { color: C.text3 }) }}>
            <span style={{ width: 8, height: 8, borderRadius: 99, background: on ? C.lime : C.dotOff }} /><span>{label}</span>
          </a>
        );
      })}
      <div style={{ flexGrow: 1 }} />
      <div style={{ borderTop: `1px solid ${C.border}`, padding: "16px 10px 0", display: "flex", alignItems: "center", gap: 10 }}>
        <div style={{ width: 34, height: 34, borderRadius: 999, background: C.inner, display: "flex", alignItems: "center", justifyContent: "center", fontSize: 13 }}>{name.charAt(0).toUpperCase()}</div>
        <div style={{ display: "flex", flexDirection: "column", flex: 1, minWidth: 0 }}><span style={{ fontSize: 14, fontWeight: 600, overflow: "hidden", textOverflow: "ellipsis" }}>{name}</span><span style={{ fontSize: 12, color: C.text2 }}>Owner</span></div>
        <button onClick={onSignOut} style={{ background: "none", border: 0, color: C.text2, font: "inherit", fontSize: 12, cursor: "pointer", minHeight: 44 }}>خروج</button>
      </div>
    </nav>
  );
}
