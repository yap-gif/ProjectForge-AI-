# ProjectForge AI — Release Notes 🚀

## 🏷️ Version 2.5.0 (Accessibility & UI Quality Release)

We are proud to release **ProjectForge AI v2.5.0**. This release centers on accessibility compliance (ensuring proper touch targets), security verification, centralized validation & decryption, strict backup language setting checks, versioned user consent privacy gates, and complete localization into English, Chinese, and Bahasa Melayu.

### ⚙️ Completed Features & Polish

- **Activity Timeline Architecture**: Fully restructured the Activity Timeline using strongly-typed `ActivityEventType` event codes and `JSONObject` metadata. Removed untyped writing methods; production writes strictly use `logActivity(projectId, eventType, metadata)`. Legacy logs are restored inside Room database transactions. Workspace backup status is tracked exclusively via Backup Health, ensuring workspace operations are not attached to individual project timelines.
- **Accessibility Touch Target Enforcement**: All interactive icon buttons have touch containers of at least 48dp, keeping the inner icon strictly at 24dp for a beautiful and usable layout.
- **Centralized & Strict Cryptographic Validation**: Consolidates backup wrapper metadata validation and payload decryption in a single, robust service method.
- **Typed Backup Parsing Layer**: Replaced fragile JSON string heuristics with a robust intermediate map deserializer that checks explicit cryptographic fields (such as `algorithm` and `iv`) and reports precise, validated security exceptions before decryption.
- **Hardened PBKDF2 Iteration Defaults**: Set default iteration count for all new encrypted backups to **250,000 iterations** using `PBKDF2-HMAC-SHA256` for maximum brute-force resistance. Support for old **10,000-iteration** legacy backups is fully maintained.
- **Versioned Gemini Privacy Disclosure**: Integrated a strict consent gate requiring users to accept a multi-paragraph, localized disclosure screen before remote API calls. Consent is never bundled in portable backups.
- **Settings-Driven Consent Management**: Added a status card and actions in Settings to allow users to review active disclosures or completely revoke/reset consent at any time.
- **Force Offline Generation Switch**: Added a dedicated UI toggle to force local mock generation, allowing users with configured API keys to explicitly bypass network transmission.
- **Language Restored Normalization**: Implemented strict validation for app language and generated content language options during restore, gracefully falling back to safe defaults when encountering invalid inputs.
- **Full Localization (en, zh, ms)**: Unified all user-visible strings across English (`values`), Simplified Chinese (`values-zh-rCN`, stored language code: `zh`), and Bahasa Melayu (`values-ms`). Removed stale duplicate Chinese catalogs and ensured strict 1:1 key parity (473 keys) across all three catalogs.
- **Comprehensive Automated Testing**: Maintained a clean, local JVM test suite of 66 Robolectric/JUnit test methods (0 instrumented tests required), verifying in-memory typed write persistence, event mapping completeness, locale switching, and workspace backup/restore isolation.
- **Gradle Wrapper Integrity**: Rebuilt and validated the binary Gradle wrapper configuration to ensure secure and deterministic compilation environments.

---

## 🏷️ Version 2.2.0 (Secure Backup & Integrity Studio - Hardened)

We are proud to release **ProjectForge AI v2.2.0**. This release centers on security hardening, encryption iteration scaling, and comprehensive release polish to establish robust, password-based data portability.

---

## ⚙️ Completed Features & Hardening

- **PBKDF2 Iteration Hardening**: Scaled password-based key derivation from 10,000 to **250,000 iterations** using `PBKDF2-HMAC-SHA256` to secure derived keys against brute-force attempts.
- **Enhanced Encrypted Backup Format**: Added exhaustive metadata fields inside our encrypted wrapper to explicitly capture essential cryptographic parameters:
  - Algorithm Name (`AES/GCM/NoPadding`)
  - PBKDF2 Iteration Count
  - Salt
  - Initialization Vector (IV)
  - Key Length (256-bit)
  - GCM Tag Length (128-bit)
  - *No passwords or sensitive keys are written or stored.*
- **Backward Compatibility**: Implemented robust compatibility allowing the system to restore older backups (such as those using 10,000 iterations) by dynamically parsing the backup's iteration metadata rather than using hardcoded values.
- **Missing Metadata and Corruption Protection**: Added strict, fail-safe validations during restoration. If cryptographic metadata (like iteration count) is absent, or if the backup file is corrupted, the dry-run validation fails immediately with clear error feedback and absolutely zero impact on the active Room database.
- **Backup Health Card**: Fully polished the dashboard card reporting backup status, cryptographic algorithms, dynamic metadata verification, and local sharing status.
- **Robust Unit Testing Coverage**: Expanded `BackupRestoreUnitTest.kt` with assertions validating our 250,000 iteration default, backward compatibility handling, wrong password failure, tampered payload verification, and key derivation uniqueness.

---

## 🏷️ Version 1.4.0 (Portfolio Release)

We are proud to release **ProjectForge AI v1.4.0**. This update transitions the application into a highly stable, portfolio-ready product. It introduces clean demo capabilities, refined document generation styling, hardened security checks, and optimized native sharing structures.

---

## ⚙️ Completed Features
- **Demo Data Engine:** Added a standard **Load Demo** function on empty dashboards, immediately creating a pre-populated portfolio entry illustrating the technical details of ProjectForge AI.
- **Improved Markdown Generators:** Rewrote the GITHUB_README generator to enforce correct Markdown hierarchies with dedicated architecture, testing, and troubleshooting notes.
- **Improved Project Pack:** Configured tabular metadata layout representing the project's state, version, tech stack, and compiled content history with precise timestamps.
- **Error Resilient Sharing & Exports:** Added safe Exception/IOException checks on native sharing operations, reporting errors via persistent context alerts (Toasts/Snackbars) rather than throwing background exceptions.
- **Unified Visual Treatment:** Fully aligned all chips, lists, fields, and cards to follow consistent Material 3 styling wrapped in an eye-safe, sophisticated dark theme.

---

## 🔬 Technical Highlights
- **Decoupled Architecture:** Clean Separation of Concerns (SoC) using MVVM, Room Database caches, and an interface-based fallback system (`AiContentGenerator`).
- **Secure File Sharing:** Utilizes `<cache-path path="." />` and `${applicationId}.fileprovider` inside `AndroidManifest.xml` to dynamically grant temporary read permissions for exported files.
- **Zero Configuration Fallback:** Immediate network and credential check fallbacks ensure that mock generation triggers correctly without crashing the app.
- **Room Persistence Integrity:** Database schemas are structured cleanly, preserving database migration validity.

---

## 🔬 QA Checklist & Verification

Below is the verified checklist executed for this portfolio release:

| Area | Checklist Item | Status |
| :--- | :--- | :--- |
| **Data Persistence** | Creating, updating, searching, and deleting projects stores successfully in Room database. | **VERIFIED** |
| **Demo Data** | Load Demo button creates high-fidelity showcase projects & history records seamlessly. | **VERIFIED** |
| **AI Content** | Generation correctly falls back to Mock engine if API keys are absent. | **VERIFIED** |
| **Sharing Engine** | Dynamic FileProvider safely generates `.md` files and handles share intents without crash. | **VERIFIED** |
| **Error Handling** | Blank fields default gracefully in generation; empty databases display clear actions. | **VERIFIED** |
| **Theme Integrity** | Sophisticated Dark Theme is fully maintained; input text and text headings remain perfectly legible. | **VERIFIED** |
| **Compilation** | Clean Gradle build with zero compilation or warning bottlenecks. | **VERIFIED** |

---

*Build Status: STABLE & RELEASE-READY*
