# Play Store readiness: Smart Local Waste & Recycling

## Current build (0.6.0 / version code 6)

- Native Java Android app, target SDK 36, minimum API 23.
- Five areas: Overview, Lookup, Schedule, Drop-offs and Reports.
- Lookup includes a bundled, on-device general image labeler. It displays labels/confidence and only maps a limited set of recognizable words to draft waste categories; users must confirm the material. It is not a waste-trained AI model.
- Reports can include an optional compressed image and optional foreground GPS coordinates. Reports save locally and sync best-effort to the demonstration Spring Boot API.
- Pickup requests save locally, post to the API if reachable, and can refresh status. Staff status updates require a backend-only admin token; never embed the staff token in the public app.
- Location permission is optional. Nearby search sends coordinates to public OpenStreetMap services. Notifications are requested when users opt into a reminder.
- The project debug-signed APK is for testing and sideloading. It is not the Play Store release artifact.

## Before presenting to stakeholders

1. Explain that workbook-derived disposal rules and five Jaipur listings remain unverified. The Ward 12 van schedule is a sample example.
2. Ask the relevant authority to validate each category instruction, accepted item, centre address, contact, hours and collection timetable.
3. Demonstrate photo labeling with common items and unclear/piled waste; show that uncertain labels need manual confirmation.
4. Demonstrate location permission allow/deny and GPS reporting consent. Avoid showing participant personal details.
5. Demonstrate that the current backend is a local development service and that data remains on-device if it is unreachable.

## Before Play Store publication

1. Replace all sample/unverified data with sourced, dated, locally approved information and add a corrections contact.
2. Train/evaluate a waste-specific image model on an appropriate, consented dataset if the project will claim material-level recognition. Document accuracy and uncertainty. Do not present generic labels as reliable waste classification.
3. Deploy an HTTPS API with authentication, role-based staff access, rate limits, abuse controls, request deletion, database migrations, backups, audit records and a retention policy. Secure photo uploads and GPS data.
4. Publish a privacy policy covering account/contact, precise or approximate location, photos, reports, backend hosting, maps/geocoding, retention and deletion. Complete Play Console Data safety, content rating and target-audience declarations accurately.
5. Review OpenStreetMap tile/service terms and usage limits; keep required attribution visible and plan a suitable provider for production volume.
6. Use a protected release/upload key and produce a signed Android App Bundle (`.aab`). Do not publish the debug APK or expose the project debug key as a production credential.
7. Provide store assets, support contact, accessibility review, device-size checks, offline/slow-network behavior, permission-denied checks, internal track testing and current policy review.
8. A parent/guardian should handle developer account agreements if the student is under the relevant age or contract requirements.
