-- Feature controls for «بيتنا» (shared shopping list + home bills):
--  1. labels: "new" / "beta" next to a feature, with an optional end date, set and removed from the dashboard.
--  2. setting_defs: every number the server uses (reminder gaps, caps, hours...) with its default and limits. The dashboard
--     draws this list by itself, so a new key needs one row here and no dashboard change.
--  3. The flags. Everything ships closed: rollout 0 % on the two parents, testers go in the allow-list.
-- Created by Andrew Abo Alhana — AA

-- {"<flag>": {"kind": "new" | "beta", "until": "2027-02-01"}}; no entry = no label.
alter table public.app_config add column if not exists labels jsonb not null default '{}'::jsonb;

create or replace function public.admin_update_config(p_patch jsonb, p_platform text default null) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if p_patch ? 'labels' and exists (
    select 1 from jsonb_each(p_patch -> 'labels') l
    where jsonb_typeof(l.value) <> 'null' and (coalesce(l.value ->> 'kind', '') not in ('new', 'beta') or coalesce(l.value ->> 'until', '2000-01-01') !~ '^\d{4}-\d{2}-\d{2}$')
  ) then raise exception 'bad_value'; end if;
  update app_config set
    flags = case when p_patch ? 'flags' then flags || (p_patch -> 'flags') else flags end,
    labels = case when p_patch ? 'labels' then jsonb_strip_nulls(labels || (p_patch -> 'labels')) else labels end,
    banner_ar = coalesce(p_patch ->> 'banner_ar', banner_ar),
    banner_en = coalesce(p_patch ->> 'banner_en', banner_en),
    banner_kind = coalesce(p_patch ->> 'banner_kind', banner_kind),
    banner_until = case when p_patch ? 'banner_until' then (p_patch ->> 'banner_until')::timestamptz else banner_until end,
    min_version = coalesce((p_patch ->> 'min_version')::int, min_version),
    latest_version = coalesce((p_patch ->> 'latest_version')::int, latest_version),
    store_url = case when p_platform is not null then coalesce(p_patch ->> 'store_url', store_url) else store_url end,
    support_email = coalesce(p_patch ->> 'support_email', support_email),
    maintenance = coalesce((p_patch ->> 'maintenance')::boolean, maintenance),
    maintenance_ar = coalesce(p_patch ->> 'maintenance_ar', maintenance_ar),
    maintenance_en = coalesce(p_patch ->> 'maintenance_en', maintenance_en),
    rollouts = case when p_patch ? 'rollouts' then jsonb_strip_nulls(rollouts || (p_patch -> 'rollouts')) else rollouts end,
    config_values = case when p_patch ? 'config_values' and jsonb_typeof(p_patch -> 'config_values') = 'object' then p_patch -> 'config_values' else config_values end,
    updated_at = now()
  where p_platform is null or platform = p_platform;
  perform admin_log('update_config', coalesce(p_platform, 'all'), p_patch);
end $$;

-- ------------------------------------------------------------ keys
create table public.setting_defs (
  key      text primary key check (key ~ '^[a-z0-9_]{3,40}$'),
  section  text not null,
  title_ar text not null,
  hint_ar  text not null default '',
  def      numeric not null,
  lo       numeric not null,
  hi       numeric not null,
  ord      int not null,
  check (def between lo and hi)
);
alter table public.setting_defs enable row level security;  -- RPC only
revoke all on public.setting_defs from anon, authenticated;

insert into public.setting_defs (ord, section, key, title_ar, hint_ar, def, lo, hi) values
  (10, 'هات معاك', 'shop_max_open', 'أقصى عدد أصناف في الليستة', '', 200, 10, 500),
  (11, 'هات معاك', 'shop_digest_min', 'تجميع الإضافات (دقيقة)', 'بنستنى المدة دي بعد آخر إضافة ونبعت إشعار واحد', 10, 1, 120),
  (12, 'هات معاك', 'shop_remind_hour', 'ساعة تذكير الليستة', 'بتوقيت القاهرة، من 0 لـ 23', 18, 0, 23),
  (13, 'هات معاك', 'shop_remind_every_days', 'التذكير كل كام يوم', 'أول تذكير بيبقى تاني يوم', 2, 1, 14),
  (14, 'هات معاك', 'shop_remind_max', 'أقصى عدد تذكير للصنف', 'بعدها بنسأل: لسه محتاجينها؟', 3, 0, 10),
  (20, 'الضروري', 'urgent_repeat_min', 'لو محدش رد، نكرر بعد كام دقيقة', 'مرة واحدة، وبعد نفس المدة نبلّغ اللي طلب', 30, 5, 240),
  (21, 'الضروري', 'urgent_per_day', 'ضروري في اليوم لكل شخص', 'اللي بعدها بيتضاف عادي', 3, 0, 20),
  (30, 'الاقتراحات', 'suggest_hour', 'ساعة «متأكد البيت مش محتاج حاجة؟»', 'بتوقيت القاهرة', 17, 0, 23),
  (31, 'الاقتراحات', 'suggest_per_week', 'أقصى مرات في الأسبوع', 'صفر = مقفولة', 2, 0, 7),
  (32, 'الاقتراحات', 'suggest_min_buys', 'بعد كام مرة شرا نبدأ نتوقع', '', 3, 2, 10),
  (40, 'الفواتير', 'bill_before_days', 'نفكّر قبل الميعاد بكام يوم', '', 3, 0, 14),
  (41, 'الفواتير', 'bill_hour', 'ساعة تذكير الفواتير', 'بتوقيت القاهرة', 9, 0, 23),
  (42, 'الفواتير', 'bill_late_every_days', 'المتأخرة: نفكّر كل كام يوم', '', 3, 1, 14),
  (43, 'الفواتير', 'bill_late_max', 'المتأخرة: أقصى عدد مرات', '', 4, 0, 20),
  (44, 'الفواتير', 'bill_max', 'أقصى عدد فواتير للجروب', '', 60, 5, 200),
  (50, 'الإشعارات', 'home_push_per_day', 'أقصى إشعارات تلقائية في اليوم للشخص', 'غير الضروري', 2, 0, 20),
  (51, 'الإشعارات', 'quiet_from', 'بداية الهدوء', 'الساعة اللي بنبطّل بعدها صوت', 22, 0, 23),
  (52, 'الإشعارات', 'quiet_to', 'نهاية الهدوء', '', 9, 0, 23),
  (60, 'الـ AI', 'ai_items_per_day', 'فهم الكلام بالـ AI: مرات في اليوم للشخص', 'بيشتغل بس لما التطبيق مايفهمش لوحده', 10, 0, 200);

-- Value from the dashboard, or the default above.
create function public.setting(p_key text) returns numeric
language sql stable security definer set search_path = public as $$
  select setting_num(p_key, (select def from setting_defs where key = p_key))
$$;

create function public.admin_setting_defs() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select coalesce(jsonb_agg(jsonb_build_object('key', d.key, 'section', d.section, 'title', d.title_ar, 'hint', d.hint_ar,
    'def', d.def, 'lo', d.lo, 'hi', d.hi, 'value', setting(d.key)) order by d.ord), '[]') from setting_defs d);
end $$;

-- null puts the default back.
create function public.admin_setting_def_set(p_key text, p_value numeric) returns void
language plpgsql security definer set search_path = public as $$
declare d setting_defs;
begin
  perform assert_admin();
  select * into d from setting_defs where key = p_key;
  if not found then raise exception 'bad_key'; end if;
  if p_value is null then delete from admin_settings where key = p_key;
  else
    if p_value not between d.lo and d.hi or p_value <> trunc(p_value) then raise exception 'bad_value'; end if;
    insert into admin_settings (key, value) values (p_key, to_jsonb(p_value)) on conflict (key) do update set value = excluded.value, updated_at = now();
  end if;
  perform admin_log('setting', p_key, jsonb_build_object('value', p_value));
end $$;

revoke all on function public.setting(text), public.admin_setting_defs(), public.admin_setting_def_set(text, numeric) from public, anon, authenticated;
grant execute on function public.admin_setting_defs(), public.admin_setting_def_set(text, numeric) to authenticated;

-- ------------------------------------------------------------ flags
-- Parents: home_shopping, home_bills. Parts that can be paused alone (on unless switched off): home_urgent, home_suggest,
-- home_voice, home_ai, home_widget.
update public.app_config set
  rollouts = '{"home_shopping": {"pct": 0, "users": []}, "home_bills": {"pct": 0, "users": []}}'::jsonb || rollouts,
  labels = '{"home_shopping": {"kind": "new"}, "home_bills": {"kind": "new"}}'::jsonb || labels;
