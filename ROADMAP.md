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
- [x] **Architecture & Design Tokens Locked:**
  - Palette matches website (`#faf8f5` / `#234c36` light, `#0e120f` / `#34d399` dark + 3-way System/Light/Dark toggle).
  - Bottom Navigation Bar: `Explore`, `Bookings`, `Host`, `Profile`.
  - Backend logic decoupled via `SECURITY INVOKER` Supabase Postgres RPCs.
- [x] **Milestone 0 Complete — Build & APK Verified:**
  - JDK 17 (`17.0.21.1`) + Gradle `8.11.1` wrapper (`./gradlew`) + `compileSdk = 36` verified.
  - `./gradlew assembleDebug` succeeded (`app/build/outputs/apk/debug/app-debug.apk`).
- [x] **Supabase RPC Migration Authored** (`supabase/migrations/20261211_android_rpcs.sql` — `create_booking_atomic`, `cancel_booking_atomic`, `submit_review_atomic`, `toggle_follow_host`).
- [x] **Milestone 2 Screens & Data Layer Built & Compiled:**
  - `SupabaseClientProvider`, `CommunityRepository`, `Models`, `ThemePreferences`, `CommunityTheme` (exact website light/dark colors + 3-way switcher).
  - `ExploreScreen` (live catalog, instant search, 8 category chips), `AuthScreen` (email/password + calm existing-account switch + deep-link auto-login), `ExperienceDetailScreen` (booking widget + 10% fee + reviews + follow), `HostProfileScreen`, `CreateExperienceScreen`, `BookingsDashboardScreen`, `ProfileScreen`.
- [x] **Milestone 3A — Offline-First QR Ticket Wallet + Host Check-In Scanner:**
  - Room SQLite local cache (`CommunityDatabase`, `OfflineTicketEntity`, `OfflineTicketDao`) with automatic offline fallback banner in `BookingsDashboardScreen`.
  - On-device ZXing QR Ticket Pass (`community-checkin:<bookingId>:<6-digit-code>`) + 6-digit backup code.
  - Host Check-In dialog (`HostCheckInDialog`) with Google Play Services Code Scanner (`GmsBarcodeScanning`) and manual 6-digit verification calling `check_in_booking_atomic` (`20261216_qr_checkin.sql`).
- [x] **Milestone 3D — Concurrency-Safe Capacity Locking:**
  - Per-date `max_guests` limit on `experiences` + `SELECT ... FOR UPDATE` row-level locking inside `create_booking_atomic` (`20261216_capacity_locking.sql`).
  - Live `get_remaining_spots` badge + guest stepper clamping + sold-out guard in `ExperienceDetailScreen` and `Max Spots Per Day` input in `CreateExperienceScreen`.
- [x] **Milestone 3C — Real-Time Traveler–Host Chat (`Supabase Realtime`):**
  - `messages` table with participant RLS + `supabase_realtime` publication (`20261216_realtime_chat.sql`).
  - `ChatScreen` live WebSocket stream (`postgresChangeFlow`), `Message Host` button on `ExperienceDetailScreen`, and `Inbox` tab in `BookingsDashboardScreen`.
- [x] **UI Polish, SVG Icons, Glassmorphism & SFX:**
  - Custom Lucide-matched SVG Vector Drawables (`res/drawable/ic_*.xml`) for brand & 8 categories.
  - `GlassSurface`, `GlassPhotoPill`, frosted Bottom Navigation Bar, animated `ExperienceShimmerCard` skeletons, edge-to-edge hero headers, and live cover previews.
  - Synthesized `AudioTrack` click pop + ascending booking/check-in chime + haptic feedback (`UiFeedbackController`) with toggle in `ProfileScreen`.

---

## 2. Active & Upcoming Milestones

### Milestone 0 — Build & Toolchain Readiness
- [x] Install JDK 17 (`17.0.21.1`) and generate Gradle wrapper (`./gradlew`).
- [x] Verify clean debug build (`./gradlew assembleDebug`) against `/home/kshitij/Android/Sdk`.

### Milestone 1 — Backend Decoupling (Supabase RPCs)
- [x] Author `create_booking_atomic`, `cancel_booking_atomic`, `submit_review_atomic`, and `toggle_follow_host` SQL migration.
- [x] Execute `supabase/migrations/20261211_android_rpcs.sql` in Supabase Dashboard SQL Editor.

### Milestone 2 — Core Mobile Parity (Auth, Explore, Detail, Booking)
- [x] Compiled APK ready for Auth, Explore, Detail, Host Profile, Follow, Reviews, Bookings, Host Create, Dashboard, and 3-way Theme.
- [x] Runtime verification on Android device (`KRMZPJ6X65VG8PTW`) with all Milestone 1–3 SQL migrations executed in Supabase.

### Milestone 3 — Standout 3rd-Year Non-CRUD Pillars
- [x] **Option A — Offline-First QR Ticket Wallet + Host Check-In:** Room DB local cache + ZXing QR pass + 6-digit code + Google Code Scanner + `check_in_booking_atomic` RPC (live in Supabase).
- [ ] **Option B — PostGIS Nearby Map + GPS/QR Host Check-In:** Geospatial `"within X km"` discovery, map pins, and host-side QR + geofence attendance verification.
- [x] **Option C — Real-Time Traveler–Host Chat:** Live WebSocket messaging via `Supabase Realtime` (`messages` table, `ChatScreen`, `Message Host`, and `Inbox` tab — live in Supabase).
- [x] **Option D — Concurrency-Safe Capacity Locking:** Per-date slot limits (`max_guests`) with `SELECT ... FOR UPDATE` inside `create_booking_atomic` + live `get_remaining_spots` UI (live in Supabase).
- [ ] **Option E — Smart Discovery / Ranking:** `pgvector` semantic search or multi-factor ranking (distance + rating + user history).

---

## 3. Out of Scope for Now
- Modifying or refactoring `../community-app` (kept frozen as the existing web reference).
- Production payment gateway payout splits (use test/simulated checkout state machine until core pillars are verified).

---

## 4. Progress Log

- **2026-12-20 (20):** Integrated free **Razorpay Test Mode SDK** (`com.razorpay:checkout:1.6.41`): added `RazorpayPaymentBridge`, `MainActivity` `PaymentResultListener` + `Checkout.preload`, capacity pre-check + checkout launch in `ExperienceDetailScreen` (with safe demo-pay fallback when `RAZORPAY_KEY_ID` is unset), payment receipt badges in `BookingsDashboardScreen`, `RAZORPAY_KEY_ID` `BuildConfig` support, and `20261220_razorpay_payments.sql` (`payment_id`, `payment_status`, `payment_provider` columns + updated `create_booking_atomic`). **[Pending user later: add `RAZORPAY_KEY_ID=rzp_test_...` to `local.properties` and execute `20261220_razorpay_payments.sql` in Supabase SQL Editor.]**
- **2026-12-20 (19):** Cloned PlayMate APK's dark UI palette (`#0F1215` / `#1C2127` / `#252B32` / `#2ECC71` / `#E67E22`), brand emblem, Login/SignUp card with `"Show"`/`"Hide"` toggle, Home dashboard (`Welcome back`, `Our Services`, `Active Bookings` banner, `Featured Experiences` carousel + `See All`, `Popular Near You`), `Explore Experiences` search screen, and Material 3 5-tab `NavigationBar` (`Home`, `Explore`, `Chats`, `Host`, `Profile`).
- **2026-12-17 (18):** Bumped app version to `v0.2.0-beta.1` (`versionCode = 2`), rebuilt installable APK, and tagged GitHub release `v0.2.0-beta.1`.
- **2026-12-16 (17):** Added custom Golden-Hour Trail vector app logo (`ic_brand_logo.xml`) and adaptive Android launcher icon (`mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`), wired into `AndroidManifest.xml`, Home header, and Auth screen.
- **2026-12-16 (16):** Applied Golden-Hour Trail palette (`#FF6B35` → `#F59E0B` Sunset gradients + `#10B981` Emerald + Obsidian/Ivory), spring-bounce `GradientActionButton`s, interactive Host Story Highlight viewer, live scarcity/going counts, trip countdown badges (`Today!`/`In X days`), VIP Entry Pass header, and `ConfettiBurstOverlay` on booking & check-in.
- **2026-12-16 (15):** Redesigned navigation & Home feed after Instagram reference: Home feed (top `+`/brand/ticket bar + Host Stories rail + full-bleed FeedPostCards), dedicated Chats & Search tabs, Profile + Host tabs, 7 new SVG nav icons (`ic_nav_*.xml`), and floating frosted glass 5-icon pill dock with hover/press-hold name tooltips.
- **2026-12-16 (14):** Tuned entire UI for `360x800` (`9:20`) mobile portrait ratio: `16:10` / `16:9` `aspectRatio` photo cards, equal-width 4-tab pill switcher in Bookings, above-the-fold Explore header, readable `15sp` body scale, and scrollable Profile settings.
- **2026-12-16 (13):** Applied `frontend-design` pass (editorial hierarchy on Explore with featured lead card, open hairline sections on Detail & Profile, reserved glassmorphism for photo overlays & booking passbook, removed generic `•` chains & all-caps labels).
- **2026-12-16 (12):** Upgraded UI with Lucide-matched SVG Vector Drawables (`res/drawable/ic_*.xml`), `GlassSurface`/`GlassPhotoPill` glassmorphism, animated shimmer skeletons, full-bleed detail hero, booking card thumbnails, and synthesized `AudioTrack` click/chime SFX + haptics (`UiFeedbackController`).
- **2026-12-16 (11):** Executed `20261216_capacity_locking.sql` and `20261216_realtime_chat.sql` in Supabase Dashboard; all 3 Milestone 3 systems (Offline Room QR + Scanner, `FOR UPDATE` Capacity Locking, Realtime Chat) live.
- **2026-12-16 (10):** Implemented Milestone 3C (Real-Time Traveler–Host Chat via Supabase Realtime WebSockets, `messages` table + RLS, `ChatScreen`, `Message Host` button, and `Inbox` tab; `20261216_realtime_chat.sql`).
- **2026-12-16 (9):** Implemented Milestone 3D (Concurrency-Safe Capacity Locking: `max_guests`, `FOR UPDATE` in `create_booking_atomic`, `get_remaining_spots`, live spots badge + sold-out guard in UI; `20261216_capacity_locking.sql`).
- **2026-12-16 (8):** Verified `20261216_qr_checkin.sql` executed in Supabase Dashboard; Milestone 3A live end-to-end.
- **2026-12-16 (7):** Implemented Milestone 3A (Offline QR Ticket Wallet + 6-Digit Check-In Code + Host QR Scanner + Room SQLite cache + `20261216_qr_checkin.sql`), compiled (`BUILD SUCCESSFUL in 8m 58s`), and installed on `KRMZPJ6X65VG8PTW`.
- **2026-12-12 (6):** Removed Google OAuth button per user choice (Option B: instant Email/Password auth), keeping `community://auth-callback` deep-link auto-login and calm duplicate-account switching.
- **2026-12-12 (5):** Added Google OAuth (`Continue with Google`), `community://auth-callback` PKCE deep link (`AndroidManifest.xml` + `MainActivity.handleDeeplinks`), calm duplicate-account handling (`SignUpOutcome`), and verified `assembleDebug` (`53s`).
- **2026-12-11 (4):** Executed `20261211_android_rpcs.sql` in Supabase SQL Editor (Milestone 1 complete) and tuned `gradle.properties` (`org.gradle.daemon=false`, `-Xmx1280m`) to keep RAM low.
- **2026-12-11 (3):** Bootstrapped Gradle `8.11.1` wrapper (`./gradlew`), pinned `compileSdk = 36` / `supabase = 3.1.4` / `coil = 3.1.0`, fixed 2 Kotlin type mismatches, and verified `./gradlew assembleDebug` builds `app-debug.apk`.
- **2026-12-11 (2):** Wrote Supabase RPC migration (`20261211_android_rpcs.sql`), website-matched Compose theme + 3-way DataStore toggle, `CommunityRepository`, and all 7 Milestone 2 Android screens (`Explore`, `Auth`, `Detail` with booking + reviews, `HostProfile`, `CreateExperience`, `BookingsDashboard`, `Profile`). Pending JDK 17 install and SQL execution.
- **2026-12-11:** Created `/home/kshitij/community-android` repo skeleton, `.gitignore`, `README.md`, Gradle configuration, and living `ROADMAP.md` linked to the existing Supabase backend.
