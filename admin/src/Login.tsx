/**
 * Login — Google (same as the app) or an email magic link. Access is decided on the server (is_admin).
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useState } from "react";
import { supabase } from "./supabase";
import { Btn, C, card, input, label } from "./ui";

export function Login() {
  const [email, setEmail] = useState("");
  const [msg, setMsg] = useState<string | null>(null);
  const redirectTo = location.origin + location.pathname;
  return (
    <div dir="rtl" style={{ minHeight: "100vh", display: "flex", alignItems: "center", justifyContent: "center", padding: 24 }}>
      <div style={{ ...card, width: "100%", maxWidth: 400, gap: 16, borderRadius: 28, padding: 28 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <div style={{ width: 44, height: 44, borderRadius: 14, background: C.lime, color: C.onLime, display: "flex", alignItems: "center", justifyContent: "center", fontWeight: 700, fontSize: 22 }}>S</div>
          <div style={{ display: "flex", flexDirection: "column" }}><span style={{ fontWeight: 700, fontSize: 22 }}>Split Admin</span><span style={{ fontSize: 13, color: C.text2 }}>للأدمن بس</span></div>
        </div>
        <Btn onClick={() => supabase.auth.signInWithOAuth({ provider: "google", options: { redirectTo } })}>دخول بـ Google</Btn>
        <form onSubmit={async (e) => {
          e.preventDefault();
          const { error } = await supabase.auth.signInWithOtp({ email, options: { emailRedirectTo: redirectTo, shouldCreateUser: false } });
          setMsg(error ? error.message : "بعتنالك لينك الدخول على الإيميل");
        }} style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <label style={label}>أو بلينك على الإيميل<input dir="ltr" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} style={input} /></label>
          <Btn kind="ghost" type="submit">ابعت اللينك</Btn>
        </form>
        {msg && <span style={{ fontSize: 13, color: C.text2 }}>{msg}</span>}
      </div>
    </div>
  );
}
