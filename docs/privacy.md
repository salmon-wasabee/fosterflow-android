# Privacy and safety notes

Foster addresses identify private homes, animal medical records are sensitive care data, and shelter conversations can contain personal information. FosterFlow is a fictional hackathon prototype—not a production record system.

## What the demo stores

- Accounts, salted password hashes, and a local session
- Foster display name, phone, contact preference, bio, experience, emergency availability, capacity, city/ZIP, and household/care preferences
- Pets, placements, approximate service-area coordinates, medical-record metadata, conversations, messages, and unread state
- Five generated fictional pet photos and three fictional sample medical PDFs bundled with the APK

User-entered fields and messages are stored in unencrypted SQLite on one device. SharedPreferences stores the local session. Use test information only; do not enter real volunteer identities, phone numbers, addresses, animal records, messages, or PetPoint exports.

## Access behavior

- Coordinators can review all local demo medical records and foster conversations.
- Fosters can access only the conversation attached to their own foster home.
- Fosters can open medical records only for pets with an active placement in their home.
- Fosters can edit only their own profile; placement actions remain coordinator-only.

These rules are enforced in the local repository and improve the demo's behavior, but anyone with sufficient access to the device or database could bypass them. They are not a substitute for server-side authorization.

## Location and Google Maps

- No street address is collected or displayed.
- Coordinator lists mask ZIP codes.
- Pins use fictional approximate city/ZIP-area coordinates.
- The app does not request device location or enable Google's My Location layer.
- Without a Maps key, a local coverage preview is used.
- With a key, Google Maps loads network tiles and is subject to Google's service terms; the rest of the demo data still remains local.

`MAPS_API_KEY` belongs in gitignored `local.properties`, but Android keys are present in compiled apps. Restrict the key in Google Cloud to Maps SDK for Android, package `org.dogathon.fosterflow`, and the required signing-certificate SHA-1 fingerprints.

## Documents, messages, and alerts

The bundled PDFs are clearly labeled fictional and are opened through a scoped `FileProvider` grant. An installed PDF viewer receives temporary read access to the selected cached sample. Do not use these documents for veterinary decisions.

Messages are local same-device demo records; there is no internet delivery, end-to-end encryption, or cloud history. Optional notifications are triggered only for locally observed unread messages. Their lock-screen content is private and generic—no foster name, pet name, medical detail, or message preview. Android 13+ asks for `POST_NOTIFICATIONS` only when the user enables alerts, and alerts can be disabled in system settings.

## Before real-world use

Add explicit location and communication consent, organization-scoped server authorization, encryption in transit and at rest, secure media storage, account/data deletion, retention limits, key rotation, breach response, audit logging, foster verification, notification controls, and a rescue-approved animal-safety review. A production map should also document its third-party data flow and use only the minimum location precision required.
