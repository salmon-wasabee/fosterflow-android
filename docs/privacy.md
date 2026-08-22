# Privacy and safety notes

Foster addresses identify private homes and must never become a public shelter map.

FosterFlow's seed database uses fictional records, and the hackathon build:

- Stores profiles locally on one device in unencrypted SQLite
- Collects a service-area city and ZIP rather than a street address
- Masks ZIP codes in coordinator lists
- Draws approximate service-area markers
- Requires a human confirmation for every placement
- Labels matching as a recommendation, not a welfare decision

Before real-world use, add explicit location consent, server-side organization isolation, least-privilege roles, encryption in transit and at rest, account/data deletion, retention limits, breach response, audit logging, foster verification, and a rescue-approved animal-safety review.

The signup form can persist a name, email, ZIP code, and household preferences. Use test information only. Do not enter real volunteer identities, precise home locations, animal medical records, or PetPoint exports in this prototype.
