-- Razorpay Test Mode Payment Tracking + Updated Atomic Booking RPC
-- Run once in Supabase Dashboard -> SQL Editor.

-- 1. Add payment tracking columns to bookings
ALTER TABLE public.bookings
  ADD COLUMN IF NOT EXISTS payment_id TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS payment_status TEXT NOT NULL DEFAULT 'paid',
  ADD COLUMN IF NOT EXISTS payment_provider TEXT NOT NULL DEFAULT 'razorpay_test';

CREATE INDEX IF NOT EXISTS idx_bookings_payment_id
  ON public.bookings (payment_id)
  WHERE payment_id IS NOT NULL AND payment_id <> '';

-- 2. Replace 3-arg create_booking_atomic cleanly so PostgREST has a single signature
DROP FUNCTION IF EXISTS public.create_booking_atomic(UUID, DATE, INTEGER);
DROP FUNCTION IF EXISTS public.create_booking_atomic(UUID, DATE, INTEGER, TEXT, TEXT);

CREATE OR REPLACE FUNCTION public.create_booking_atomic(
  p_experience_id UUID,
  p_booking_date DATE,
  p_guest_count INTEGER,
  p_payment_id TEXT DEFAULT NULL,
  p_payment_status TEXT DEFAULT 'paid'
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
  v_payment_id TEXT := COALESCE(NULLIF(BTRIM(p_payment_id), ''), '');
  v_payment_status TEXT := COALESCE(NULLIF(BTRIM(p_payment_status), ''), 'paid');
  v_payment_provider TEXT;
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
  v_payment_provider := CASE WHEN v_payment_id <> '' THEN 'razorpay_test' ELSE 'direct' END;

  INSERT INTO public.bookings (
    experience_id,
    user_id,
    booking_date,
    guest_count,
    total_price,
    status,
    payment_id,
    payment_status,
    payment_provider
  )
  VALUES (
    p_experience_id,
    v_user_id,
    p_booking_date,
    p_guest_count,
    v_total_price,
    'confirmed',
    v_payment_id,
    v_payment_status,
    v_payment_provider
  )
  RETURNING * INTO v_booking;

  RETURN v_booking;
END;
$$;

REVOKE ALL ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER, TEXT, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER, TEXT, TEXT) TO authenticated;
