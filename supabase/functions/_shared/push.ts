// FCM message for one notification row. data.channel (set by the server's home_notify): urgent / activity / quiet; missing = activity.
// Android with buttons goes data-only: the app builds that notification itself, because FCM can't carry buttons.
// Created by Andrew Abo Alhana — AA
export type PushRow = { id: string; kind: string; group_id?: string | null; title_ar: string; body_ar: string; data?: Record<string, unknown> | null };

export function buildMessage(row: PushRow, token: string, platform: string) {
  const d = row.data ?? {};
  const s = (k: string) => (d[k] == null ? "" : typeof d[k] === "string" ? d[k] as string : JSON.stringify(d[k]));
  const channel = ["urgent", "quiet"].includes(s("channel")) ? s("channel") : "activity";
  const tag = s("tag"), actions = s("actions");
  const data: Record<string, string> = {
    group_id: row.group_id ?? "", kind: row.kind, notification_id: row.id, route: s("route"), channel, tag, actions,
    item_id: s("item_id"), bill_id: s("bill_id"), cycle: s("cycle"), keys: s("keys"),
  };
  if (platform === "android" && actions) {
    return { token, data: { ...data, title: row.title_ar, body: row.body_ar }, android: { priority: "HIGH" } };
  }
  return {
    token, notification: { title: row.title_ar, body: row.body_ar }, data,
    android: { priority: channel === "quiet" ? "NORMAL" : "HIGH", notification: { channel_id: `split_${channel}`, ...(tag ? { tag } : {}) } },
    apns: {
      headers: { ...(tag ? { "apns-collapse-id": tag.slice(0, 64) } : {}) },
      payload: {
        aps: {
          ...(channel === "quiet" ? {} : { sound: "default" }),
          "interruption-level": channel === "urgent" ? "time-sensitive" : channel === "quiet" ? "passive" : "active",
          ...(s("route").startsWith("home_") ? { "content-available": 1 } : {}),  // lets the app refresh its widget
          ...(actions ? { category: actions.replace(/,/g, "_") } : {}),
        },
      },
    },
  };
}
