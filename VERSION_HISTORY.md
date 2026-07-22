# ProjectForge AI — Version Release History

All notable changes and architectural upgrades of ProjectForge AI are documented here.

---

## [v2.5.0] - Accessibility & UI Quality Release
### Enhancements and Polish:
- **Activity Timeline Architecture**: Strongly-typed `ActivityEventType` enum and `JSONObject` metadata for activity log entries. Removed raw untyped write methods (`insertActivityLog` / raw String `logActivity`); production writes strictly use `logActivity(projectId, eventType, metadata)`. Legacy activity logs are restored inside Room database transactions.
- **Workspace Backup Isolation & Backup Health**: Workspace backup state is tracked via Backup Health in Settings and Dashboard. Workspace backup/restore operations are not attached to individual project timelines.
- **Accessibility Enhancements**: Standardized all interactive icon buttons to utilize a minimum touch target size of 48dp, keeping underlying icons perfectly proportioned at 24dp.
- **Centralized Cryptography Logic**: Merged backup file metadata checks, password verification, decryption, and integrity manifest verification into a single service routine.
- **Restored Setting Constraints**: Guarded language restoration parameters on restoration (appLanguage: en, zh, ms, system; contentLanguage: en, zh, ms, follow_app), automatically falling back to secure defaults on anomaly.
- **Multilingual Support (en, zh, ms)**: Consolidated Simplified Chinese string catalog into `values-zh-rCN/strings.xml` (stored language code: `zh`) and eliminated stale `values-zh` catalog. Verified exact 1:1 key parity (473 keys) across English (`values`), Simplified Chinese (`values-zh-rCN`), and Bahasa Melayu (`values-ms`).
- **Test Metrics & Suite**: 66 local JVM/Robolectric test methods, 0 instrumented test methods. Includes table-driven event mapping completeness and workspace isolation tests.
- **Gradle Wrapper Repair**: Fixed wrapper issues and regenerated standard, uncorrupted Gradle jars.

---

## [v2.2.0] - Secure Backup & Integrity Studio (Hardened)
### Security Hardening & Release Polish:
- **PBKDF2 Key Derivation Hardening**: Upgraded the key derivation function from 10,000 to 250,000 iterations of `PBKDF2-HMAC-SHA256` for enhanced password-based protection.
- **Backward Compatibility for Backups**: Enabled seamless restoration of older backups by dynamically extracting iteration counts (such as 10,000 iterations) from file metadata, while failing safely with a clear validation error if the iteration count is missing.
- **Crypto Metadata Expansion**: Encrypted backup metadata now systematically records algorithm name, PBKDF2 iteration count, salt, IV, key length, and GCM tag length, without persisting any part of the user's password.
- **Robust Security Validation**: Implemented fail-safe protection for wrong-passwords and corrupted-files, guaranteeing that a failed dry-run validation never modifies the active local Room database.
- **Security UX & Wording Alignment**: Removed all exaggerated security claims, aligning our terminology to professional terms such as "password-based encrypted backup", "AES-GCM authenticated encryption", "cryptographic integrity validation", and "restore dry-run validation".

---

## [v2.1.0] - Secure Backup & Integrity Studio
### Features:
- **Data Portability**: Enabled users to export and restore complete workspace backups.
- **Password-Based Encryption**: Supported AES-GCM password-based encryption for exported backup files.
- **Integrity Validation**: Added SHA-256 integrity verification to confirm backup data hasn't been tampered with or corrupted.
- **Restore Dry-Run Preview**: Rendered a preview card detailing projects, contents, and logs found in a backup before committing the restore to the local Room database.

---
### Architectural Enhancements & Refactoring:
- **Navigation Cleanup:** Refactored `HomeScreen.kt` into a clean 4-tab Bottom Navigation interface (Dashboard, Workspace, Release Studio, Settings).
- **Consolidated Layout:** Replaced the monolithic `ProjectDetailScreen.kt` layout with 7 distinct collapsible cards managed via modularized `ProjectDetailComponents.kt`.
- **Default State Ergonomics:** Configured default collapsible behaviors:
  - *Expanded:* Project Overview, Portfolio Readiness, Final Documentation Set, Release Pack Studio.
  - *Collapsed:* Documentation Timeline, Analytics & Insights, Activity Log Timeline.
- **Feedback Standardisation:** Added `SnackbarHostState` to Scaffold and integrated custom action snackbars alongside lightweight local toasts.
- **Documentation Overhaul:** Created structured project guidelines: `ARCHITECTURE.md`, `TESTING.md`, `SECURITY.md`, and `VERSION_HISTORY.md`.

---

## [v1.9.0] - Project Analytics & Insight Dashboard
### Features:
- **Project Health Index:** Added automated calculations for overall project quality and coverage scores.
- **Actionable AI Recommendations:** Implemented analytical suggestion lists to guide the developer on how to improve portfolio readability.
- **Activity Logging System:** Integrated automated timeline logs of developer workspace actions.

---

## [v1.8.0] - Release Pack Studio & ZIP Bundle Export
### Features:
- **Compilation Engine:** Added single-tap cross-document package assembly.
- **FileProvider Integration:** Enabled safe export and sharing of ZIP-compressed release files.
- **Offline Checklist:** Created verification checkboxes for launch readiness.

---

## [v1.7.0] - Document Quality Checker & Markdown Preview
### Features:
- **Quality Score Diagnostics:** Implemented structural checks for documentation lengths, list density, and headers to produce structural feedback.
- **Live Markdown Preview:** Rendered real-time markdown styling support inside document editor dialogs.

---

## [v1.6.0] - Showcase Mode & Sanitization
### Features:
- **Showcase Toggle:** Added a local state switch in Settings to hide personal/confidential client information dynamically.
- **Content Sanitization:** Implemented anonymized placeholders for emails, phone numbers, and credentials.

---

## [v1.5.0] - Prompt Customization & Preview
### Features:
- **Prompt Preview Engine:** Added a dialog to inspect raw prompt structures dispatched to Gemini before model invocation.
- **Tone & Section Selector:** Configured precise tone toggles (Technical, Conversational, Pitch) and section-level generation limits.

---

## [v1.4.0] - Core Template Studio
### Features:
- **Structured Formats:** Configured tailored default prompts for GITHUB_README, PORTFOLIO_SUMMARY, and DEMO_VIDEO_SCRIPT.
- **Local Persistence Foundations:** Integrated SQLite-based Room database with multi-table relationships mapping projects, history items, and activity logs.

