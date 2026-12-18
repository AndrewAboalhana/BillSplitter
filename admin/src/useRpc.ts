/**
 * Tiny data hook: runs an RPC, exposes data / error / loading and reload().
 *
 * Created by Andrew Abo Alhana — AA
 */
import { useCallback, useEffect, useState } from "react";
import { rpc } from "./supabase";

export function useRpc<T>(name: string, args?: Record<string, unknown>) {
  const key = JSON.stringify(args ?? {});
  const [state, set] = useState<{ data?: T; error?: unknown; loading: boolean }>({ loading: true });
  const load = useCallback(() => {
    set((s) => ({ ...s, loading: true }));
    rpc<T>(name, JSON.parse(key)).then((data) => set({ data, loading: false }), (error) => set({ error, loading: false }));
  }, [name, key]);
  useEffect(load, [load]);
  return { ...state, reload: load };
}
