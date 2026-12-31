-- AI for the few written items the phone can't place (Edge Function shop-understand). Only counts and token use are kept, never the words.
-- Created by Andrew Abo Alhana — AA
create table public.ai_item_uses (
  user_id uuid not null references public.profiles (id) on delete cascade,
  day date not null,
  times int not null default 0,
  input_tokens bigint not null default 0,
  output_tokens bigint not null default 0,
  primary key (user_id, day)
);
alter table public.ai_item_uses enable row level security;
revoke all on public.ai_item_uses from anon, authenticated;

-- 'ok' or the reason. Everything the function must know before it spends anything.
create function public.ai_items_begin(p_user uuid, p_group uuid) returns text
language plpgsql security definer set search_path = public as $$
declare n int;
begin
  if is_banned(p_user) then return 'banned'; end if;
  if not feature_on('home_shopping', p_user) or not feature_on('home_ai', p_user) then return 'feature_off'; end if;
  if not exists (select 1 from group_members where group_id = p_group and user_id = p_user and removed_at is null) then return 'forbidden'; end if;
  if setting_num('ai_daily_budget_usd', 0) > 0 and ai_spend_today_usd() >= setting_num('ai_daily_budget_usd', 0) then return 'ai_paused'; end if;
  insert into ai_item_uses as a (user_id, day, times) values (p_user, cairo_today(), 1)
    on conflict (user_id, day) do update set times = a.times + 1 where a.times < setting('ai_items_per_day') returning times into n;
  if n is null or n > setting('ai_items_per_day') then return 'ai_items_limit'; end if;
  return 'ok';
end $$;

-- A failed call gives the try back; a good one records what it cost.
create function public.ai_items_end(p_user uuid, p_ok boolean, p_input int, p_output int) returns void
language sql security definer set search_path = public as $$
  update ai_item_uses set times = greatest(0, times - case when p_ok then 0 else 1 end), input_tokens = input_tokens + coalesce(p_input, 0), output_tokens = output_tokens + coalesce(p_output, 0)
  where user_id = p_user and day = cairo_today()
$$;

-- The daily AI budget covers scans and this together.
create or replace function public.ai_spend_today_usd() returns numeric
language sql stable security definer set search_path = public as $$
  select round(((coalesce((select sum(input_tokens) from scan_events where at >= (date_trunc('day', now() at time zone 'Africa/Cairo') at time zone 'Africa/Cairo')), 0)
                + coalesce((select sum(input_tokens) from ai_item_uses where day = cairo_today()), 0)) * setting_num('price_in_per_m', 0.30)
              + (coalesce((select sum(output_tokens) from scan_events where at >= (date_trunc('day', now() at time zone 'Africa/Cairo') at time zone 'Africa/Cairo')), 0)
                + coalesce((select sum(output_tokens) from ai_item_uses where day = cairo_today()), 0)) * setting_num('price_out_per_m', 2.50)) / 1000000.0, 4)
$$;

revoke all on function public.ai_items_begin(uuid, uuid), public.ai_items_end(uuid, boolean, int, int) from public, anon, authenticated;
grant execute on function public.ai_items_begin(uuid, uuid), public.ai_items_end(uuid, boolean, int, int) to service_role;

-- closed until opened from the dashboard (it costs money and sends words to an AI service)
update public.app_config set rollouts = '{"home_ai": {"pct": 0, "users": []}}'::jsonb || rollouts;
