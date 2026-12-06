-- Pro "memories": themed receipts saved to a personal gallery. Same lock model as saved_people:
-- rows survive a lapse, but content is withheld (locked=true) until Pro is back. RPC access only.
create table public.receipt_memories (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 80),
  theme_id text not null check (char_length(theme_id) between 1 and 30),
  style jsonb not null default '{}'::jsonb,
  data jsonb not null,
  caption text not null default '' check (char_length(caption) <= 60),
  created_at timestamptz not null default now()
);
create index receipt_memories_user on public.receipt_memories (user_id, created_at desc);
alter table public.receipt_memories enable row level security;   -- no policies: RPCs only

create function public.save_receipt_memory(p_title text, p_theme text, p_style jsonb, p_data jsonb, p_caption text default '')
returns uuid language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if not public.is_pro() then raise exception 'pro_required'; end if;
  if char_length(trim(coalesce(p_title, ''))) not between 1 and 80 then raise exception 'invalid_title'; end if;
  if pg_column_size(p_data) > 8000 or pg_column_size(coalesce(p_style, '{}'::jsonb)) > 2000 then raise exception 'too_large'; end if;
  if (select count(*) from public.receipt_memories where user_id = auth.uid()) >= 200 then raise exception 'memory_limit'; end if;
  insert into public.receipt_memories (user_id, title, theme_id, style, data, caption)
  values (auth.uid(), trim(p_title), p_theme, coalesce(p_style, '{}'::jsonb), p_data, left(coalesce(p_caption, ''), 60))
  returning id into v_id;
  return v_id;
end $$;

create function public.list_receipt_memories()
returns table (id uuid, title text, theme_id text, style jsonb, data jsonb, caption text, created_at timestamptz, locked boolean)
language sql stable security definer set search_path = public as $$
  select m.id,
         case when public.is_pro() then m.title end, case when public.is_pro() then m.theme_id end,
         case when public.is_pro() then m.style end, case when public.is_pro() then m.data end,
         case when public.is_pro() then m.caption end, m.created_at, not public.is_pro()
  from public.receipt_memories m where m.user_id = auth.uid() order by m.created_at desc limit 200
$$;

create function public.delete_receipt_memory(p_id uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_pro() then raise exception 'pro_required'; end if;
  delete from public.receipt_memories where id = p_id and user_id = auth.uid();
end $$;

revoke all on function public.save_receipt_memory(text, text, jsonb, jsonb, text), public.list_receipt_memories(),
  public.delete_receipt_memory(uuid) from public, anon;
grant execute on function public.save_receipt_memory(text, text, jsonb, jsonb, text), public.list_receipt_memories(),
  public.delete_receipt_memory(uuid) to authenticated;
