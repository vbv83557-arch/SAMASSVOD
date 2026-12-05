# SAMAVOD — Stable Release Signing

This repository accepts a persistent Android release keystore through GitHub Actions secrets. The keystore and passwords must never be committed to Git.

## Important: existing installation

A newly generated keystore is a new signing identity. It cannot update an already-installed SAMAVOD APK signed with the previous debug certificate. Do not uninstall the current app until you have exported and independently verified a Full Backup. SAMAVOD backups intentionally exclude OpenList access tokens; after a clean install, sign in again and enter the token into the app's secure storage.

The old signing key cannot be reconstructed from an APK certificate. If you later recover the original keystore and passwords, use that instead of generating a new one.

## 1. Generate one permanent keystore

On a trusted computer with JDK `keytool` installed, run:

```bash
keytool -genkeypair -v \
  -keystore samavod-release.jks \
  -alias samavod-release \
  -keyalg RSA -keysize 4096 -validity 10000
```

Choose strong, unique passwords when prompted. Store the keystore and passwords in at least two secure places you control. Loss of this file means future updates signed with this identity become impossible.

Do not upload the keystore to the repository, an issue, a chat, or a public artifact.

## 2. Convert the keystore to Base64

Linux:
```bash
base64 -w 0 samavod-release.jks
```

macOS:
```bash
base64 < samavod-release.jks | tr -d '\\n'
```

Copy the resulting Base64 string locally. Do not paste it into source files.

## 3. Add four repository Actions secrets

Open the repository on GitHub, then **Settings → Secrets and variables → Actions → New repository secret**. Add:

| Secret name | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 output from step 2 |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | `samavod-release` |
| `ANDROID_KEY_PASSWORD` | Password for the alias |

Never send these values in chat or commit them to Git.

## 4. Build and verify

After all four secrets exist, run the Android CI workflow. It continues to build the debug APK and tests; it additionally creates a signed Release APK artifact named `samavod-release-<commit>`.

Before distributing or installing the Release APK, verify:
- Package ID remains `com.samavod.vod`.
- The signing certificate SHA-256 is the expected persistent certificate.
- The APK is signed and installable.
- A Full Backup has been exported and its checksum verified.

A successful CI build does not install the APK on your phone. Do not remove the old installation until the backup and the new signing identity have been verified.
