# Release Signing Setup (One-Time Configuration)

Memo's `.github/workflows/release.yml` builds signed universal APKs on every push to `main` and publishes them to GitHub Releases along with `update-metadata.json` so the in-app updater can verify and install updates seamlessly.

Every production release must be signed with the **same persistent keystore** so Android allows in-place updates while preserving user data.

## 1. Generate a Release Keystore (Locally, Once)

```bash
keytool -genkeypair -v \
  -keystore memo-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias memo_release
```

Store `memo-release.jks` safely offline (never commit it to Git).

## 2. Base64-Encode the Keystore

Linux / macOS:
```bash
base64 -w 0 memo-release.jks > keystore.b64.txt
```
macOS (`-b 0`):
```bash
base64 -b 0 -i memo-release.jks > keystore.b64.txt
```

## 3. Add GitHub Repository Secrets

In your GitHub repository: **Settings → Secrets and variables → Actions → New repository secret**:

| Secret Name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Contents of `keystore.b64.txt` |
| `RELEASE_KEYSTORE_PASSWORD` | Password used for the `.jks` keystore |
| `RELEASE_KEY_ALIAS` | `memo_release` (or your chosen alias) |
| `RELEASE_KEY_PASSWORD` | Password for the key alias |

Delete `keystore.b64.txt` after adding the secret.

## Behavior When Secrets Are Missing

If any of the four secrets above are absent, `.github/workflows/release.yml` will:
1. Run unit tests and Android Lint.
2. Build a clearly labelled development artifact (`memo-v<version>-dev-debug.apk`) uploaded to the workflow run.
3. **Skip** publishing a production GitHub Release so incompatible debug-signed APKs are never distributed as production updates.
