-- Push sender hook (phase A4) without the Dashboard webhook UI: on every new notification, call the
-- send-push Edge Function through pg_net. URL + secret come from Supabase Vault (never stored in the repo):
--   select vault.create_secret('https://<ref>.supabase.co/functions/v1/send-push', 'push_function_url');
--   select vault.create_secret('<same value as PUSH_WEBHOOK_SECRET>', 'push_webhook_secret');
-- Not part of CI (needs pg_net + vault, which plain Postgres lacks).
create extension if not exists pg_net;

create or replace function public.tg_send_push() returns trigger
language plpgsql security definer set search_path = public as $$
declare v_url text; v_secret text;
begin
  select decrypted_secret into v_url from vault.decrypted_secrets where name = 'push_function_url';
  select decrypted_secret into v_secret from vault.decrypted_secrets where name = 'push_webhook_secret';
  if v_url is null or v_secret is null then return new; end if;  -- not configured yet: feed still works
  perform net.http_post(
    url := v_url,
    headers := jsonb_build_object('Content-Type', 'application/json', 'x-push-secret', v_secret),
    body := jsonb_build_object('type', 'INSERT', 'table', 'notifications', 'record', to_jsonb(new))
  );
  return new;
end $$;

drop trigger if exists send_push on public.notifications;
create trigger send_push after insert on public.notifications for each row execute function public.tg_send_push();
