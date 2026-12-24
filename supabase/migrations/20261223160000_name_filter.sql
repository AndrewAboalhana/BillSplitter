-- Word filter for the text other people can see (App Review 1.2, user-generated content): profile name, username,
-- group name, name-only members. Reports and blocks already exist (20261222140000_profiles_public.sql).
-- Whole words only, so ordinary names that contain a listed word are not refused.
create table if not exists public.blocked_words (word text primary key);
alter table public.blocked_words enable row level security; -- no policies: only the functions below and the SQL editor
revoke all on public.blocked_words from anon, authenticated;

insert into public.blocked_words (word) values
  ('fuck'),('fucker'),('fucking'),('shit'),('bitch'),('cunt'),('whore'),('slut'),('nigger'),('nigga'),('faggot'),
  ('porn'),('rapist'),('nazi'),('hitler'),
  ('شرموط'),('شرموطه'),('متناك'),('متناكه'),('منيوك'),('كسمك'),('كسامك'),('قحبه'),('عرص'),('معرص'),('زبي'),('طيزك'),('خول'),('احا')
on conflict do nothing;

create or replace function public.text_allowed(p text) returns boolean
language sql stable security definer set search_path = public as $$
  select not exists (
    select 1
    from regexp_split_to_table(
      translate(regexp_replace(lower(coalesce(p, '')), '[\u064B-\u0652\u0640]', '', 'g'), 'أإآىة01345@$', 'ااايهoieasas'),
      '[^a-z\u0621-\u064A]+') w
    join blocked_words b on b.word = w)
$$;
revoke execute on function public.text_allowed(text) from public, anon, authenticated;

create or replace function public.check_visible_text() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_table_name = 'profiles' then
    if tg_op = 'INSERT' then
      -- Sign-up must never fail because of a name.
      if not text_allowed(new.display_name) then new.display_name := 'User'; end if;
      return new;
    end if;
    if (new.display_name is distinct from old.display_name and not text_allowed(new.display_name))
       or (new.username is distinct from old.username and not text_allowed(new.username)) then
      raise exception 'name_not_allowed';
    end if;
  elsif tg_table_name = 'groups' then
    if (tg_op = 'INSERT' or new.name is distinct from old.name) and not text_allowed(new.name) then
      raise exception 'name_not_allowed';
    end if;
  elsif new.ghost_name is not null and pg_trigger_depth() = 1  -- deeper = account deletion keeping history: never block it
    and (tg_op = 'INSERT' or new.ghost_name is distinct from old.ghost_name) and not text_allowed(new.ghost_name) then
    raise exception 'name_not_allowed';
  end if;
  return new;
end $$;

drop trigger if exists profiles_text on public.profiles;
create trigger profiles_text before insert or update on public.profiles for each row execute function public.check_visible_text();
drop trigger if exists groups_text on public.groups;
create trigger groups_text before insert or update on public.groups for each row execute function public.check_visible_text();
drop trigger if exists members_text on public.group_members;
create trigger members_text before insert or update on public.group_members for each row execute function public.check_visible_text();
