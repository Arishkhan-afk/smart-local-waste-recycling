# Android app setup

This is the native Android client for **Smart Local Waste & Recycling**.

1. Install Android Studio, including Android SDK Platform 36 and JDK 17.
2. Open this android-app folder in Android Studio.
3. Let Gradle sync, select an available virtual device, and press Run.

To build a standalone, installable debug APK, run `gradlew.bat assembleDebug` from this folder on Windows (or `./gradlew assembleDebug` on macOS/Linux). The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Use this build task for sharing; the IDE Run action may create a test-only package.

The app includes a 50-item English/Hindi stakeholder draft catalogue, photo-based general image labels using bundled Google ML Kit, sample pickup schedules, pickup request tracking, community reports with optional photos/GPS, custom vector illustrations, and an OpenStreetMap basemap. Image labels are suggestions from a general-purpose model, not a waste-trained classifier. Workbook-derived disposal rules and listed facilities are marked unverified.

The map asks for foreground location only after the user taps **Use my location**. The user's coordinates are sent to the OpenStreetMap Overpass service to search for nearby recycling points. Map tiles and place records are supplied by OpenStreetMap contributors; coverage is incomplete and users should verify a location before travelling. An internet connection is required for map tiles and nearby place search. The app does not save the location.

Report and pickup-request submission also try the Spring Boot API at `http://10.0.2.2:8080`, the standard emulator address for the host computer. Run `../backend` separately if you want synchronization. On a physical device, configure the API address in `app/build.gradle` to the computer's reachable LAN address. Production use needs HTTPS, authentication and data-retention controls.

The catalogue and pickup schedule remain sample data. They are not verified municipal instructions. See the repository root README for API details, build steps, privacy notes and GitHub publishing guidance.
