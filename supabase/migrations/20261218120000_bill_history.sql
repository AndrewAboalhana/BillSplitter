-- Bill history in the cloud (everyone, free and Pro): the history the app keeps on the phone is mirrored to the
-- account so it comes back after reinstalling / on a new phone. Only the numbers and names of a split bill are
-- stored (never the receipt image). Max 300 bills per account (oldest dropped), payload ≤ 8 KB.
create table if not exists public.bill_history (
  user_id    uuid not null references auth.users (id) on delete cascade,
  local_id   bigint not null,
  created_at timestamptz not null,
  payload    jsonb not null,
  primary key (user_id, local_id)
);
alter table public.bill_history enable row level security;
drop policy if exists bill_history_own on public.bill_history;
create policy bill_history_own on public.bill_history for select to authenticated using (user_id = auth.uid());
revoke insert, update, delete on public.bill_history from anon, authenticated;

create or replace function public.save_bill_history(p_local_id bigint, p_created_ms bigint, p_payload jsonb)
returns void language plpgsql security definer set search_path = public as $$
declare v_user uuid := auth.uid();
begin
  if v_user is null then raise exception 'not_signed_in'; end if;
  if pg_column_size(p_payload) > 8000 then raise exception 'too_large'; end if;
  insert into bill_history (user_id, local_id, created_at, payload) values (v_user, p_local_id, to_timestamp(p_created_ms / 1000.0), p_payload)
  on conflict (user_id, local_id) do update set created_at = excluded.created_at, payload = excluded.payload;
  delete from bill_history where user_id = v_user and local_id in (
    select local_id from bill_history where user_id = v_user order by created_at desc offset 300
  );
end $$;

create or replace function public.delete_bill_history(p_local_id bigint default null)
returns void language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_signed_in'; end if;
  -- null = clear the whole history of this account
  delete from bill_history where user_id = auth.uid() and (p_local_id is null or local_id = p_local_id);
end $$;

create or replace function public.list_bill_history()
returns table (local_id bigint, created_at timestamptz, payload jsonb)
language sql stable security definer set search_path = public as $$
  select local_id, created_at, payload from bill_history where user_id = auth.uid() order by created_at desc limit 300;
$$;

revoke execute on function public.save_bill_history(bigint, bigint, jsonb), public.delete_bill_history(bigint), public.list_bill_history() from public, anon;
grant execute on function public.save_bill_history(bigint, bigint, jsonb), public.delete_bill_history(bigint), public.list_bill_history() to authenticated;
