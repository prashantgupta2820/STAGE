# Stage — Campus Artist Portfolio & Commissions

**Stage** is an Android app for university artists, musicians, dancers, and creators to showcase portfolios, share audio tracks, message clients, accept commissions, and get studio feedback via Gemini AI.

## How to Get the Installable Android APK via GitHub

Every time you push this project to GitHub (or run the workflow manually), GitHub Actions builds **`Stage-debug.apk`**.

### Option 1: Download from the Actions Tab
1. Open your repository on **GitHub**.
2. Click the **Actions** tab at the top.
3. Click the latest **Build Stage APK** run (or click **Run workflow**).
4. Scroll down to **Artifacts** and download **Stage-Android-APK** (`Stage-debug.apk`).

> **Enable Google Sign-In & Firebase in GitHub-built APKs:**  
> AI Studio omits `app/google-services.json` and `debug.keystore.base64` when pushing to GitHub. To enable Google Sign-In and Firestore in APKs built on GitHub, open your GitHub repository's **Settings → Secrets and variables → Actions → New repository secret** and add:
> - `GOOGLE_SERVICES_JSON`: paste the contents of `app/google-services.json` from AI Studio.
> - `DEBUG_KEYSTORE_BASE64` *(optional)*: paste the contents of `debug.keystore.base64` from AI Studio so the APK matches your registered SHA-1 signing certificate.

### Option 2: Share Publicly via GitHub Releases
1. In your GitHub repo, open **Releases → Draft a new release** and create a version tag starting with `v` (such as `v1.0.0`).
2. GitHub Actions automatically attaches `Stage-debug.apk` to that Release so anyone can download it directly.

## Build Locally with Android Studio
1. Open this folder in **Android Studio**.
2. Restore `debug.keystore` in the project root if `debug.keystore.base64` is present:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
3. Run `./gradlew :app:assembleDebug` or click **Run** in Android Studio.
