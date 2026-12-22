-- iOS row: App Store link (was blank), so the forced/soft update screen opens the store on iPhone.
update public.app_config set store_url = 'https://apps.apple.com/app/id6850379074'
where platform = 'ios' and coalesce(store_url, '') = '';
