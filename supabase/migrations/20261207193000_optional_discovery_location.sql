-- Optional discovery location.
-- Exact coordinates stay in a private schema, are rounded to ~100 m,
-- and are never returned by the discovery RPC.
BEGIN;

CREATE SCHEMA IF NOT EXISTS private;

CREATE TABLE IF NOT EXISTS private.user_locations (
  user_id uuid PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  latitude double precision NOT NULL CHECK (latitude BETWEEN -90 AND 90),
  longitude double precision NOT NULL CHECK (longitude BETWEEN -180 AND 180),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE private.user_locations ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE private.user_locations FROM PUBLIC, anon, authenticated;

CREATE POLICY "Users can access their own discovery location"
ON private.user_locations
FOR ALL
TO authenticated
USING (user_id = (SELECT auth.uid()))
WITH CHECK (user_id = (SELECT auth.uid()));

CREATE OR REPLACE FUNCTION private.set_my_discovery_location(p_latitude double precision, p_longitude double precision)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path TO ''
AS $function$
DECLARE v_user_id uuid := auth.uid();
BEGIN
  IF v_user_id IS NULL THEN RAISE EXCEPTION 'Debes iniciar sesión para compartir tu ubicación.'; END IF;
  IF p_latitude IS NULL OR p_longitude IS NULL OR p_latitude < -90 OR p_latitude > 90 OR p_longitude < -180 OR p_longitude > 180 THEN
    RAISE EXCEPTION 'Las coordenadas no son válidas.';
  END IF;
  DELETE FROM private.user_locations WHERE updated_at <= now() - interval '24 hours';
  INSERT INTO private.user_locations(user_id, latitude, longitude, updated_at)
  VALUES (v_user_id, round(p_latitude::numeric, 3)::double precision, round(p_longitude::numeric, 3)::double precision, now())
  ON CONFLICT (user_id) DO UPDATE SET latitude = EXCLUDED.latitude, longitude = EXCLUDED.longitude, updated_at = now();
END;
$function$;

CREATE OR REPLACE FUNCTION private.clear_my_discovery_location()
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path TO ''
AS $function$
DECLARE v_user_id uuid := auth.uid();
BEGIN
  IF v_user_id IS NULL THEN RAISE EXCEPTION 'Debes iniciar sesión.'; END IF;
  DELETE FROM private.user_locations WHERE user_id = v_user_id;
END;
$function$;

CREATE OR REPLACE FUNCTION private.discover_nearby_profiles(p_radius_meters integer DEFAULT 25000, p_limit integer DEFAULT 40)
RETURNS TABLE(id uuid, username text, display_name text, bio text, is_discoverable boolean, created_at timestamptz, updated_at timestamptz, distance_label text)
LANGUAGE plpgsql SECURITY DEFINER SET search_path TO ''
AS $function$
DECLARE
  v_user_id uuid := auth.uid();
  v_latitude double precision;
  v_longitude double precision;
  v_radius integer := greatest(1000, least(coalesce(p_radius_meters, 25000), 50000));
  v_limit integer := greatest(1, least(coalesce(p_limit, 40), 40));
BEGIN
  IF v_user_id IS NULL THEN RAISE EXCEPTION 'Debes iniciar sesión para descubrir perfiles cercanos.'; END IF;
  SELECT ul.latitude, ul.longitude INTO v_latitude, v_longitude
  FROM private.user_locations AS ul
  WHERE ul.user_id = v_user_id AND ul.updated_at > now() - interval '24 hours';
  IF v_latitude IS NULL OR v_longitude IS NULL THEN
    RAISE EXCEPTION 'Comparte tu ubicación nuevamente para buscar personas cercanas.';
  END IF;

  RETURN QUERY
  SELECT p.id, p.username, p.display_name, p.bio, p.is_discoverable, p.created_at, p.updated_at,
    CASE
      WHEN d.meters < 1000 THEN 'Menos de 1 km'
      WHEN d.meters < 5000 THEN '1–5 km'
      WHEN d.meters < 10000 THEN '5–10 km'
      WHEN d.meters < 25000 THEN '10–25 km'
      ELSE 'Más de 25 km'
    END
  FROM public.profiles AS p
  JOIN private.user_locations AS other_location
    ON other_location.user_id = p.id AND other_location.updated_at > now() - interval '24 hours'
  CROSS JOIN LATERAL (
    SELECT 6371000.0 * 2.0 * asin(sqrt(least(1.0,
      power(sin(radians(other_location.latitude - v_latitude) / 2.0), 2)
      + cos(radians(v_latitude)) * cos(radians(other_location.latitude))
      * power(sin(radians(other_location.longitude - v_longitude) / 2.0), 2)
    ))) AS meters
  ) AS d
  WHERE p.is_discoverable = true AND p.id <> v_user_id
    AND d.meters <= v_radius
    AND NOT private.is_blocked_between(v_user_id, p.id)
  ORDER BY d.meters ASC
  LIMIT v_limit;
END;
$function$;

CREATE OR REPLACE FUNCTION public.set_my_discovery_location(p_latitude double precision, p_longitude double precision)
RETURNS void LANGUAGE sql SECURITY INVOKER SET search_path TO ''
AS $function$
  SELECT private.set_my_discovery_location($1, $2);
$function$;

CREATE OR REPLACE FUNCTION public.clear_my_discovery_location()
RETURNS void LANGUAGE sql SECURITY INVOKER SET search_path TO ''
AS $function$
  SELECT private.clear_my_discovery_location();
$function$;

CREATE OR REPLACE FUNCTION public.discover_nearby_profiles(p_radius_meters integer DEFAULT 25000, p_limit integer DEFAULT 40)
RETURNS TABLE(id uuid, username text, display_name text, bio text, is_discoverable boolean, created_at timestamptz, updated_at timestamptz, distance_label text)
LANGUAGE sql SECURITY INVOKER SET search_path TO ''
AS $function$
  SELECT * FROM private.discover_nearby_profiles($1, $2);
$function$;

REVOKE ALL ON FUNCTION private.set_my_discovery_location(double precision, double precision) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION private.clear_my_discovery_location() FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION private.discover_nearby_profiles(integer, integer) FROM PUBLIC, anon, authenticated;
GRANT USAGE ON SCHEMA private TO authenticated;
GRANT EXECUTE ON FUNCTION private.set_my_discovery_location(double precision, double precision) TO authenticated;
GRANT EXECUTE ON FUNCTION private.clear_my_discovery_location() TO authenticated;
GRANT EXECUTE ON FUNCTION private.discover_nearby_profiles(integer, integer) TO authenticated;

REVOKE ALL ON FUNCTION public.set_my_discovery_location(double precision, double precision) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.clear_my_discovery_location() FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.discover_nearby_profiles(integer, integer) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.set_my_discovery_location(double precision, double precision) TO authenticated;
GRANT EXECUTE ON FUNCTION public.clear_my_discovery_location() TO authenticated;
GRANT EXECUTE ON FUNCTION public.discover_nearby_profiles(integer, integer) TO authenticated;

COMMIT;
