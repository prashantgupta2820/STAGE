# Stage — Campus Artist Portfolio & Commissions

**Stage** is an Android app for university artists, musicians, dancers, and creators to showcase portfolios, share audio tracks, message clients, accept commissions, and get studio feedback via Gemini AI.

## How to Get the Installable Android APK via GitHub

Every time you push this project to GitHub (or trigger the workflow manually), GitHub automatically builds a ready-to-install **`Stage-debug.apk`** signed with the Firebase-registered certificate so Google Sign-In works immediately.

### Option 1: Download from the Actions Tab (Automatic on every push)
1. Open your repository on **GitHub**.
2. Click the **Actions** tab at the top.
3. Click the latest **Build Stage APK** run (if it hasn't run yet, click **Run workflow**).
4. Scroll down to **Artifacts** and click **Stage-Android-APK** to download the zip containing `Stage-debug.apk`.
5. Transfer/open `Stage-debug.apk` on an Android phone and tap **Install**.

### Option 2: Share Publicly via GitHub Releases (No GitHub login needed for users)
1. In your GitHub repo, open **Releases → Draft a new release** (or create a tag like `v1.0.0`).
2. When you publish a version tag starting with `v` (for example `v1.0.0`), GitHub Actions automatically attaches `Stage-debug.apk` to that Release—or you can manually drag `Stage-debug.apk` onto the Release form.
3. Share your repository's **Releases** URL with anyone so they can tap and download `Stage-debug.apk` directly.

## Build Locally with Android Studio
1. Open this folder in **Android Studio**.
2. Restore the registered signing keystore in the project root before building if needed:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
3. Run `./gradlew :app:assembleDebug` or click **Run** in Android Studio.
