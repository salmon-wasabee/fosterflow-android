# Architecture

FosterFlow is intentionally local-first for a reliable hackathon demo. Compose observes `AppUiState`; `AppViewModel` serializes actions; `FosterFlowRepository` performs role checks and moves database work to `Dispatchers.IO`; and `FosterFlowDatabase` owns SQLite transactions, migrations, and constraints.

```text
Compose UI
├── pets + generated photos + fictional medical PDFs
├── foster profiles + explainable matching + placements
├── threaded messages + unread state
└── Google Maps Compose / no-key coverage preview
          ↓ events / immutable state
AppViewModel
          ↓ suspend actions
FosterFlowRepository
├── role and ownership checks
├── SQLite v2 database
├── SharedPreferences local session
└── MatchEngine (pure Kotlin)

Android platform services
├── NotificationManager + Android 13 permission flow
└── scoped FileProvider for read-only PDF handoff
```

## Local data model

SQLite stores accounts, foster homes, pets, placements, medical-record metadata, conversations, and messages. Schema version 2 adds profile customization, photo resource names, medical records, and communications with a non-destructive v1→v2 migration.

The five JPEGs live in `res/drawable-nodpi`; the three PDFs live in `assets/medical`. They are generated fictional demo assets, not user uploads or real animal records. Opening a PDF copies an allow-listed asset into app cache and grants an external PDF viewer temporary read access through `FileProvider`.

## Data integrity and access

- Foreign keys connect placements, medical records, threads, messages, pets, homes, and accounts.
- A partial unique index prevents two active placements for one pet.
- Placement writes recheck pet state, home status, compatibility, and capacity inside the transaction.
- Pet status and the placement record update together.
- Coordinators can access all demo conversations and medical records.
- A foster can access only conversations for their owned home.
- A foster can read a pet's medical records only while that pet has an active placement in their home.
- A foster can edit only their own profile; coordinator-only placement mutations remain separately gated.
- Opening a thread marks messages from the other account as read and updates the navigation badge.
- Profile changes are rechecked against active pets; a new compatibility conflict is preserved as a foster-authored review note in the placement thread for coordinator follow-up.

These checks protect normal app flows, but they are local repository checks—not server-enforced security.

## Mapping

`GoogleFosterMap` uses Maps Compose when `MAPS_API_KEY` is present. Pins represent fictional city/ZIP-area coordinates and distinguish available homes from paused/full homes. Device location, the My Location layer, street addresses, and location permissions are intentionally absent.

Without a key, the same screen renders a Compose coverage preview from the stored coordinates, so the demo still works offline. `local.properties` is gitignored; a real Maps key must also be restricted in Google Cloud to Maps SDK for Android, package `org.dogathon.fosterflow`, and the appropriate signing-certificate SHA-1 fingerprints.

## Messaging and notifications

Conversation/message rows provide a seeded coordinator↔foster thread, replies, ordering, and unread state. Both demo roles read and write the same local database, typically by signing out and switching accounts on one device.

Notifications are optional on-device signals for newly observed unread local messages. The app creates a private message channel and asks for `POST_NOTIFICATIONS` when required on Android 13+. Notification text intentionally excludes names, pet details, medical details, and message bodies. There is no remote transport, background synchronization, or push provider.

## Match engine

The match engine receives a pet, all homes, and active-placement counts. It performs hard exclusions before scoring remaining homes. It has no Android dependency and is covered by local JVM tests.

## Production migration

The current database is unencrypted and is not a shared shelter system. A production version should retain the repository/domain boundaries while adding an organization-scoped backend, server-enforced authorization, encrypted conflict-aware offline cache, secure media storage, remote messaging/push, server-side placement transactions, consent and deletion flows, and an audit event stream.
