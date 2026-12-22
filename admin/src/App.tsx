/**
 * App shell: auth gate (Supabase session + server-side admin check), hash routing, sidebar.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { Component, useEffect, useState, type ReactNode } from "react";
import type { Session } from "@supabase/supabase-js";
import { configured, mock, rpc, supabase } from "./supabase";
import { PAGES, Sidebar, type PageId } from "./Sidebar";
import { Login } from "./Login";
import { C } from "./ui";
import { Overview } from "./pages/Overview";
import { Users } from "./pages/Users";
import { Scans } from "./pages/Scans";
import { Groups } from "./pages/Groups";
import { Campaigns } from "./pages/Campaigns";
import { Offers } from "./pages/Offers";
import { Control } from "./pages/Control";
import { Feedback } from "./pages/Feedback";
import { Pro } from "./pages/Pro";
import { Audit } from "./pages/Audit";
import { Reports } from "./pages/Reports";
import { Security } from "./pages/Security";

const route = (): PageId => {
  const id = location.hash.replace(/^#\/?/, "").split("?")[0] as PageId;
  return PAGES.some(([p]) => p === id) ? id : "overview";
};

export function App() {
  const [session, setSession] = useState<Session | null | undefined>(undefined);
  const [admin, setAdmin] = useState<"checking" | "yes" | "no">("checking");
  const [hasPro, setHasPro] = useState(false);
  const [page, setPage] = useState<PageId>(route());

  useEffect(() => {
    if (mock) setSession({ user: { id: "mock", email: "andrew@example.com", user_metadata: { full_name: "Andrew" } } } as unknown as Session);
    else supabase.auth.getSession().then(({ data }) => setSession(data.session));
    const { data } = supabase.auth.onAuthStateChange((_e, s) => { if (!mock) setSession(s); });
    const onHash = () => setPage(route());
    addEventListener("hashchange", onHash);
    return () => { data.subscription.unsubscribe(); removeEventListener("hashchange", onHash); };
  }, []);

  useEffect(() => {
    if (!session) return;
    setAdmin("checking");
    rpc("assert_admin").then(() => setAdmin("yes"), () => setAdmin("no"));
    // The Pro page exists only on databases with the Pro migration.
    rpc("admin_pro_stats").then(() => setHasPro(true), () => setHasPro(false));
  }, [session?.user.id]);

  if (!configured) return <Center>الداشبورد محتاجة VITE_SUPABASE_URL و VITE_SUPABASE_ANON_KEY (شوف admin/README.md).</Center>;
  if (session === undefined) return <Center>بيحمّل…</Center>;
  if (!session) return <Login />;
  if (admin === "checking") return <Center>بنتأكد من الصلاحيات…</Center>;
  if (admin === "no") return <Center>الحساب ده ({session.user.email}) مش أدمن. <button onClick={() => supabase.auth.signOut()} style={{ background: "none", border: 0, color: C.lime, font: "inherit", cursor: "pointer" }}>خروج</button></Center>;

  const pages = PAGES.filter(([id]) => id !== "pro" || hasPro);
  const name = (session.user.user_metadata?.full_name as string) || session.user.email || "Admin";
  const Body = { overview: Overview, users: Users, scans: Scans, groups: Groups, campaigns: Campaigns, offers: Offers, control: Control, feedback: Feedback, pro: hasPro ? Pro : Overview, reports: Reports, security: Security, audit: Audit }[page];
  return (
    <div dir="rtl" style={{ display: "flex", flexWrap: "wrap", background: C.bg, color: C.text, minHeight: "100vh" }}>
      <Sidebar active={page} pages={pages} name={name} onSignOut={() => supabase.auth.signOut()} />
      <Boundary key={page}><Body /></Boundary>
    </div>
  );
}

function Center({ children }: { children: React.ReactNode }) {
  return <div dir="rtl" style={{ minHeight: "100vh", display: "flex", alignItems: "center", justifyContent: "center", color: C.text2, fontSize: 15, padding: 24, textAlign: "center" }}>{children}</div>;
}

/** A page that throws shows its error instead of a blank screen (usually: database migration not pushed yet). */
class Boundary extends Component<{ children: ReactNode }, { error: Error | null }> {
  state = { error: null as Error | null };
  static getDerivedStateFromError(error: Error) { return { error }; }
  render() {
    if (!this.state.error) return this.props.children;
    return <main style={{ flex: "999 1 560px", padding: "32px 36px" }}><div style={{ background: C.redBg, color: C.redText, borderRadius: 16, padding: "12px 16px", fontSize: 14 }}>
      الصفحة دي وقعت: {this.state.error.message}. غالباً الداتابيز محتاجة <code dir="ltr">supabase db push</code>.</div></main>;
  }
}
