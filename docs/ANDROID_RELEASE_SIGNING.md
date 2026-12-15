# SAMAVOD — Stable Release Signing

## تصحيح حالي — 2026-12-15 (بوابة التوقيع)
- ثغرة موثقة: غياب سر توقيع واحد قد يبني APK غير موقع ويُرفع كـ«Signed release» دون فشل، وبلا تحقق بصمة شهادة. إصلاحها (فشل عند غياب أي سر + `apksigner verify` + بصمة متوقعة) مهمة مرحلة 3 قبل أي إصدار.
- Debug APK يوقّع تلقائيًا بمفتاح debug للاختبار فقط؛ مفتاح Release الرسمي أسرار GitHub Actions عند المالك ولا يُشارك.
---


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


## حالة بناء الإصدار — 2026-12-06

آخر CI موثق على `main` بعد دمج PR #42 هو [run 47635986601](https://github.com/SACM871/SAMASSVOD/actions/runs/47635986601)، وحالة Unit Tests وDebug APK وSigned Release APK ورفع Artifacts هي success. هذا يثبت اكتمال مسار البناء الموقّع في CI لهذا commit، ولا يعني أن APK ثُبّت أو اختُبر على هاتف المستخدم.

- Commit: `478118531b49736d48ce1e8db9b2a565b6848c2e`.
- Signed Release artifact: [ZIP 15982121242](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15982121242/zip).
- Debug artifact: [ZIP 15982475111](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15982475111/zip).
- استخدم Artifact الخاص بالـ Signed Release APK من صفحة الـ workflow، وتحقق من شهادة التوقيع قبل التثبيت.
- لا تحذف النسخة المثبتة ولا تمسح بياناتها لمعالجة اختلاف شهادة التوقيع. لا يمكن استنتاج المفتاح الأصلي من APK.
- لا تنشر التطبيق على متجر أو توزّع APK على جمهور دون طلب صريح.


## تحقق CI بعد دمج PR #44 — 2026-12-06

- دمج PR #44: commit `428a87eea3f4b45fbbd87738fb5a9dc332bf0518`.
- CI PR #44: [47641482693](https://github.com/SACM871/SAMASSVOD/actions/runs/47641482693) — success؛ Unit Tests وAndroid Lint وDebug APK. Signed Release job skipped في مسار PR.
- لم تتغير إعدادات التوقيع أو الشهادة في PR #44. نجاح CI لا يثبت تثبيت APK أو الترقية فوق نسخة الهاتف.


## Signed Release بعد PR #44

CI على main بعد الدمج [47641945758](https://github.com/SACM871/SAMASSVOD/actions/runs/47641945758) — success؛ تم تجهيز ورفع Signed Release APK.

- Commit: `428a87eea3f4b45fbbd87738fb5a9dc332bf0518`.
- Release artifact ZIP: [15984825402](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984825402/zip) — 2,551,106 bytes.
- Debug artifact ZIP: [15984567111](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984567111/zip) — 3,593,859 bytes.
- Unit Tests: 113 ناجحة، وLint success مع 88 Warning.
- نجاح CI يثبت بناء APK الموقّع في GitHub Actions فقط؛ لا يثبت تثبيته أو تحديث نسخة الهاتف أو مطابقة شهادة توقيعها.
