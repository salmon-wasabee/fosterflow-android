# FosterFlow Android

> Find the right foster home faster—without exposing private home locations.

FosterFlow is a native Android hackathon prototype for rescue coordinators and foster volunteers. It demonstrates one same-device, offline-friendly workflow: maintain foster profiles, review pet photos and care documents, coordinate through messages, find location-aware matches, and record a coordinator-approved placement.

## Demo accounts

The sign-in screen also has one-tap buttons for both roles.

| Role | Email | Password |
|---|---|---|
| Shelter coordinator | `demo@fosterflow.org` | `demo1234` |
| Foster home | `foster@fosterflow.org` | `foster1234` |

All seed records, five pet photos, three medical PDFs, people, phone numbers, messages, and locations are fictional demo content. User-created data is stored in unencrypted local SQLite, so use test information only.

## What works

- Foster signup and local password sign-in using salted PBKDF2 hashes
- Editable foster profile: display name, phone, preferred contact, bio, experience, emergency availability, capacity, dog sizes, medical-care ability, household details, and transport
- Five generated fictional pet photos and detailed pet profiles
- Three bundled fictional medical PDFs for Milo, Luna, and Pepper
- Role-aware medical access: coordinators can review records; fosters can review records only for a pet actively placed in their own home
- Google Maps Compose with approximate city/ZIP-area pins, capacity states, pan, and zoom
- Built-in coverage preview when no Google Maps API key is configured
- Local coordinator↔foster conversation threads, replies, timestamps, unread states, and navigation badges
- Optional privacy-conscious Android notifications that hide names, pet details, and message text
- SQLite storage for accounts, foster homes, pets, medical metadata, messages, placements, and approximate locations
- Explainable matching based on hard safety constraints, distance, capacity, care skills, and transport
- Transactional placements that update pet status and home capacity together
- Add-pet, pause-home, complete-placement, filtering, history, and reset-demo flows
- Local JVM tests for matching, active-care compatibility, and access policy

## Fast demo

1. Enter as the **shelter coordinator** and tap **Reset demo data**.
2. Open **Pets → Milo** to show his generated photo and fictional intake PDF.
3. Open **Homes → Map** to show Google Maps or the no-key coverage preview.
4. Return to Milo, run **Find a foster match**, and place him with Jamie's home.
5. Open **Messages**, enable private alerts if desired, read the seeded thread, and send a placement update.
6. Sign out and enter as the **foster home**. Show the unread reply, edit **Profile**, then open **My care → Milo** to demonstrate active-placement medical access.

See [demo-script.md](docs/demo-script.md) for a timed version.

## Why this fits Dogathon

The event brief calls out foster recruitment, onboarding, matching, engagement, retention, reliable active-home counts, and the need to replace staff's manual patchwork. FosterFlow focuses on one coherent loop:

```text
Foster signs up → rescue reviews care context → both coordinate → rescue finds a safe match
→ staff confirms → records and capacity update → active foster receives the care handoff
```

The loop remains small enough to demo live while showing real Android, data, mapping, document, messaging, notification, and access-control work.

## Matching model

Unsafe or impossible homes are excluded first:

- Home is paused or full
- Pet size is not accepted
- Special medical care is unsupported
- Pet is incompatible with resident dogs, cats, or children

Remaining homes receive an explainable score from 0–100 using household fit, care fit, Haversine distance, remaining capacity, and transport. Matching is a recommendation; rescue staff always make the final decision.

## Architecture

- Kotlin, single-activity Jetpack Compose, and Material 3
- Google Maps Compose for interactive map tiles when configured
- `AndroidViewModel` with immutable UI state and serialized mutations
- Repository boundary for role checks and background data operations
- Android SQLite with foreign keys, a v1→v2 migration, and transactional writes
- Bundled fictional JPEG/PDF assets opened through Android resources and a scoped `FileProvider`
- Private on-device notification channel with an Android 13+ permission flow
- SharedPreferences for the local demo session
- Pure Kotlin matching engine

```text
app/src/main/java/org/dogathon/fosterflow/
├── data/           SQLite, password hashing, repository, access checks
├── domain/         models and explainable MatchEngine
├── notifications/  local privacy-conscious message alerts
└── ui/             auth, pets, documents, map, messages, profile, matching, placements

app/src/main/
├── assets/medical/       three fictional sample PDFs
└── res/drawable-nodpi/   five generated fictional pet photos
```

See [architecture.md](docs/architecture.md) and [privacy.md](docs/privacy.md) for design notes.

## Google Maps setup

The app is fully demoable without a key: **Homes → Map** shows a built-in coverage preview. To enable real Google map tiles:

1. Enable **Maps SDK for Android** in a Google Cloud project.
2. Create an Android-restricted API key. Restrict it to package `org.dogathon.fosterflow` and the SHA-1 certificate fingerprints used for your debug/release builds; also restrict the key to Maps SDK for Android.
3. Add the key to the project-root `local.properties`, which is gitignored:

```properties
MAPS_API_KEY=YOUR_ANDROID_RESTRICTED_KEY
```

Do not commit the key. Android map keys are embedded in built apps, so Google Cloud application/API restrictions—not secrecy in the APK—are the important production safeguard. The app never enables Google's My Location layer and requests no device-location permission; pins use fictional approximate service-area coordinates.

## Build and run

Open the project in Android Studio, let Gradle sync, and run the `app` configuration on an Android 8.0+ device or emulator.

Command line:

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Its size changes as bundled assets and dependencies change. Inspect the current artifact instead of relying on a README value:

```bash
ls -lh app/build/outputs/apk/debug/app-debug.apk
```

The project uses `compileSdk 35`, Java 17 bytecode, AGP 8.7.3, Kotlin 2.0.21, a pinned Compose BOM, and Maps Compose 6.4.1.

### Regenerate the fictional PDFs

The PDFs are intentionally written twice: `app/src/main/assets/medical` is packaged into the app, while `output/pdf` provides easy-to-review copies. To regenerate both sets:

```bash
python3 -m pip install -r tools/requirements.txt
python3 tools/generate_sample_medical_pdfs.py
```

## Privacy and safety

Seed data and bundled assets are fictional. New profiles collect a city and ZIP rather than a street address; the UI masks ZIP codes and displays only approximate service-area pins. Medical documents are gated by role and active placement, and notification previews deliberately omit care and identity details.

Those UI/repository checks do not turn this prototype into a secure multi-user system. Profiles, phone numbers, messages, placements, and user-created demo records remain in an unencrypted on-device database. Use test data only. See [privacy.md](docs/privacy.md) before demonstrating the app.

## Current limitations

- One local device and one SQLite database; separate phones do not synchronize
- Messaging is a same-device workflow, not internet chat
- Notifications report locally observed unread messages; there is no Firebase Cloud Messaging or background push delivery
- No cloud backend, organization tenancy, server-side authorization, audit log, email verification, password recovery, or coordinator invitation
- Bundled sample photos/PDFs only; no camera, upload, document editing, or real veterinary integration
- Google map tiles require a restricted API key and internet connection; the fallback remains available offline
- Local database and session storage are not encrypted
- Debug APK only; no production signing or Play Store release
- A physical-device smoke test should verify Google Maps, the Android 13 notification prompt, and the installed PDF viewer before judging

## Roadmap

- Organization-scoped cloud data and server-enforced roles
- Remote messaging with Firebase Cloud Messaging and wellbeing check-ins
- Foster acceptance/decline requests and coordinator invitations
- Secure photo/document upload with consent, retention, and audit history
- Approved PetPoint synchronization with freshness indicators
- Multi-rescue tenancy, analytics, and exports

## License

MIT — see [LICENSE](LICENSE).
