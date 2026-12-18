-- scan-receipt (service_role) must be able to write scan events. Explicit, so it doesn't depend on default grants.
-- Created by Andrew Abo Alhana — AA
grant execute on function public.log_scan_event(uuid, boolean, text, int, int) to service_role;
