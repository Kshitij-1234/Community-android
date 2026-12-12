-- ============================================================
-- Migration: Android RPC Functions for Community App
-- Run this in your Supabase SQL Editor (Dashboard > SQL Editor)
-- Follows Supabase SECURITY INVOKER + strict auth.uid() rules
-- ============================================================

-- 1. Atomic Booking Creation (10% platform commission + guards)
CREATE OR REPLACE FUNCTION public.create_booking_atomic(
  p_experience_id UUID,
  p_booking_date DATE,
  p_guest_count INTEGER
)
RETURNS public.bookings
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
  v_experience RECORD;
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

  SELECT id, host_id, price_per_person
  INTO v_experience
  FROM public.experiences
  WHERE id = p_experience_id;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Experience not found.';
  END IF;

  IF v_experience.host_id = v_user_id THEN
    RAISE EXCEPTION 'Hosts cannot book their own experiences.';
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

-- 2. Atomic Booking Cancellation
CREATE OR REPLACE FUNCTION public.cancel_booking_atomic(
  p_booking_id UUID
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
BEGIN
  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required to cancel a booking.';
  END IF;

  UPDATE public.bookings
  SET
    status = 'cancelled',
    updated_at = now()
  WHERE id = p_booking_id
    AND user_id = v_user_id
    AND status <> 'cancelled';

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Booking not found or already cancelled.';
  END IF;

  RETURN TRUE;
END;
$$;

-- 3. Atomic Review Upsert (triggers existing rating recalculation on public.reviews)
CREATE OR REPLACE FUNCTION public.submit_review_atomic(
  p_experience_id UUID,
  p_rating SMALLINT,
  p_comment TEXT,
  p_user_name TEXT DEFAULT NULL
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
  v_host_id UUID;
  v_trimmed_comment TEXT := TRIM(COALESCE(p_comment, ''));
  v_display_name TEXT := COALESCE(NULLIF(TRIM(p_user_name), ''), 'Explorer');
BEGIN
  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required to submit a review.';
  END IF;

  IF p_rating IS NULL OR p_rating < 1 OR p_rating > 5 THEN
    RAISE EXCEPTION 'Rating must be between 1 and 5.';
  END IF;

  IF LENGTH(v_trimmed_comment) < 5 THEN
    RAISE EXCEPTION 'Review comment must be at least 5 characters.';
  END IF;

  SELECT host_id INTO v_host_id
  FROM public.experiences
  WHERE id = p_experience_id;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Experience not found.';
  END IF;

  IF v_host_id = v_user_id THEN
    RAISE EXCEPTION 'Hosts cannot review their own experiences.';
  END IF;

  INSERT INTO public.reviews (
    experience_id,
    user_id,
    user_name,
    rating,
    comment,
    updated_at
  )
  VALUES (
    p_experience_id,
    v_user_id,
    v_display_name,
    p_rating,
    v_trimmed_comment,
    now()
  )
  ON CONFLICT (experience_id, user_id) DO UPDATE
  SET
    user_name = EXCLUDED.user_name,
    rating = EXCLUDED.rating,
    comment = EXCLUDED.comment,
    updated_at = now();

  RETURN TRUE;
END;
$$;

-- 4. Atomic Host Follow / Unfollow Toggle
CREATE OR REPLACE FUNCTION public.toggle_follow_host(
  p_host_id UUID
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
  v_user_id UUID := (SELECT auth.uid());
  v_exists BOOLEAN;
BEGIN
  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required to follow hosts.';
  END IF;

  IF p_host_id IS NULL OR p_host_id = v_user_id THEN
    RAISE EXCEPTION 'You cannot follow yourself.';
  END IF;

  SELECT EXISTS (
    SELECT 1
    FROM public.host_follows
    WHERE follower_id = v_user_id
      AND host_id = p_host_id
  ) INTO v_exists;

  IF v_exists THEN
    DELETE FROM public.host_follows
    WHERE follower_id = v_user_id
      AND host_id = p_host_id;
    RETURN FALSE;
  ELSE
    INSERT INTO public.host_follows (follower_id, host_id)
    VALUES (v_user_id, p_host_id);
    RETURN TRUE;
  END IF;
END;
$$;

-- 5. Restrict execution to authenticated users only
REVOKE ALL ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.create_booking_atomic(UUID, DATE, INTEGER) TO authenticated;

REVOKE ALL ON FUNCTION public.cancel_booking_atomic(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.cancel_booking_atomic(UUID) TO authenticated;

REVOKE ALL ON FUNCTION public.submit_review_atomic(UUID, SMALLINT, TEXT, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.submit_review_atomic(UUID, SMALLINT, TEXT, TEXT) TO authenticated;

REVOKE ALL ON FUNCTION public.toggle_follow_host(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.toggle_follow_host(UUID) TO authenticated;
