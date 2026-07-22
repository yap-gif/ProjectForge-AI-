# ProjectForge AI — Testing Guide

This document outlines the testing strategy, frameworks, and verification steps implemented for ProjectForge AI to ensure rock-solid stability and zero regressions across release iterations.

---

## 1. Automated Testing Suite & Metrics

ProjectForge AI utilizes a local JVM test suite to allow rapid execution and UI verification without requiring a physical emulator or device.

### Test Coverage Summary:
- **Local JVM / Robolectric Test Methods:** 66 test methods
- **Android Instrumented Test Methods:** 0 test methods (clean, fast JVM local test architecture)

### Core Testing Libraries:
- **Robolectric:** Runs true Android environment tests directly in the JVM.
- **JUnit 4 / Kotlin Coroutines Test:** Simulates concurrent database calls, ViewModel state updates, and workspace isolation.
- **Compose UI Test Rules & Roborazzi:** Verification of Compose UI states and visual layout integrity.

---

## 2. Activity Timeline & Backup Testing Architecture

- **Typed Event Writes:** All activity log writes require a strongly-typed `ActivityEventType` enum and `JSONObject` metadata.
- **Legacy Log Restoration:** Historical activity records are safely restored inside Room database transactions.
- **Workspace Backup Isolation:** Workspace backup status is tracked via Backup Health in Settings/Dashboard; workspace-level backup/restore operations are not attached to individual project timelines.
- **Resource Catalogs:** Full key parity across English (`values/strings.xml`), Simplified Chinese (`values-zh-rCN/strings.xml`, stored code: `zh`), and Bahasa Melayu (`values-ms/strings.xml`).

---

## 3. UI Test Tags Map

We enforce structured `testTag` IDs on key interactive views to keep the test suites highly maintainable:

| Component / Button | `testTag` Identifier |
| :--- | :--- |
| **Workspace Add FAB** | `add_project_fab` |
| **Project Item Card** | `project_item_{id}` |
| **Publish Status Badge** | `publish_status_badge_{status}` |
| **Readiness Percentage** | `portfolio_readiness_percentage` |
| **Readiness Advice** | `portfolio_readiness_suggestion` |
| **Overview Card Section** | `project_overview_section` |
| **Health Index Score** | `project_health_percentage` |

---

## 4. Standard Verification Commands

To perform local validation of state and UI builds, execute:

```bash
# Execute local unit test suite (66 tests)
gradle :app:testDebugUnitTest

# View local build results
# Output reports are generated in build/reports/tests/testDebugUnitTest/index.html
```

---

## 5. Manual Release Hardening Checklist

Before tagging a production release, always complete this manual validation loop:

1. **Room Upgrade Cycle:**
   - Launch application on an older database state.
   - Upgrade the APK and confirm that the schema migrates safely without any user-entered data loss.
2. **Offline ZIP Compilation:**
   - Go to a project workspace.
   - Click **Compile Bundle** inside the Release Pack section.
   - Verify that the resulting `.zip` file is written to external storage and is fully readable.
3. **Draft Edit Loop:**
   - Navigate to the Version Timeline.
   - Select any historical document, open the editing dialog, type modification, and save.
   - Confirm that the changes persist and update the document quality score.

