# Architecture

FosterFlow is intentionally offline-first for a reliable hackathon demo. The UI observes an immutable `AppSnapshot`; `AppViewModel` performs actions through `FosterFlowRepository`; the repository moves database work to `Dispatchers.IO`; and `FosterFlowDatabase` owns SQLite transactions and constraints.

```text
Compose UI
    ↓ events / state
AppViewModel
    ↓ suspend actions
FosterFlowRepository
    ├── SQLite database
    ├── local session preferences
    └── MatchEngine (pure Kotlin)
```

## Data integrity

- Foreign keys connect placements to valid pets and foster homes.
- A partial unique index prevents two active placements for one pet.
- A placement transaction rechecks pet status, home status, and available capacity immediately before writing.
- The pet status and placement record update in the same transaction.

## Match engine

The match engine receives a pet, all homes, and active-placement counts. It performs hard exclusions before scoring remaining homes. It has no Android dependency and is covered by local JVM tests.

## Production migration

The current local database is a prototype, not a shared shelter system. A production version should retain the repository contract while adding an organization-scoped remote data source, conflict-aware offline cache, server-side placement transaction, role-based authorization, and an audit event stream.
