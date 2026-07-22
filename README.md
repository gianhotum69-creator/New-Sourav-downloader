# SouravDownloader

This repository contains two Android apps built with Jetpack Compose + Firebase.

| App | Package | Description |
|---|---|---|
| `SouravMultiDownloader_UserApp` | `com.sourav.downloader` | User-facing video downloader |
| `SouravAdminPanel_AdminApp` | `com.sourav.downloader.admin` | Firebase admin panel |

## Stack

- **Language:** Kotlin 1.9.22
- **UI:** Jetpack Compose (BOM 2024.02.00)
- **Backend:** Firebase (Auth, Firestore, Storage, Analytics)
- **Build:** AGP 8.2.2 · Gradle 8.2 · JDK 17

---

## GitHub Actions — Automatic APK Builds

Two workflows are included under `.github/workflows/`:

| Workflow | Trigger | Output |
|---|---|---|
| `build-user-app.yml` | Push / PR to `main` or `master` | `user-app-debug-apk` artifact |
| `build-admin-app.yml` | Push / PR to `main` or `master` | `admin-app-debug-apk` artifact |

**Debug APKs** are built automatically on every push — no secrets needed.

**Release APKs** are built only when the four keystore secrets below are set in the repo.

### Setting up release signing (optional)

1. Generate a keystore (if you don't have one):
   ```bash
   keytool -genkey -v -keystore release.jks -alias mykey \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Base64-encode it:
   ```bash
   base64 release.jks > release.jks.b64
   ```
3. In **GitHub → Settings → Secrets and variables → Actions**, add:

   | Secret name | Value |
   |---|---|
   | `KEYSTORE_BASE64` | Contents of `release.jks.b64` |
   | `KEY_ALIAS` | Your key alias (e.g. `mykey`) |
   | `KEY_PASSWORD` | Key password |
   | `STORE_PASSWORD` | Keystore password |

### Downloading the APK

After a workflow run completes:
1. Go to **Actions** tab in your GitHub repo.
2. Click the latest run.
3. Scroll to **Artifacts** and download the APK zip.

---

## Local development

Requirements: **Android Studio Hedgehog+** or **JDK 17** + Android SDK.

```bash
# User App
cd SouravMultiDownloader_UserApp
./gradlew assembleDebug       # debug APK
./gradlew assembleRelease     # release APK (needs signing config)

# Admin App
cd SouravAdminPanel_AdminApp
./gradlew assembleDebug
./gradlew assembleRelease
```

---

## Firebase setup

Both apps already include a `google-services.json`.  
If you connect them to a **different Firebase project**, replace the file in each app's root folder with the new one from the Firebase console.
