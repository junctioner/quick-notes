# Stable Android signing baseline

The application ID is `com.junctioner.quicknotes`. All distributable APKs must use the same long-lived signing key so later versions can update existing installations.

## Signing policy

- Debug and release build types use the same `stable` signing configuration.
- Local builds read `android/keystore.properties`.
- GitHub Actions reads repository Actions secrets and writes the keystore only to the runner's temporary directory.
- The keystore and properties file must never be committed.
- If stable signing is absent, APK assembly is blocked rather than silently using Android's ephemeral debug key.

## Local setup

Place the private keystore at `android/quick-notes-signing.jks`, then create `android/keystore.properties`:

```properties
storeFile=quick-notes-signing.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=quicknotes
keyPassword=YOUR_KEY_PASSWORD
```

Build from the `android` directory:

```powershell
gradle :app:assembleDebug
gradle :app:assembleRelease
```

## GitHub Actions setup

In `junctioner/quick-notes`, open **Settings → Secrets and variables → Actions** and add these repository secrets:

| Secret name | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of the JKS file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | `quicknotes` |
| `ANDROID_KEY_PASSWORD` | Key password |

After all four secrets exist, pushes to `main` and manual workflow runs build and publish the signed debug APK artifact. Pull requests still run unit tests; builds from forks may not have access to repository secrets.

## Device migration

The first installation signed by this key cannot update an older installation signed with a different key. Uninstall the old app once, then install the new signed APK. This removes the old app's local data. Every subsequent build signed with this same key can be installed with:

```powershell
adb install -r app-debug.apk
```

## Key custody

Back up the JKS file and its passwords in at least two secure locations. Never regenerate or replace this key for routine app versions. If it is lost, Android will not allow a new differently-signed APK to update installations signed with this key.
