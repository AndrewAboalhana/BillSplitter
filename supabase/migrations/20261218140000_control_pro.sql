-- Pro build: targeting by plan. audience 'pro' = active Pro, 'free' = not Pro (offers use the caller, campaigns each user).
create or replace function public.audience_matches(p_audience text) returns boolean
language sql stable security definer set search_path = public as $$
  select case coalesce(p_audience, 'all') when 'all' then true when 'pro' then public.is_pro() else not public.is_pro() end
$$;

create or replace function public.audience_matches_user(p_audience text, p_user uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select case coalesce(p_audience, 'all') when 'all' then true when 'pro' then public.is_pro(p_user) else not public.is_pro(p_user) end
$$;
