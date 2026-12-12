-- Receipt Studio extras (Pro): a hand-drawn signature (compact point string), InstaPay QR flag + address and
-- stickers now travel in `style`. Raise the style cap from 2 KB to 6 KB; everything else is unchanged.
-- (The user's own background photo never leaves the device, so it is not stored.)
create or replace function public.save_receipt_memory(p_title text, p_theme text, p_style jsonb, p_data jsonb, p_caption text default '')
returns uuid language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if not public.is_pro() then raise exception 'pro_required'; end if;
  if char_length(trim(coalesce(p_title, ''))) not between 1 and 80 then raise exception 'invalid_title'; end if;
  if pg_column_size(p_data) > 8000 or pg_column_size(coalesce(p_style, '{}'::jsonb)) > 6000 then raise exception 'too_large'; end if;
  if (select count(*) from public.receipt_memories where user_id = auth.uid()) >= 200 then raise exception 'memory_limit'; end if;
  insert into public.receipt_memories (user_id, title, theme_id, style, data, caption)
  values (auth.uid(), trim(p_title), p_theme, coalesce(p_style, '{}'::jsonb), p_data, left(coalesce(p_caption, ''), 60))
  returning id into v_id;
  return v_id;
end $$;
