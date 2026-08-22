# FosterFlow Android

> Find the right foster home faster—without exposing private home locations.

FosterFlow is a native Android hackathon prototype for rescue coordinators and foster volunteers. It demonstrates one offline-friendly workflow: create a foster profile, track location-aware capacity, rank compatible homes, and record a coordinator-approved placement.

## Demo in 30 seconds

1. Launch the app. If you are not already in the demo coordinator workspace, tap **Sign out** if needed, then tap **Enter demo workspace**.
2. Before a repeat demo, tap **Reset demo data** on the dashboard to restore the baseline.
3. Open **Pets** and choose an unplaced dog.
4. Tap **Find a foster match**.
5. Review the ranked homes and the plain-language reasons behind each score.
6. Confirm a placement and watch the pet status, home capacity, and dashboard totals update.

Demo credentials:

```text
demo@fosterflow.org
demo1234
```

All records in the seed database are fictional. Account creation persists user-entered name, email, ZIP code, and household preferences in unencrypted local SQLite, so use test information only.

## What works

- Foster-volunteer account creation plus a seeded rescue-coordinator demo login
- Password-based local sign-in using salted PBKDF2 hashes
- SQLite database for accounts, foster homes, approximate locations, pets, and placements
- Foster profile onboarding with capacity, service area, preferences, household constraints, and transport
- Seeded rescue-pet and foster-home records for an instant offline demo
- Approximate service-area map with no street-address collection or display
- Explainable matching based on safety constraints, distance, capacity, care skills, and transport
- Transactional placement workflow that updates pet status and home capacity together
- Add-pet, pause-home, complete-placement, filtering, and placement-history flows
- Pure Kotlin matcher unit tests

## Why this fits Dogathon

The event brief calls out foster recruitment, onboarding, matching, engagement, retention, reliable active-home counts, and the need to replace staff's manual patchwork. FosterFlow focuses on one reliable loop:

```text
Foster signs up → rescue finds a safe match → staff confirms → records and capacity update
```

That loop is intentionally small enough to demo live while still showing real technical execution.

## Matching model

Unsafe or impossible homes are excluded first:

- Home is paused or full
- Pet size is not accepted
- Special medical care is unsupported
- Pet is incompatible with resident dogs, cats, or children

Remaining homes receive an explainable score from 0–100 using household fit, care fit, Haversine distance, remaining capacity, and transport. Matching is a recommendation; rescue staff always make the final decision.

## Architecture

- Kotlin
- Single-activity Jetpack Compose + Material 3 UI
- `AndroidViewModel` with immutable UI snapshots and serialized mutations
- Repository boundary for background data operations
- Android SQLite with foreign keys and transactional placements
- SharedPreferences for the local demo session
- Pure Kotlin matching engine

```text
app/src/main/java/org/dogathon/fosterflow/
├── data/       SQLite, password hashing, repository
├── domain/     models and explainable MatchEngine
└── ui/         auth, dashboard, pets, homes/map, matches, placements
```

See [architecture.md](docs/architecture.md) and [privacy.md](docs/privacy.md) for design notes.

## Build and run

Open the project in Android Studio, let Gradle sync, and run the `app` configuration on an Android 8.0+ device or emulator.

Command line:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK will be written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The project uses `compileSdk 35`, Java 17 bytecode, AGP 8.7.3, Kotlin 2.0.21, and a pinned Compose BOM for reproducible hackathon builds.

## Privacy and safety

Foster-home locations are sensitive personal data. Seed records are fictional, and new profiles collect no street address; they display a city, masked ZIP code, approximate marker, and distance. User-created demo accounts still persist personal fields in an unencrypted on-device SQLite database. Use test data only. A production version must add server-side organization isolation, authorization, consent, deletion, audit logs, and encrypted storage before accepting real volunteer or animal records.

## Verification

- `testDebugUnitTest`: passing
- `assembleDebug`: passing; 9.2 MB debug APK
- `lintDebug`: passing with zero errors
- Minimum Android version: Android 8.0 / API 26
- No emulator or physical device was connected in the build environment, so a device smoke test and screenshots remain the next pre-demo step.

## Roadmap

- Firebase Authentication and organization-scoped Cloud Firestore rules
- Coordinator invitation and foster verification
- Placement requests and foster acceptance
- Push notifications and wellbeing check-ins
- Approved PetPoint synchronization with freshness indicators
- Multi-rescue tenancy and audit exports
- Secure action agent for follow-ups and scheduling

## License

MIT — see [LICENSE](LICENSE).
