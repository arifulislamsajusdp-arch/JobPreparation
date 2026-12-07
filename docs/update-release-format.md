# NetViva Pro GitHub Release Update Format

This document specifies the required release metadata contract, APK packaging requirements, and security trust assumptions used by NetViva Pro's in-app GitHub Releases updater.

---

## 1. Public Release Endpoint

The app queries the public GitHub Releases API without requiring a Personal Access Token:

```text
GET https://api.github.com/repos/<OWNER>/<REPO>/releases/latest
```

- Drafts and prereleases are ignored by both the endpoint and client validation.
- All release API calls, metadata downloads, and APK downloads enforce **HTTPS** and restrict redirects strictly to trusted GitHub domains (`api.github.com`, `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`, `github-releases.githubusercontent.com`).

---

## 2. Structured Release Metadata (`release-metadata.json`)

Every publishable stable release must provide machine-readable metadata in **one** of two forms:

1. **Primary (Recommended)**: Attached release asset named exactly `release-metadata.json`.
2. **Fallback**: Machine-readable JSON block embedded in the GitHub release description (`body`):
   - Inside `<!-- NETVIVA_RELEASE_METADATA { ... } -->`, or
   - Inside a fenced ```` ```json ```` block containing `"versionCode"` and `"sha256"`.

### Required JSON Schema

```json
{
  "applicationId": "com.aistudio.netviva.qrxkmp",
  "versionName": "1.1.0",
  "versionCode": 2,
  "apkAssetName": "NetViva-Pro-Release.apk",
  "sha256": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
  "fileSizeBytes": 18432010
}
```

### Validation Rules

- `versionName` *(required)*: Non-blank display version matching the built APK's `versionName`.
- `versionCode` *(required)*: Positive integer matching the built APK's `versionCode`. Updates are offered **only** when `remote.versionCode > installed.versionCode` (downgrades and equal versions are never offered).
- `apkAssetName` *(required)*: Exact `.apk` filename attached to the GitHub Release (no path traversal characters).
- `sha256` *(required)*: 64-character lowercase/uppercase hex SHA-256 digest (optional `sha256:` prefix accepted during parsing). Missing, malformed, or mismatched digests cause immediate rejection before installation.
- `applicationId` *(optional but recommended)*: If supplied, must strictly equal `com.aistudio.netviva.qrxkmp`.
- `fileSizeBytes` *(optional)*: When present (or provided by GitHub Asset `size`), the downloaded byte count must match exactly.

---

## 3. APK Build & Signing Compatibility

For Android to install an update cleanly over an existing NetViva Pro installation without deleting user data:

1. **Same `applicationId`**: `com.aistudio.netviva.qrxkmp`
2. **Higher `versionCode`**: Bump `versionCode` and `versionName` in `app/build.gradle.kts` before tagging a release.
3. **Compatible Signing Certificate**: Every update APK must be signed with the exact same signing key as the installed build (`release` keystore via CI secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`, or consistent `debug.keystore` decoded from `debug.keystore.base64`).
4. **Universal APK**: The project produces a universal APK without ABI or density splits (`./gradlew assembleRelease`), ensuring a single `.apk` asset works across all supported devices (`minSdk = 24`, `targetSdk = 36`).

---

## 4. Trust Assumptions & Security Model

- **Transport & Host Security**: Downloads enforce HTTPS and validate every redirect hop against trusted GitHub hosts.
- **File Integrity Verification**: The downloader streams bytes to app-specific cache storage (`cacheDir/apk_updates/`), checks exact byte length when known, computes a SHA-256 digest over the downloaded file, and compares it in constant time against the trusted `sha256` field before calling Android's `PackageInstaller` via `FileProvider`.
- **Trust Boundary Limitation**: Because `release-metadata.json` and the APK asset are hosted in the same public GitHub repository, **the SHA-256 checksum protects against accidental network corruption, incomplete downloads, and CDN/proxy tampering**, but does **not** independently protect against a compromised publisher GitHub account or repository. Protect the GitHub account with 2FA, branch protection, and dedicated release signing secrets.
