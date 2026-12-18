/**
 * Supabase client for the admin dashboard. Uses ONLY the public URL + anon key; every admin action is a
 * security-definer RPC that checks profiles.is_admin on the server (supabase/migrations/20261218150000_admin.sql).
 *
 * Created by Andrew Abo Alhana — AA
 */
import { createClient } from "@supabase/supabase-js";

const url = import.meta.env.VITE_SUPABASE_URL as string | undefined;
const key = import.meta.env.VITE_SUPABASE_ANON_KEY as string | undefined;
export const configured = Boolean(url && key) || import.meta.env.VITE_MOCK === "1";
export const supabase = createClient(url ?? "http://localhost", key ?? "missing", { auth: { persistSession: true, detectSessionInUrl: true } });

export const mock = import.meta.env.VITE_MOCK === "1";

export async function rpc<T>(name: string, args?: Record<string, unknown>): Promise<T> {
  if (mock) {
    const { fixtures } = await import("./mock");
    if (!fixtures[name]) return null as T;
    return fixtures[name](args ?? {}) as T;
  }
  const { data, error } = await supabase.rpc(name, args ?? {});
  if (error) throw new Error(error.message);
  return data as T;
}
