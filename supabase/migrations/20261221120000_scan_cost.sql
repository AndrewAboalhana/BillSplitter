-- Scan cost tracking: model + token counts per scan (from Gemini usageMetadata), so the admin dashboard can show
-- the real cost per scan instead of estimates. No image, no receipt text.
-- Created by Andrew Abo Alhana — AA

alter table public.scan_events add column if not exists model text;
alter table public.scan_events add column if not exists input_tokens int;
alter table public.scan_events add column if not exists output_tokens int;

create or replace function public.log_scan_event(p_user uuid, p_ok boolean, p_error text, p_items int, p_ms int,
                                                 p_device text, p_ip_hash text, p_model text, p_input_tokens int, p_output_tokens int)
returns void language sql security definer set search_path = public, extensions as $$
  insert into scan_events (user_id, ok, error, items, ms, device_hash, ip_hash, model, input_tokens, output_tokens)
  values (p_user, p_ok, left(p_error, 40), p_items, p_ms,
          case when p_device is null then null else digest(p_device, 'sha256') end, p_ip_hash,
          left(p_model, 60), p_input_tokens, p_output_tokens);
$$;
revoke all on function public.log_scan_event(uuid, boolean, text, int, int, text, text, text, int, int) from public, anon, authenticated;
grant execute on function public.log_scan_event(uuid, boolean, text, int, int, text, text, text, int, int) to service_role;

-- Tokens per model over the last p_days (the dashboard multiplies by the model's price).
create or replace function public.admin_scan_cost(p_days int default 30) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare d int := least(greatest(p_days, 1), 90);
begin
  perform assert_admin();
  return (select coalesce(jsonb_agg(jsonb_build_object('model', model, 'scans', n, 'input', inp, 'output', outp, 'avg_ms', ms) order by n desc), '[]') from (
    select model, count(*) n, coalesce(sum(input_tokens), 0) inp, coalesce(sum(output_tokens), 0) outp, round(avg(ms)) ms
    from scan_events where model is not null and at >= now() - make_interval(days => d) group by model) x);
end $$;
revoke all on function public.admin_scan_cost(int) from public, anon;
grant execute on function public.admin_scan_cost(int) to authenticated;
