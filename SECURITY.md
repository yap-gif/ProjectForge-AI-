# ProjectForge AI — Security Policy & Configuration

This security model outlines how user data, files, and external APIs are managed within ProjectForge AI.

---

## 1. Local Sandbox Data Model

ProjectForge AI is offline-first by default:
- All project descriptions, challenges, resolutions, and AI-generated markdown documents are persisted directly inside the device's private SQLite sandbox using the **Room database engine**.
- **Data Transmission with Gemini**: When the Gemini generative features are enabled, selected project fields (specifically project name, description, problem solved, features, tech stack, challenges, bug fixes, test notes, version, and portfolio notes) are transmitted directly to the external Gemini API for processing. No telemetry or analytics are sent.
- **Access Control**: The live active Room database file is **not encrypted** on disk. It is located inside the secure internal storage directory `/data/data/com.aistudio.projectforge.pfai/databases/`, which relies on Android's native user-space runtime isolation to prevent reading by other applications without root privileges.

---

## 2. API Key Storage & In-Memory Secrets Management

When utilizing the **Gemini AI Generator**, the API secret is resolved under standard Android runtime isolation rules:
- **Zero Hardcoding**: No API keys are hardcoded in the source code or binary assets.
- **BuildConfig Integration**: API keys are resolved via `BuildConfig` configuration. Note that while `BuildConfig` separates secrets from version control, it does **not** prevent API key extraction fromcompiled APKs, as decompiling tools can easily retrieve values from classes.
- **In-Memory Retention**: Decrypted keys and passwords are loaded dynamically and reside in volatile JVM memory during the active process lifecycle. Due to JVM garbage collection behaviors, immediate memory erasure is not guaranteed.

---

## 3. Strict File Sharing via Android FileProvider

When users export their portfolio projects, release packages, or backup files, they are shared safely with external viewers:
- **No Public Storage Abuse**: The app does not request global `WRITE_EXTERNAL_STORAGE` or `READ_EXTERNAL_STORAGE` permissions.
- **Isolated Cache**: Files are compiled into the secure application-specific cache directory.
- **FileProvider Sharing**: Shares files using ephemeral content URIs (`content://`) via the configured `<provider>` element in the `AndroidManifest.xml`. This limits external apps to reading only the explicitly selected ZIP package or backup file.

---

## 4. Secure Backup & Encryption Model

ProjectForge AI provides local backup capabilities with password-based encryption and integrity checks:

### Password Handling Policy
- **Zero-Storage Principle**: User-supplied backup passwords are **never** stored, written to disk, cached, or recorded in backup file metadata.
- **In-Memory Only**: Passwords reside temporarily in volatile JVM memory during key derivation and decryption.

### Hardened Encryption Approach
- **Key Derivation**: Employs `PBKDF2WithHmacSHA256` for password hashing, using a cryptographically secure random salt and a hardened **250,000 iteration count** to derive a 256-bit AES key. It fully supports backward compatibility to restore older **10,000-iteration** legacy backups seamlessly.
- **Authenticated Encryption**: Uses `AES/GCM/NoPadding` (AES-GCM authenticated encryption) with a unique, randomized 12-byte initialization vector (IV) and 128-bit authentication tag per backup to verify cryptographic integrity of the ciphertext. No historical replay protection tracking exists.
- **Metadata Transparency**: The backup wrapper stores essential cryptographic parameters (algorithm name, iteration count, salt, IV, key length, and GCM tag length) so that restoration can occur reliably without guessing.

### Cryptographic Integrity Validation
- **SHA-256 Integrity Verification**: An integrity digest manifest contains a SHA-256 digest of the backup payload. This manifest is not mathematically signed using public-key cryptography.
- **Dry-Run Validation**: Before any data is restored to the active local Room database, the app performs a secure dry-run validation. This includes checking cryptographic authenticity, decrypting entirely in volatile JVM memory (no temporary storage files are written), and running comprehensive database structural validity checks.

### Critical Limitation: Forgotten Passwords
- **No Password Recovery**: Because ProjectForge AI does not use an online authentication server or cloud recovery service, **forgotten passwords cannot be recovered**. If a user loses their backup password, the backup file remains cryptographically inaccessible, and its contents cannot be restored.

---

## 5. Privacy, Disclosure, and Network Consent

ProjectForge AI incorporates strict user consent controls for remote features:
- **Versioned Privacy Disclosure**: Before any remote network transmission to the Gemini API is allowed, users must view and explicitly accept a detailed Data Transmission Disclosure screen.
- **Revocable Consent**: Users can review current disclosures or fully revoke and reset consent status at any time in the Settings screen.
- **Explicit Force Offline Switch**: A dedicated "Force Local Offline Generation" setting enables users with configured API keys to deliberately restrict the app to local mock templates, guaranteeing zero network calls.

---