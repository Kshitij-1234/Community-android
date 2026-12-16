-- ============================================================
-- Migration: Offline QR + 6-Digit Check-In Code for Bookings
-- Run this in your existing Supabase Dashboard > SQL Editor
-- ============================================================

-- 1. Add unique 6-digit checkin_code and checked_in_at columns
ALTER TABLE public.bookings
  ADD COLUMN IF NOT EXISTS checkin_code TEXT
    DEFAULT lpad((floor(random() * 900000 + 100000))::int::text, 6, '0'),
  ADD COLUMN IF NOT EXISTS checked_in_at TIMESTAMPTZ;

-- Backfill any existing bookings that were created before checkin_code existed
UPDATE public.bookings
SET checkin_code = lpad((floor(random() * 900000 + 100000))::int::text, 6, '0')
WHERE checkin_code IS NULL;

ALTER TABLE public.bookings
  ALTER COLUMN checkin_code SET NOT NULL;

-- 2. Allow 'checked_in' in bookings.status check constraint safely
DO $$
DECLARE
  v_constraint_name TEXT;
BEGIN
  SELECT c.conname
  INTO v_constraint_name
  FROM pg_constraint c
  JOIN pg_class t ON c.conrelid = t.oid
  JOIN pg_namespace n ON t.relnamespace = n.oid
  WHERE n.nspname = 'public'
    AND t.relname = 'bookings'
    AND c.contype = 'c'
    AND pg_get_constraintdef(c.oid) LIKE '%status%';

  IF v_constraint_name IS NOT NULL THEN
    EXECUTE format('ALTER TABLE public.bookings DROP CONSTRAINT %I', v_constraint_name);
  END IF;
END $$;

ALTER TABLE public.bookings
  ADD CONSTRAINT bookings_status_check
  CHECK (status IN ('confirmed', 'cancelled', 'completed', 'checked_in'));

-- 3. Composite index for fast host check-in lookup
CREATE INDEX IF NOT EXISTS idx_bookings_experience_checkin_code
  ON public.bookings(experience_id, checkin_code);

-- 4. RLS policy allowing hosts to mark confirmed bookings on their own experiences as checked_in
DROP POLICY IF EXISTS "Hosts can check in bookings for their experiences" ON public.bookings;

CREATE POLICY "Hosts can check in bookings for their experiences"
  ON public.bookings
  FOR UPDATE
  TO authenticated
  USING (
    EXISTS (
      SELECT 1 FROM public.experiences e
      WHERE e.id = bookings.experience_id
        AND e.host_id = (SELECT auth.uid())
    )
  )
  WITH CHECK (
    status = 'checked_in'
    AND EXISTS (
      SELECT 1 FROM public.experiences e
      WHERE e.id = bookings.experience_id
        AND e.host_id = (SELECT auth.uid())
    )
  );

-- 5. Atomic Host Check-In RPC (verifies host ownership, matching 6-digit code, and confirmed status)
CREATE OR REPLACE FUNCTION public.check_in_booking_atomic(
  p_experience_id UUID,
  p_checkin_code TEXT,
  p_booking_id UUID DEFAULT NULL
)
RETURNS public.bookings
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
  v_host_id UUID;
  v_code TEXT := TRIM(COALESCE(p_checkin_code, ''));
  v_booking public.bookings;
BEGIN
  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required to check in guests.';
  END IF;

  IF LENGTH(v_code) <> 6 THEN
    RAISE EXCEPTION 'Enter a valid 6-digit check-in code.';
  END IF;

  SELECT host_id INTO v_host_id
  FROM public.experiences
  WHERE id = p_experience_id;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Experience not found.';
  END IF;

  IF v_host_id <> v_user_id THEN
    RAISE EXCEPTION 'Only the host of this experience can check in guests.';
  END IF;

  SELECT * INTO v_booking
  FROM public.bookings
  WHERE experience_id = p_experience_id
    AND checkin_code = v_code
    AND (p_booking_id IS NULL OR id = p_booking_id)
  ORDER BY created_at DESC
  LIMIT 1
  FOR UPDATE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'No booking matches code % for this experience.', v_code;
  END IF;

  IF v_booking.status = 'checked_in' THEN
    RAISE EXCEPTION 'Ticket % is already checked in.', v_code;
  END IF;

  IF v_booking.status <> 'confirmed' THEN
    RAISE EXCEPTION 'Only confirmed bookings can be checked in (status: %).', v_booking.status;
  END IF;

  UPDATE public.bookings
  SET
    status = 'checked_in',
    checked_in_at = now(),
    updated_at = now()
  WHERE id = v_booking.id
  RETURNING * INTO v_booking;

  RETURN v_booking;
END;
$$;

REVOKE ALL ON FUNCTION public.check_in_booking_atomic(UUID, TEXT, UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.check_in_booking_atomic(UUID, TEXT, UUID) TO authenticated;
