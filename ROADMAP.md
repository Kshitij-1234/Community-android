# 🧭 Community Android — Living Product & Engineering Roadmap

Single source of truth for the **Community Android** app (`Kotlin + Jetpack Compose`).
This repo **reuses the Supabase PostgreSQL + Auth backend** from `../community-app` without modifying the web repo.

> 🔄 **Living Document Rule:** Whenever a milestone item is implemented and verified, move/check it off under **Section 1 (Implemented)** and log the change in **Section 4 (Progress Log)** with the date.

---

## 🏗️ Architecture & Backend Reuse Contract

- **Client Stack:** Kotlin, Jetpack Compose (Material 3), Coroutines/Flow, `supabase-kt`, Hilt/DI (TBD), Room (if Offline Wallet is selected).
- **Android SDK:** `compileSdk` / `targetSdk` 36 (`build-tools` 36.0.0 present at `/home/kshitij/Android/Sdk`; `android-37.0` platform installed).
- **Shared Supabase Tables (already live in `../community-app`):**
  - `experiences` (id, title, category, location, host_name, host_id, price, image_url, description, rating, reviews_count)
  - `bookings` (id, experience_id, user_id, booking_date, guest_count, total_price, status, created_at, updated_at)
  - `reviews` (id, experience_id, user_id, user_name, rating, comment, created_at, updated_at)
  - `host_follows` (follower_id, host_id, created_at)
- **Key Architectural Shift (Web → Android):**
  - `../community-app` keeps validation/commission math in Next.js Server Actions (`app/**/actions.ts`).
  - Android calls **Supabase Postgres RPC functions + RLS directly** so business logic (10% commission, self-booking guard, capacity lock) is enforced atomically in PostgreSQL.

---

## 1. Implemented Features

- [x] **Separate Repository Initialized** (`/home/kshitij/community-android`) with isolated files, Git history, `.gitignore`, and living `ROADMAP.md`.
- [x] **Shared Supabase Config Linked** (`local.properties` wired to `../community-app/.env.local` keys without committing secrets).

---

## 2. Active & Upcoming Milestones

### Milestone 0 — Build & Toolchain Readiness
- [ ] Install JDK 17/21 (`java`/`javac` currently missing from `PATH`) and generate Gradle wrapper (`./gradlew`).
- [ ] Verify clean debug build (`./gradlew assembleDebug`) against `/home/kshitij/Android/Sdk`.
- [ ] Lock UI design tokens (theme colors, typography, navigation pattern) before writing Compose UI screens.

### Milestone 1 — Backend Decoupling (Supabase RPCs)
- [ ] Add `create_booking_atomic(...)` Postgres RPC (10% commission calculation, future-date check, host self-booking block).
- [ ] Add `toggle_follow_host(...)` and `submit_review(...)` RPCs or verify direct RLS-protected table calls from `supabase-kt`.

### Milestone 2 — Core Mobile Parity (Auth, Explore, Detail, Booking)
- [ ] Supabase Auth (Sign In, Sign Up, encrypted session persistence).
- [ ] Experience Explorer (live catalog, category chips, search).
- [ ] Experience Detail, Host Profile, Follow toggle, Reviews, and Booking flow.
- [ ] Traveler & Host Dashboard (My Bookings + My Hosted Experiences).

### Milestone 3 — Standout 3rd-Year Non-CRUD Pillars *(Pick 2–3 to Lock Scope)*
- [ ] **Option A — Offline-First QR Ticket Wallet:** Room DB local cache + signed/verifiable QR pass that works without network on treks/camps, plus background WorkManager sync.
- [ ] **Option B — PostGIS Nearby Map + GPS/QR Host Check-In:** Geospatial `"within X km"` discovery, map pins, and host-side QR + geofence attendance verification.
- [ ] **Option C — Real-Time Chat + Push Alerts:** Traveler↔Host messaging via Supabase Realtime WebSockets + FCM notifications for bookings and followed hosts.
- [ ] **Option D — Concurrency-Safe Capacity Locking:** Per-date slot limits with `SELECT ... FOR UPDATE` inside Postgres RPC to prevent double-booking races.
- [ ] **Option E — Smart Discovery / Ranking:** `pgvector` semantic search or multi-factor ranking (distance + rating + user history).

---

## 3. Out of Scope for Now
- Modifying or refactoring `../community-app` (kept frozen as the existing web reference).
- Production payment gateway payout splits (use test/simulated checkout state machine until core pillars are verified).

---

## 4. Progress Log

- **2026-12-11:** Created `/home/kshitij/community-android` repo skeleton, `.gitignore`, `README.md`, Gradle configuration, and living `ROADMAP.md` linked to the existing Supabase backend.
