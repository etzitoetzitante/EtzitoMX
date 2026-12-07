-- Keep the Auth user trigger and profile row in sync at account creation.
-- User metadata is display-only and must never be used for authorization.
CREATE OR REPLACE FUNCTION private.handle_new_user()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path TO ''
AS $function$
DECLARE
  profile_display_name text;
BEGIN
  profile_display_name := left(
    nullif(btrim(new.raw_user_meta_data ->> 'display_name'), ''),
    60
  );

  INSERT INTO public.profiles (id, display_name)
  VALUES (new.id, coalesce(profile_display_name, ''))
  ON CONFLICT (id) DO NOTHING;

  RETURN new;
END;
$function$;
