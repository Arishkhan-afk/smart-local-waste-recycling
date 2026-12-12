# GitHub Desktop publishing checklist

1. Open GitHub Desktop and choose **File → Add Local Repository…**.
2. Select this project directory (the folder containing this file).
3. Review the Changes tab. Do not stage `android-app/local.properties`, build/cache folders, `.env`, database files, keys, or participant-level survey records.
4. Commit the project source and documentation to `main`.
5. Choose **Publish repository** and select the visibility approved by the project owner.
6. Confirm repository name, owner account and visibility before publishing.
7. After it is created, copy the repository URL into the final project report.

The `.gitignore` excludes local Android/Gradle state, databases, environment files and keys. The intended v0.6.0 debug APK is included in `release/` for evaluation; keep debug APKs out of public production releases.
