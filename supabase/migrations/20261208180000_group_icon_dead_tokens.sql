-- B1: group icon (canvas "New group" picker: sparkle/mint, home/peach, receipt/grey, activity/blue).
alter table public.groups add column if not exists icon text not null default 'sparkle'
  check (icon in ('sparkle', 'home', 'receipt', 'activity'));

create or replace function public.set_group_icon(p_group uuid, p_icon text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  if p_icon not in ('sparkle', 'home', 'receipt', 'activity') then raise exception 'invalid_icon'; end if;
  update public.groups set icon = p_icon where id = p_group;
end $$;
revoke execute on function public.set_group_icon(uuid, text) from public, anon;
grant execute on function public.set_group_icon(uuid, text) to authenticated;

-- Push: dead FCM tokens are removed by send-push through this RPC (anon key + the webhook secret from Vault),
-- so the function never needs the service-role key.
create or replace function public.remove_push_tokens(p_secret text, p_tokens text[]) returns int
language plpgsql security definer set search_path = public as $$
declare v_secret text; n int;
begin
  begin
    select decrypted_secret into v_secret from vault.decrypted_secrets where name = 'push_webhook_secret';
  exception when others then v_secret := null;  -- no Vault (plain Postgres / tests)
  end;
  if v_secret is null or p_secret is distinct from v_secret then raise exception 'forbidden'; end if;
  delete from device_tokens where token = any (p_tokens);
  get diagnostics n = row_count;
  return n;
end $$;
revoke execute on function public.remove_push_tokens(text, text[]) from public;
grant execute on function public.remove_push_tokens(text, text[]) to anon, authenticated;
