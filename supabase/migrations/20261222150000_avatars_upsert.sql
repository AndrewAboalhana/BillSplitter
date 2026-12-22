-- Storage upsert (x-upsert) needs SELECT + UPDATE on the object as well as INSERT; add the missing SELECT.
drop policy if exists avatars_select_own on storage.objects;
create policy avatars_select_own on storage.objects for select to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
