# Community Android

Native **Kotlin + Jetpack Compose** Android client for the **Community** local experiences marketplace.

- **Shared Backend:** Reuses the existing Supabase PostgreSQL + Auth project from `../community-app` (`experiences`, `bookings`, `reviews`, `host_follows`).
- **Source of Truth:** See [ROADMAP.md](./ROADMAP.md) for current status, shared schema contract, and active milestones.

## Setup

1. Install **JDK 17** (or JDK 21) and ensure `java -version` works in your shell.
2. Copy `local.properties.example` to `local.properties` (already populated if generated from `../community-app/.env.local`) and verify:
   - `sdk.dir=/home/kshitij/Android/Sdk`
   - `SUPABASE_URL=...`
   - `SUPABASE_PUBLISHABLE_KEY=...`
3. Open `/home/kshitij/community-android` in Android Studio or run `./gradlew assembleDebug` once Gradle wrapper / JDK is ready.
