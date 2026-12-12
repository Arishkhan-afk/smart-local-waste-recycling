# Smart Local Waste & Recycling

Native Android major-project prototype for searching waste guidance, checking sample collection schedules, locating drop-off centres, submitting community reports and tracking pickup requests.

> **Data quality:** the attached stakeholder workbook is a starter draft. Its 50 disposal entries are unverified, its five Jaipur-area drop-off entries are marked unverified, and its Ward 12 van schedule is an example. The app labels these accordingly. Confirm all rules, locations, contacts and timings with local authorities before public use. Participant-level survey responses and phone numbers from interviews are not shipped as research records.

## Project at a glance

- **Android frontend:** Java, Android SDK API 36, min API 23, native Android views, SharedPreferences for local reports and requests.
- **On-device photo labeling:** Google ML Kit bundled Image Labeling model (`com.google.mlkit:image-labeling:17.0.9`). Photos used for lookup classification stay on device. The general-purpose model suggests labels/categories and is not a waste-specific trained model.
- **Backend:** Java 17, Spring Boot 3.5, Spring Web, Bean Validation, Spring Data JPA.
- **Database:** H2 file database by default; optional MySQL profile/configuration.
- **Map:** OpenStreetMap tiles and public Overpass facility search; location permission is runtime/optional. Coverage and availability vary.
- **API address in Android emulator build:** `http://10.0.2.2:8080` (the emulator host loopback alias).

## Features in 0.6.0

1. Search and filter a 50-item English/Hindi stakeholder starter guide by waste category.
2. Choose/capture an image for on-device general image labels, confidence percentages, and a conservative category suggestion. If it cannot map confidently, the user is asked to choose/search manually.
3. Review illustrative weekly schedules and enable local reminder notifications.
4. View an OpenStreetMap map, locate nearby community-listed facilities, navigate, and call through the dialer. Stakeholder-provided Jaipur facilities are shown separately and marked **UNVERIFIED**.
5. Submit a local community report with an optional photo and optional GPS coordinates; syncs best-effort to the project API. The app stores the image inline for this prototype (compressed and bounded).
6. Create a pickup request, store it locally, sync to the backend when reachable, and refresh server status. Status updates are restricted to an optional backend admin token; the public demo backend does not enable that token by default.

## Run Android app

1. Install Android Studio, Android SDK Platform 36, and JDK 17.
2. Open `android-app/` in Android Studio and allow Gradle sync (Google Maven and Maven Central access are needed to retrieve dependencies).
3. Run the `app` configuration on an Android 6.0+ phone or emulator.
4. Or from `android-app/` run `gradlew.bat assembleDebug` on Windows / `./gradlew assembleDebug` on macOS/Linux.
5. Install the generated `app/build/outputs/apk/debug/app-debug.apk`.

The ready-to-install debug APK is in `release/Smart-Local-Waste-and-Recycling-v0.6.0.apk`. It is signed with this project's development key and can update installations signed with the same key. Android may display a sideload/security warning. Do not publish a debug-signed APK to Google Play.

### Connect a physical phone to a backend on the development computer

The packaged APK targets the Android emulator. For a phone, build with the host's reachable LAN address, for example set `BACKEND_BASE_URL` in `android-app/app/build.gradle` to `http://192.168.x.x:8080`, rebuild, and allow the phone and computer to communicate on the local network. For a production deployment use HTTPS, a stable hosted API, authentication, abuse protection and a published privacy/retention policy.

## Run backend

Requirements: JDK 17 and Maven 3.9+.

```powershell
cd backend
mvn spring-boot:run
```

The default H2 database is created under `backend/data/` and is not committed. Check `http://localhost:8080/api/health`.

For MySQL, create the schema in `database/schema.sql`, then run with environment variables:

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/smart_local_waste_recycling'
$env:DB_USER='your_user'
$env:DB_PASSWORD='your_password'
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

To enable staff status changes, configure a long random `APP_ADMIN_TOKEN` and expose it as Spring property `app.admin-token` (for example `--app.admin-token="$env:APP_ADMIN_TOKEN"`). Never commit the token. Without it, the status update endpoint returns service unavailable.

## REST API

| Method | Route | Use |
|---|---|---|
| GET | `/api/health` | Check service |
| GET | `/api/wards` | Example wards |
| GET | `/api/items?q=&category=` | Search/filter API starter catalogue |
| GET | `/api/schedules?wardId=ward-14` | Illustrative timetable |
| GET | `/api/dropoffs` | Illustrative sample centres |
| GET | `/api/reports?ward=...` | Reports by ward; photo bytes are not returned |
| POST | `/api/reports` | Submit report, optional coordinates and bounded base64 photo |
| POST | `/api/reports/{id}/upvote` | Add a support vote |
| POST | `/api/pickups` | Create a pickup request; starts `Pending` |
| GET | `/api/pickups/{id}` | Read request status |
| PATCH | `/api/pickups/{id}/status` | Staff status change (`Pending`, `In Progress`, `Completed`); requires `X-Admin-Token` and configured `app.admin-token` |

The API currently supports the report and pickup routes; the items, ward, schedule and drop-off routes return demo fixtures. It is a student-project backend, not a production municipal service. It has no user login, operator dashboard, photo moderation, delete workflow or rate limiting.

## Repository layout

```text
android-app/       Native Java Android client, Gradle wrapper, app assets and UI
backend/           Spring Boot REST API and JPA entities
  src/main/java/   Controllers, report/pickup models and repository
  src/main/resources/ H2 default and MySQL configuration
database/          MySQL reference schema
docs/              Project foundation, screen blueprints and execution roadmap
release/           Ready-to-install debug APK
```

## Data and privacy notes

- `android-app/app/src/main/assets/items.json` has the 50 workbook starter items. Every item remains unverified and includes a caution note.
- `stakeholder_dropoffs.json` contains five business listings, coordinates and business contact numbers from the workbook. They are displayed only as unverified and users are asked to call first.
- Raw resident survey rows and personally identifying interview entries are intentionally excluded from app assets and the source repository.
- Location is requested at runtime and may be declined. Nearby search sends coordinates to OpenStreetMap's public Overpass service; map tiles are served by OpenStreetMap contributors.
- Reports with photo/location are sensitive data. The sample backend has no authentication or operational controls and should remain local/demo only until those protections and consent/retention practices exist.

## Build and validation record

- Android debug build: `0.6.0` / version code `6`.
- APK compiled, signed with the project debug key, installed over the earlier signed app on the Pixel 8 AVD, launched, and reported no AndroidRuntime fatal exception during startup check.
- Emulator SDK repair and configuration are specific to the development PC and are not needed to build this repository elsewhere.

## Play Store preparation

See [PLAY_STORE_READINESS.md](PLAY_STORE_READINESS.md). Before public release, replace all unverified/sample content, add a real service connection and backend security, settle privacy/retention, build a release AAB with a protected upload key, and complete current Play Console disclosures. For a student under platform/account contract age, a parent/guardian should handle developer-account agreements.

## Academic project materials

The `docs/` directory contains the requirements/architecture foundation, screen blueprint and execution roadmap. Add the student/team and guide details, citations, validated local research, screenshots and observed test results required by your department before submitting the report. Do not present draft stakeholder data or general-purpose object labels as verified outcomes.

## License

Add the license required by your institution/team before publishing the repository. Third-party components retain their own licenses; see `THIRD_PARTY_NOTICES.md`.
