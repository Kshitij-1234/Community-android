-- ============================================================
-- Migration: Real-Time Traveler-Host Chat (Supabase Realtime)
-- Run this in your existing Supabase Dashboard > SQL Editor
-- ============================================================

-- 1. Create messages table
CREATE TABLE IF NOT EXISTS public.messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  experience_id UUID NOT NULL REFERENCES public.experiences(id) ON DELETE CASCADE,
  sender_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  receiver_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  sender_name TEXT NOT NULL,
  content TEXT NOT NULL CHECK (char_length(trim(content)) >= 1 AND char_length(content) <= 1000),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT messages_no_self_chat CHECK (sender_id <> receiver_id)
);

-- 2. Indexes for fast thread loading
CREATE INDEX IF NOT EXISTS idx_messages_experience_created
  ON public.messages(experience_id, created_at);

CREATE INDEX IF NOT EXISTS idx_messages_participants
  ON public.messages(sender_id, receiver_id, created_at);

-- 3. Enable Row Level Security (RLS)
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Participants can view their chat messages" ON public.messages;
DROP POLICY IF EXISTS "Authenticated users can send messages as themselves" ON public.messages;

CREATE POLICY "Participants can view their chat messages"
  ON public.messages
  FOR SELECT
  TO authenticated
  USING (
    (SELECT auth.uid()) = sender_id
    OR (SELECT auth.uid()) = receiver_id
  );

CREATE POLICY "Authenticated users can send messages as themselves"
  ON public.messages
  FOR INSERT
  TO authenticated
  WITH CHECK (
    (SELECT auth.uid()) = sender_id
    AND sender_id <> receiver_id
  );

-- 4. Grants
GRANT SELECT, INSERT ON TABLE public.messages TO authenticated;

-- 5. Enable Supabase Realtime replication on public.messages (idempotent)
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_publication_tables
    WHERE pubname = 'supabase_realtime'
      AND schemaname = 'public'
      AND tablename = 'messages'
  ) THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.messages;
  END IF;
END $$;
