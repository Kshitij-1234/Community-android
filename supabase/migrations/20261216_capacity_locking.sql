-- ============================================================
-- Migration: Concurrency-Safe Capacity Locking (max_guests + FOR UPDATE)
-- Run this in your existing Supabase Dashboard > SQL Editor
-- ============================================================

-- 1. Add max_guests per experience date (default 10 keeps existing rows & web inserts working)
ALTER TABLE public.experiences
  ADD COLUMN IF NOT EXISTS max_guests INTEGER NOT NULL DEFAULT 10
  CHECK (max_guests >= 1 AND max_guests <= 50);

-- 2. Partial index for fast spot-count aggregation per experience & date
CREATE INDEX IF NOT EXISTS idx_bookings_active_spots
  ON public.bookings(experience_id, booking_date)
  WHERE status IN ('confirmed', 'checked_in');

-- 3. Public aggregate helper: returns ONLY remaining integer spots (exposes zero user data)
CREATE OR REPLACE FUNCTION public.get_remaining_spots(
  p_experience_id UUID,
  p_booking_date DATE
)
RETURNS INTEGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
  v_max_guests INTEGER;
  v_booked_guests INTEGER;
BEGIN
  SELECT max_guests INTO v_max_guests
  FROM public.experiences
  WHERE id = p_experience_id;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Experience not found.';
  END IF;

  SELECT COALESCE(SUM(guest_count), 0) INTO v_booked_guests
  FROM public.bookings
  WHERE experience_id = p_experience_id
    AND booking_date = p_booking_date
    AND status IN ('confirmed', 'checked_in');

  RETURN GREATEST(0, v_max_guests - v_booked_guests);
END;
$$;

REVOKE ALL ON FUNCTION public.get_remaining_spots(UUID, DATE) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.get_remaining_spots(UUID, DATE) TO anon, authenticated;

-- 4. Update create_booking_atomic with FOR UPDATE row lock to prevent race-condition overbooking
CREATE OR REPLACE FUNCTION public.create_booking_atomic(
  p_experience_id UUID,
  p_booking_date DATE,
  p_guest_count INTEGER
)
RETURNS public.bookings
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
  v_experience RECORD;
  v_booked_guests INTEGER;
  v_remaining_spots INTEGER;
  v_base_price NUMERIC(10, 2);
  v_platform_fee NUMERIC(10, 2);
  v_total_price NUMERIC(10, 2);
  v_booking public.bookings;
BEGIN
  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required to book an experience.';
  END IF;

  IF p_booking_date IS NULL OR p_booking_date < CURRENT_DATE THEN
    RAISE EXCEPTION 'Booking date cannot be in the past.';
  END IF;

  IF p_guest_count IS NULL OR p_guest_count < 1 OR p_guest_count > 20 THEN
    RAISE EXCEPTION 'Guest count must be between 1 and 20.';
  END IF;

  -- Row-level lock serializes concurrent bookings for the same experience
  SELECT id, host_id, price_per_person, max_guests
  INTO v_experience
  FROM public.experiences
  WHERE id = p_experience_id
  FOR UPDATE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Experience not found.';
  END IF;

  IF v_experience.host_id = v_user_id THEN
    RAISE EXCEPTION 'Hosts cannot book their own experiences.';
  END IF;

  SELECT COALESCE(SUM(guest_count), 0) INTO v_booked_guests
  FROM public.bookings
  WHERE experience_id = p_experience_id
    AND booking_date = p_booking_date
    AND status IN ('confirmed', 'checked_in');

  v_remaining_spots := GREATEST(0, v_experience.max_guests - v_booked_guests);

  IF p_guest_count > v_remaining_spots THEN
    IF v_remaining_spots = 0 THEN
      RAISE EXCEPTION 'Sold out for % (0 of % spots remaining).', p_booking_date, v_experience.max_guests;
    ELSE
      RAISE EXCEPTION 'Only % spot(s) left for % (requested %).', v_remaining_spots, p_booking_date, p_guest_count;
    END IF;
  END IF;

  v_base_price := v_experience.price_per_person * p_guest_count;
  v_platform_fee := ROUND(v_base_price * 0.10);
  v_total_price := v_base_price + v_platform_fee;

  INSERT INTO public.bookings (
    experience_id,
    user_id,
    booking_date,
    guest_count,
    total_price,
    status
  )
  VALUES (
    p_experience_id,
    v_user_id,
    p_booking_date,
    p_guest_count,
    v_total_price,
    'confirmed'
  )
  RETURNING * INTO v_booking;

  RETURN v_booking;
END;
$$;

REVOKE ALL ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER) TO authenticated;
