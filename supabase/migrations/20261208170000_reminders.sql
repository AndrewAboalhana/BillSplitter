-- A5: "فكّره" / "فكّر الكل" become real notifications (→ push via the send_push trigger).
-- Any member may remind; targets = p_member, or everyone who owes (balance < 0). Name-only members are skipped
-- (no account → the app falls back to the share sheet). One reminder per sender → receiver per group per day.
create or replace function public.send_reminders(p_group uuid, p_member uuid default null) returns int
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); my_name text; gname text; cur text; n int := 0; r record;
begin
  if me is null or not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  select display_name into my_name from profiles where id = me;
  select name, currency into gname, cur from groups where id = p_group;
  for r in
    select b.member_id, b.user_id, b.balance_cents from public.get_group_balances(p_group) b
    where b.user_id is not null and b.user_id <> me
      and (case when p_member is null then b.balance_cents < 0 else b.member_id = p_member end)
  loop
    if exists (select 1 from notifications x where x.user_id = r.user_id and x.group_id = p_group and x.kind = 'reminder'
               and x.data ->> 'from_user' = me::text and x.created_at::date = current_date) then continue; end if;
    insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
    values (r.user_id, p_group, 'reminder',
            'تذكير من ' || coalesce(my_name, 'صاحبك'), 'Reminder from ' || coalesce(my_name, 'a friend'),
            case when r.balance_cents < 0 then 'عليك ' || money_text(-r.balance_cents) || ' في ' || gname else 'سوّي حسابك في ' || gname end,
            case when r.balance_cents < 0 then 'You owe ' || money_text(-r.balance_cents) || ' in ' || gname else 'Settle up in ' || gname end,
            jsonb_build_object('from_user', me));
    n := n + 1;
  end loop;
  return n;
end $$;
revoke execute on function public.send_reminders(uuid, uuid) from public, anon;
grant execute on function public.send_reminders(uuid, uuid) to authenticated;
