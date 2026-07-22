# ProjectForge AI — Architecture Blueprint

ProjectForge AI is a modern, professional, local-first portfolio documentation and release management assistant for Android developers. It operates offline-first using a clean MVVM (Model-View-ViewModel) architecture, Jetpack Compose, Material 3, and Room for SQLite-based data persistence.

---

## 1. High-Level Architecture Pattern (MVVM)

The application follows the clean, modern Android guidelines with unidirectional data flow (UDF):

```
       ┌────────────────────────────────────────────────────────┐
       │                       UI LAYER                         │
       │  [Jetpack Compose Screens & Helper Components]          │
       │                                                        │
       │  HomeScreen, ProjectDetailScreen, GenerateContentScreen│
       └───────────────────────────┬────────────────────────────┘
                                   │
                     StateFlow     │  User Events
                (collectAsState)   │  (ViewModel functions)
                                   ▼
       ┌────────────────────────────────────────────────────────┐
       │                    VIEWMODEL LAYER                     │
       │  [ProjectViewModel]                                    │
       │  - Manages UI states and coordinates database flows    │
       │  - Exposes state as StateFlow / LiveData-equivalent    │
       └───────────────────────────┬────────────────────────────┘
                                   │
                                   │  Repository Pattern
                                   ▼
       ┌────────────────────────────────────────────────────────┐
       │                   DATA/SERVICE LAYER                   │
       │  [ProjectRepository, SettingsRepository]               │
       │  - Combines Room DAO (Local DB) and local storage       │
       │  - Handles AI Services (Gemini REST / Mock fallback)   │
       │  - Provides file output zip capabilities (Export)      │
       └────────────────────────────────────────────────────────┘
```

---

## 2. Core Modules & Component Architecture

### A. Persistent Storage & Schema Strategy
- **Room Database Engine:** Coordinates user projects, generated markdown content drafts, and local activity log histories.
- **Auto-Activity Tracking:** Every core project modification or publishing action is logged into the `ActivityLogEntity` table automatically to maintain a historic audit trail.

### B. Business Logic & Utilities
- **Portfolio Readiness Score:** Weighted formula checking 10 distinct metadata checkpoints, producing a progress percent and automated actionable advice.
- **Project Health Calculator:** Analyzes completed document subsets and milestone statuses to produce a diagnostic health score.
- **Offline Changelog Generator:** Diff-based local script parsing previous commits and descriptions to compile an offline-first release notes package.

### C. UI & Visual Architecture
- **Material 3 Custom Dark Theme:** Sophisticated dark color palette ensuring a high-end developer-focused aesthetic.
- **Bottom Navigation Layout (HomeScreen):** Reorganized into a clean 4-tab bar layout:
  1. **Dashboard:** Consolidated analytics and high-level health indices.
  2. **Workspace:** List-detail catalog of portfolio projects.
  3. **Release Studio:** Cross-project release pack compilation checklist and zip bundler.
  4. **Settings:** Showcase toggle mode and local storage preferences.

### D. Activity Timeline & Localization Architecture
- **Typed Activity Event Codes (`ActivityEventType`):** Strongly typed enums for all project and workspace activity events (e.g., `PROJECT_CREATED`, `BACKUP_FAILED`).
- **Decoupled Localizer (`ActivityLogLocalizer`):** Formats activity logs outside Composable UI layers into a `LocalizedActivity` model with active app locale dates, localized titles, localized messages, and mapped icons.
- **Stable Backup Error Mapping:** Maps stable backup validation error codes (e.g., `WRONG_PASSWORD`, `INTEGRITY_CHECK_FAILED`) to localized user-friendly descriptions in English, Simplified Chinese, and Bahasa Melayu.
- **Legacy Plaintext & Unknown Event Safety:** Maintains full backward compatibility for unformatted legacy string records and safe fallbacks for unknown event types without crashes or raw stack traces.

---

## 3. Key Architectural Rules

1. **Strict Offline-First:** Network interfaces are used purely as decorative overlays or external Gemini API bindings. No operational features depend on server connectivity.
2. **Unidirectional Flow:** Views never directly manipulate or mutate repositories or databases; all actions must route through the `ProjectViewModel`.
3. **Surgical Recompositions:** Heavy calculations (Readiness, Health score, insights) use `remember` and `derivedStateOf` blocks to minimize CPU thread overhead during UI scrolls.
