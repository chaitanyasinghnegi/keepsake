# Keepsake: Product and Technical Specification
**Handoff document for the implementing coding agent.** Version 1.2 — Native Android (Jetpack Compose / Kotlin / Room). Updated Dec 2026. *Keepsake is a working title and can be renamed.*

---

## 0. How to use this document
Read all of it before writing code. Every important architectural decision has already been made. Your job is to implement them faithfully.
1. Items marked **LOCKED** must not be changed, substituted, or re-architected. If you believe a locked decision is broken, record it under `Escalations` in `docs/DECISIONS.md` and keep going with the locked approach.
2. Items marked **AGENT CHOICE** are yours to decide (naming, icons, microcopy, small layout details).
3. For anything unspecified, pick the simplest option that respects the principles in **1.3** and add one line to `docs/DECISIONS.md`.
4. This document names libraries and Jetpack artifacts without hardcoding transient patch versions. At setup, use the latest stable versions via the Gradle version catalog (`gradle/libs.versions.toml`) and verify current APIs before use.
5. Work in the phases of **Section 17**. Every phase ends with Gradle build clean, unit tests green, and the app running on an Android emulator or device.
6. Pure domain logic (dates, recurrence, reminder planning, search query building, backup codec) must have unit tests before any UI depends on it.
7. **Never** add a library, dependency, or Android permission that performs networking.

---

## 1. Product

### 1.1 Summary
An offline-first, private, **native Android** app for journaling, quick notes, upcoming events with countdowns, daily habit tracking, and a Pomodoro focus timer—all tied together by fast, unified local search. The UI uses a calm, dark-first frosted glassmorphism aesthetic over a drifting dot-matrix background, rendered purely in **Jetpack Compose + Material 3** (zero WebViews).

### 1.2 Glossary
- **Story:** A journal entry belonging to a calendar day (today or past). A day can hold many stories. Rich text, images, tags, people, optional location.
- **Note:** A quick thought. Same editor as a story, but the date is optional.
- **Event:** Something scheduled on a calendar date (exam, birthday, anniversary, holiday, appointment). Can recur, has reminders and a countdown. Stored in its own table.
- **Habit:** A daily (or recurring) trackable routine with streak tracking and one-tap completion inside the Focus tab.
- **Pomodoro Session:** A timed focus/break interval (e.g., `25/5`, `50/10`, or custom) with an optional in-app mini-timer pill when browsing other tabs.
- **Tag:** Free label, many per entry.
- **Person:** A named person, many per entry, also linkable to an event.
- **Trash:** Soft-deleted entries and events, kept 30 days.

### 1.3 Principles (LOCKED)
1. **Fully offline.** No accounts, backend, analytics, API calls, or `INTERNET` permission.
2. **All data stays on the device.** Android cloud auto-backup is disabled.
3. **Fast and light:** Pure native Jetpack Compose (no WebViews), smooth 60fps scrolling, low battery use.
4. **Polished, minimal, calm UI:** Dark-first warm terracotta & bone palette with subtle frosted glass cards over a drifting dot matrix (plus light theme support).
5. **Data is portable:** Full export and import through a local `.zip` file.
6. **Search is the most important feature.** It must be quick and forgiving.
7. **Future-ready:** Architecture allows on-device AI search later without restructuring (**Section 18**).

### 1.4 Non-goals for v1 (LOCKED)
AI features of any kind, cloud sync, PIN codes, inline images in the text body, audio or video attachments, editing a single occurrence of a recurring event, home screen widget (planned v1.1), mood tracking, templates, PDF export, tablet layouts, localisation (English only), iOS build from this UI codebase.

---

## 2. Locked technology decisions (v1.2 — Native Android)

| Area | Decision |
| :--- | :--- |
| **Platform & Language** | Native Android, Kotlin, Jetpack Compose + Material 3. `minSdk 24`, `targetSdk` = current Android Gradle Plugin default. Zero WebViews. |
| **Design-to-UI Pipeline** | Google Stitch exported HTML screen references (`design_refs/*.html`) → `DESIGN.md` → native Jetpack Compose screens built in Antigravity with the Android CLI plugin. |
| **Database** | **Room** on SQLite (with FTS5 virtual table via `SupportSQLiteDatabase.execSQL` in `onCreate` and `@RawQuery` for search). All DB operations run off the main thread via Kotlin Coroutines (`suspend` / `Flow`). |
| **State & DI** | `ViewModel` + `StateFlow` (collected with `collectAsStateWithLifecycle()`), Kotlin Coroutines & `Flow`. **Hilt** for dependency injection. |
| **Navigation** | `androidx.navigation:navigation-compose` (type-safe routes) with a custom 5-slot floating frosted-glass bottom navigation bar hosting the raised center **Search** button. |
| **Rich text** | Lightweight custom Compose editor behind our own `RichTextEditor` composable and `DeltaCodec` class (storing Quill-compatible Delta JSON so `.zip` backups stay portable). |
| **Date & Time** | `java.time.LocalDate` / `java.time.LocalTime` (via core library desugaring for API 24+) wrapped behind an injectable `Clock` interface. |
| **Notifications** | `AlarmManager` (`setExactAndAllowWhileIdle` when permitted, else `setAndAllowWhileIdle`) + `BroadcastReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) + `NotificationManager`. |
| **Files & Media** | Android `ActivityResultContracts.PickVisualMedia` + `Bitmap` scaling (longest edge 1920px, JPEG quality 85) + `java.util.zip` + Storage Access Framework (`CreateDocument` / `OpenDocument`). |
| **Security** | `androidx.biometric:biometric` for optional app lock + `WindowManager.LayoutParams.FLAG_SECURE` when enabled. |
| **Testing** | JUnit 4/5 + Kotlin Coroutines Test + Room in-memory DB tests + Compose UI Semantics tests. |
| **Banned** | `INTERNET` permission, WebViews, Firebase, Crashlytics, any analytics SDK, runtime font downloaders (bundle fonts in `res/font/`). |

Models are Room `@Entity` data classes plus small immutable domain classes. Settings live in a DB table so they are included in `.zip` backups.

---

## 3. Architecture (LOCKED)

```text
presentation   Compose screens, widgets, ViewModels (ui/*)
     |  calls
services       ReminderScheduler, NotificationService, BackupService,
               AppLockService, TrashService, PomodoroService
     |  calls
domain         Pure Kotlin: LocalDate helpers, RecurrenceEngine, ReminderPlanner,
               SearchQueryBuilder, Retriever interface, BackupCodec, DeltaCodec
     |  uses
data           Room database, DAOs, repositories, AttachmentStore
```

### Rules
- UI never touches Room DAOs directly. It goes through repositories injected into `ViewModel`s.
- `domain/` and `core/time/` contain no Android UI dependencies (unit-testable on the JVM).
- Lists query lightweight summary projections only (`body_delta` is loaded only when opening the editor).
- Time comes from an injectable `Clock` interface so tests can fake "now".
- Every repository write that changes an entry, tag, person, event, or habit also updates `search_index` inside the same Room transaction.

### 3.1 Package structure
```text
app/src/main/java/com/keepsake/app/
  KeepsakeApp.kt
  MainActivity.kt
  app/            KeepsakeNavHost.kt, AppLifecycleObserver.kt, AppState.kt
  core/
    theme/        Color.kt, Type.kt, Theme.kt, Tokens.kt
    time/         Clock.kt, DateExtensions.kt, TodayTracker.kt
    util/         Ids.kt, TextUtils.kt, DeltaCodec.kt
    ui/           DotMatrixBackground.kt, GlassCard.kt, GlassBottomBar.kt,
                  SegmentedPill.kt, EmptyState.kt, MiniTimerPill.kt
  data/
    db/           KeepsakeDatabase.kt, entities/*.kt, dao/*.kt, FtsSchema.kt, Migrations.kt
    repositories/ EntryRepository.kt, EventRepository.kt, HabitRepository.kt,
                  TagRepository.kt, PersonRepository.kt, AttachmentRepository.kt,
                  SettingsRepository.kt
    files/        AttachmentStore.kt
  domain/
    models/       EntrySummary.kt, EventOccurrence.kt, HabitWithStreak.kt, SearchHit.kt
    recurrence/   RecurrenceEngine.kt, CountdownFormatter.kt
    reminders/    ReminderPlanner.kt
    search/       SearchQueryBuilder.kt, Retriever.kt
    backup/       BackupCodec.kt
  services/       ReminderScheduler.kt, NotificationService.kt, BackupService.kt,
                  AppLockService.kt, TrashService.kt, PomodoroController.kt
  ui/
    journal/      JournalScreen.kt, StoriesView.kt, EventsView.kt, JournalViewModel.kt
    notes/        NotesScreen.kt, NotesViewModel.kt
    search/       SearchScreen.kt, SearchViewModel.kt
    focus/        FocusScreen.kt, HabitsView.kt, TimerView.kt, FocusViewModel.kt
    profile/      ProfileScreen.kt, ProfileViewModel.kt
    editor/       EditorScreen.kt, EditorViewModel.kt, RichTextEditor.kt
    event/        EventDetailScreen.kt, EventFormScreen.kt, EventViewModel.kt
    manage/       TagsScreen.kt, PeopleScreen.kt, TrashScreen.kt
design_refs/      (8 exported Stitch HTML files — NOT bundled into APK)
docs/             SPEC.md, DESIGN.md, DECISIONS.md
```

---

## 4. Data model (LOCKED)

### Conventions
- IDs are UUID v4 strings generated in Kotlin.
- Instants are `INTEGER` epoch milliseconds in UTC (`*_utc`).
- Calendar dates are `TEXT` as `YYYY-MM-DD`. Times of day are `TEXT` as `HH:mm`. These are local wall-clock values and are never timezone-shifted.
- Booleans are `INTEGER` `0` or `1`.
- Soft delete uses `deleted_at_utc` (`NULL` means active).
- Enable on every connection: `PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA synchronous = NORMAL;`.

### SQL Schema (Source of Truth)
```sql
CREATE TABLE people (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  name_norm TEXT NOT NULL UNIQUE,      -- trimmed, lowercased, whitespace collapsed
  notes TEXT NOT NULL DEFAULT '',
  created_at_utc INTEGER NOT NULL,
  updated_at_utc INTEGER NOT NULL
);

CREATE TABLE tags (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  name_norm TEXT NOT NULL UNIQUE,
  created_at_utc INTEGER NOT NULL
);

CREATE TABLE events (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  notes TEXT NOT NULL DEFAULT '',
  category TEXT NOT NULL DEFAULT 'general'
    CHECK (category IN ('general','exam','birthday','anniversary','holiday','appointment')),
  start_date TEXT NOT NULL,            -- first occurrence; for birthdays the original birth date
  start_time TEXT,                     -- required when all_day = 0
  end_time TEXT,                       -- optional, same day, display only
  all_day INTEGER NOT NULL DEFAULT 1,
  rec_freq TEXT NOT NULL DEFAULT 'none'
    CHECK (rec_freq IN ('none','daily','weekly','monthly','yearly')),
  rec_interval INTEGER NOT NULL DEFAULT 1 CHECK (rec_interval >= 1),
  rec_until TEXT,                      -- inclusive last date, NULL = forever
  location TEXT,
  person_id TEXT REFERENCES people(id) ON DELETE SET NULL,
  created_at_utc INTEGER NOT NULL,
  updated_at_utc INTEGER NOT NULL,
  deleted_at_utc INTEGER,
  CHECK (all_day = 1 OR start_time IS NOT NULL)
);

CREATE TABLE event_reminders (
  id TEXT PRIMARY KEY,
  event_id TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  minutes_before INTEGER,              -- used when timed
  days_before INTEGER,                 -- used when all-day
  time_of_day TEXT,                    -- HH:mm, used with days_before
  CHECK ((minutes_before IS NOT NULL AND days_before IS NULL)
      OR (minutes_before IS NULL AND days_before IS NOT NULL))
);

CREATE TABLE entries (
  id TEXT PRIMARY KEY,
  kind TEXT NOT NULL CHECK (kind IN ('story','note')),
  title TEXT NOT NULL DEFAULT '',
  body_delta TEXT NOT NULL DEFAULT '', -- Quill Delta JSON; empty string = empty document
  body_plain TEXT NOT NULL DEFAULT '', -- plain text derived from delta; feeds search
  preview TEXT NOT NULL DEFAULT '',    -- first 200 chars of body_plain, for list rows
  local_date TEXT,                     -- REQUIRED for stories, optional for notes
  local_time TEXT,                     -- HH:mm, orders stories within a day
  tz_name TEXT,                        -- device timezone when created (informational)
  location TEXT,
  is_pinned INTEGER NOT NULL DEFAULT 0,
  is_favorite INTEGER NOT NULL DEFAULT 0,
  event_id TEXT REFERENCES events(id) ON DELETE SET NULL,
  created_at_utc INTEGER NOT NULL,
  updated_at_utc INTEGER NOT NULL,
  deleted_at_utc INTEGER,
  CHECK (kind <> 'story' OR local_date IS NOT NULL)
);

CREATE TABLE entry_tags (
  entry_id TEXT NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
  tag_id TEXT NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
  PRIMARY KEY (entry_id, tag_id)
);

CREATE TABLE entry_people (
  entry_id TEXT NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
  person_id TEXT NOT NULL REFERENCES people(id) ON DELETE CASCADE,
  PRIMARY KEY (entry_id, person_id)
);

CREATE TABLE attachments (
  id TEXT PRIMARY KEY,
  entry_id TEXT NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
  kind TEXT NOT NULL DEFAULT 'image' CHECK (kind IN ('image')),
  rel_path TEXT NOT NULL,              -- attachments/<entry_id>/<id>.jpg
  width INTEGER,
  height INTEGER,
  bytes INTEGER,
  position INTEGER NOT NULL DEFAULT 0,
  created_at_utc INTEGER NOT NULL
);

CREATE TABLE habits (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  target_days_per_week INTEGER NOT NULL DEFAULT 7 CHECK (target_days_per_week BETWEEN 1 AND 7),
  is_archived INTEGER NOT NULL DEFAULT 0,
  created_at_utc INTEGER NOT NULL,
  updated_at_utc INTEGER NOT NULL
);

CREATE TABLE habit_logs (
  habit_id TEXT NOT NULL REFERENCES habits(id) ON DELETE CASCADE,
  local_date TEXT NOT NULL,            -- YYYY-MM-DD
  completed INTEGER NOT NULL DEFAULT 1,
  completed_at_utc INTEGER NOT NULL,
  PRIMARY KEY (habit_id, local_date)
);

CREATE TABLE pomodoro_sessions (
  id TEXT PRIMARY KEY,
  mode TEXT NOT NULL CHECK (mode IN ('focus','short_break','long_break')),
  duration_seconds INTEGER NOT NULL,
  completed INTEGER NOT NULL DEFAULT 0,
  started_at_utc INTEGER NOT NULL,
  ended_at_utc INTEGER
);

CREATE TABLE settings (
  key TEXT PRIMARY KEY,
  value TEXT NOT NULL
);

CREATE TABLE scheduled_notifications (
  notification_id INTEGER PRIMARY KEY AUTOINCREMENT,
  event_id TEXT NOT NULL,
  reminder_id TEXT NOT NULL,
  occurrence_date TEXT NOT NULL,
  fire_at_utc INTEGER NOT NULL
);

CREATE INDEX idx_entries_day ON entries(local_date, local_time) WHERE deleted_at_utc IS NULL;
CREATE INDEX idx_entries_kind ON entries(kind, updated_at_utc) WHERE deleted_at_utc IS NULL;
CREATE INDEX idx_entries_trash ON entries(deleted_at_utc) WHERE deleted_at_utc IS NOT NULL;
CREATE INDEX idx_entries_event ON entries(event_id);
CREATE INDEX idx_entry_tags_tag ON entry_tags(tag_id);
CREATE INDEX idx_entry_people_person ON entry_people(person_id);
CREATE INDEX idx_events_start ON events(start_date) WHERE deleted_at_utc IS NULL;
CREATE INDEX idx_attachments_entry ON attachments(entry_id, position);
CREATE INDEX idx_habit_logs_date ON habit_logs(local_date);

-- Search index (created via execSQL in RoomDatabase.Callback.onCreate)
CREATE VIRTUAL TABLE search_index USING fts5(
  ref_id UNINDEXED, ref_type UNINDEXED,        -- ref_type: 'entry', 'event', or 'habit'
  title, body, tags, people, location,
  tokenize = 'unicode61 remove_diacritics 2',
  prefix = '2 3'
);
```

### 4.1 Data rules (LOCKED)
- **Story date:** `local_date` defaults to today and may be changed to any past date (no future stories). `local_time` defaults to current time and is editable.
- **Notes:** Optional `local_date`.
- **Stories about events:** Event detail screen has *"Write a story about this"*, creating a story with `event_id` set and `local_date` set to the occurrence date (or today if in the future).
- **Empty entries:** If title, `body_plain`, and attachments are all empty when the editor closes, delete the row permanently without sending to Trash.
- **Normalisation:** `name_norm` is trim, lowercase, collapse inner whitespace. Reuses existing tag/person row on match.
- **Attachments:** Images only, max 10 per entry. Gallery strip **below** editor body, never inline. Compressed on pick: longest edge 1920px, JPEG quality 85, saved to `attachments/<entry_id>/<attachment_id>.jpg`. Files are deleted only on permanent purge.
- **Settings keys:** `theme_mode` (`dark`, `light`, `system`; default `dark`), `default_reminder_time` (`09:00`), `week_start` (`mon` or `sun`; default `mon`), `app_lock_enabled` (`0` or `1`), `pomodoro_focus_min` (`25`), `pomodoro_break_min` (`5`), `last_tz_name`, `last_trash_purge_utc`.

---

## 5. Search specification (LOCKED)

### 5.1 Index maintenance
Managed by application code (`SearchIndexer`) inside the same transaction as data writes:
- `reindexEntry(entryId)`: deletes existing row, then if active inserts `title`, `body_plain`, joined tag names, joined person names, and `location`.
- `reindexEvent(eventId)`: same with `notes` and linked person name.
- `reindexHabit(habitId)`: same with `title` and `description` (`ref_type = 'habit'`).
- `removeRef(id)` and `rebuildAll()`.
- Called after backup import and from Profile → **Rebuild search index**.

### 5.2 Query building (`SearchQueryBuilder`, pure Kotlin)
1. Trim input. Empty input switches to browse mode (active filters queried directly).
2. Split on whitespace. Retain only Unicode letters, numbers, and combining marks (prevents FTS5 syntax errors). Discard empty tokens.
3. If > 2 tokens remain, strip English stop words (`a, an, the, i, to, of, in, on, at, for, and, or, is, was, my, me, we, it, that, this, with`). Keep originals if stripping leaves zero tokens.
4. **Strict query:** Wrap each token in double quotes with trailing `*` for prefix matching, joined by spaces (implicit `AND`).
5. If strict query returns zero hits and there are ≥ 2 tokens, run **relaxed query** joined with `OR`, ranked by `bm25`.

### 5.3 SQL
```sql
SELECT ref_id, ref_type,
       snippet(search_index, 3, char(2), char(3), '...', 16) AS body_snip,
       highlight(search_index, 2, char(2), char(3))          AS title_hl,
       bm25(search_index, 0, 0, 10.0, 1.0, 5.0, 5.0, 2.0)    AS rank
FROM search_index
WHERE search_index MATCH ?
ORDER BY rank
LIMIT 500;
```
Control characters `0x02` and `0x03` mark matches (never HTML). Compose splits on them to render bold `#F4F3EE` text over a subtle translucent `#B34F2B` highlight background.

### 5.4 Filtering, sorting, and Retriever boundary
- Hydrate top 500 hits applying active filters: type (`All`, `Stories`, `Notes`, `Events`, `Habits`), date range, tag, person, favorites only.
- Sort options: `Relevance` (default), `Newest`, `Oldest`.
- Debounce search input by **250 ms**, cancelling prior in-flight queries. Keep prior results visible while updating.
- UI depends solely on `interface Retriever { suspend fun search(query: SearchQuery): List<SearchHit> }` with `FtsRetriever` as the v1 implementation.

---

## 6. Dates, recurrence, and countdowns (LOCKED)

- All calendar math uses `java.time.LocalDate` / `LocalTime` (desugared for API 24+). Never convert `YYYY-MM-DD` strings through timezone-bearing instants.
- **`RecurrenceEngine`:** Supports `none`, `daily`, `weekly`, `monthly` (clamping day to `daysInMonth` per occurrence from original day, so Jan 31 → Feb 28/29 → Mar 31), and `yearly` (Feb 29 → Feb 28 on non-leap years). Jump with integer division / math rather than iterating from `start_date`. Cap range expansion at 1000 occurrences per call.
- **`CountdownFormatter`:**
  - `0`: `Today` | `1`: `Tomorrow` | `2..99`: `in N days` | `100+`: `in N months` (`d / 30`).
  - Past one-offs: `N days ago`.
  - Yearly birthdays add `turns N`; anniversaries add `N years` when `N > 0`.
- **`TodayTracker`:** Refreshes at local midnight + 2 seconds and on app resume so countdowns and habit rows roll over automatically.

---

## 7. Reminders and notifications (LOCKED)

- **Rules:** Timed events fire `minutes_before` start (default 30 min). All-day events fire `days_before` at `time_of_day` (default 0 days before at `settings.default_reminder_time`). Switching all-day/timed resets reminders to defaults.
- **Planner (`ReminderPlanner`, pure Kotlin):** Horizon 366 days, max 30 occurrences per reminder, global cap 450 notifications keeping earliest fire times. Skip anything not after `now`.
- **Scheduler (`ReminderScheduler`):** Idempotent `syncAll()` cancels all OS alarms listed in `scheduled_notifications`, clears the table, plans next items, inserts rows, and schedules via `AlarmManager`. Uses `setExactAndAllowWhileIdle` if permitted, else `setAndAllowWhileIdle`.
- **Permission UX:** Request `POST_NOTIFICATIONS` the first time the user saves an event with a reminder, not at launch. Tapping a notification opens `event/{id}`.

---

## 8. Lifecycle, time changes, and sync triggers (LOCKED)

Run `ReminderScheduler.syncAll()` (debounced 1 s, serialized via mutex) on:
1. Cold start (after DB init).
2. App resume.
3. Event or reminder create/update/delete/restore, or `default_reminder_time` change.
4. Successful backup import.
5. Timezone change (`last_tz_name != ZoneId.systemDefault().id`).
6. `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` broadcast.

On cold start (at most once every 24h via `last_trash_purge_utc`), `TrashService.purgeExpired()` permanently deletes entries/events soft-deleted > 30 days ago and removes their attachment files.

---

## 9. Backup and restore (LOCKED)

Managed by `BackupCodec` (pure Kotlin) and `BackupService`.

### Archive format
```text
keepsake-backup-YYYY-MM-DD-HHmm.zip
├── manifest.json
├── data/
│   ├── people.json
│   ├── tags.json
│   ├── events.json
│   ├── event_reminders.json
│   ├── entries.json
│   ├── entry_tags.json
│   ├── entry_people.json
│   ├── attachments.json
│   ├── habits.json
│   ├── habit_logs.json
│   ├── pomodoro_sessions.json
│   └── settings.json
└── attachments/
    └── <entry_id>/<attachment_id>.jpg
```
- `manifest.json` includes `app: "keepsake"`, `format_version: 1`, `schema_version`, `exported_at_utc`, row/file `counts`, and SHA-256 checksum.
- `scheduled_notifications` and `search_index` are excluded and rebuilt on import.
- **Import strategy (v1 replace-all):** Validate archive and checksums → show confirmation dialog with counts → stage attachment files → replace all user tables in a single Room transaction → `SearchIndexer.rebuildAll()` → swap attachment directory → `ReminderScheduler.syncAll()`. Roll back cleanly on any failure.

---

## 10. Security and privacy (LOCKED)

- **AndroidManifest.xml:** Zero `android.permission.INTERNET`. Set `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `android:dataExtractionRules` for Android 12+ so cloud backup never uploads local data.
- **App Lock:** Optional biometric / device-credential prompt (`androidx.biometric:biometric`, `biometricOnly = false` fallback) gated by `settings.app_lock_enabled`. Locks on cold start and after > 30 seconds in background. Applies `FLAG_SECURE` while enabled to hide app previews and block screenshots.

---

## 11. Trash behavior (LOCKED)

- Entries and events soft-delete (`deleted_at_utc != NULL`), immediately leaving `search_index` and canceling event alarms.
- Trash screen displays remaining days (`30 - daysSince(deleted_at_utc)`) with **Restore**, **Delete forever**, and **Empty trash**.
- Permanent delete cascades join tables and `attachments`, then removes files from disk.

---

## 12. Navigation and screens (LOCKED structure)

Persistent **5-slot floating frosted-glass bottom navigation bar** on the four primary tabs + prominent raised center **Search** button. Detail and editor routes push full-screen (hiding the bottom bar).

### 12.1 Route map
| Route | Slot / Scope | Purpose |
| :--- | :--- | :--- |
| `journal` *(with `Stories \| Events` pill)* | **Slot 1 (Journal)** | Default: **Stories** timeline (vertical rail, circular day badges, right-offset glass cards). Tapping `Events` (or re-tapping active tab) switches to **Events** (`Upcoming` list / `Month Calendar` toggle). |
| `notes` | **Slot 2 (Notes)** | Quick notes list (`Pinned` and `Recent` glass cards), optional date pills, FAB for new Note. |
| `search` | **Slot 3 (Center Button)** | Raised `#B34F2B` circular button. Unified offline FTS5 search with filter chips, sort toggle, and `0x02`/`0x03` highlighted hits. |
| `focus` *(with `Habits \| Timer` pill)* | **Slot 4 (Focus)** | **Habits:** Daily streak cards + 7-day dot row + one-tap check + FAB. **Timer:** Pomodoro ring (`25/5`, `50/10`, `Custom`), Play/Reset, plus floating mini-timer pill on other tabs when running. |
| `profile` | **Slot 5 (Profile)** | Local control panel (no cloud login): Tags, People, Trash, Export/Import `.zip`, Rebuild Search Index, Theme, Week start, Default reminder time, Notification status, App Lock. |
| `entry/new?kind={story\|note}&date={date}&eventId={eventId}` | Full screen | Distraction-free rich text editor for a new entry. |
| `entry/{id}` | Full screen | Rich text editor for an existing entry. |
| `event/new?date={date}` | Full screen | Create event form. |
| `event/{id}` | Full screen | Event detail: countdown, recurrence, reminders, linked stories, *"Write a story about this"*. |
| `event/{id}/edit` | Full screen | Edit event form. |
| `tags` | Full screen | Manage tags (create, rename, delete with usage count). |
| `people` | Full screen | Manage people (create, rename, edit notes, delete with usage count). |
| `trash` | Full screen | Soft-deleted entries & events (30-day retention). |

---

## 13. Design system: Dot-Matrix Glassmorphism (LOCKED palette)

Extracted from Stitch designs (`design_refs/*.html` → `DESIGN.md`):

- **Background:** `#000000` deep matte black with a subtle, slowly drifting **dot-matrix grid** (`DotMatrixBackground` composable) rendered in `#B1ADA1` at ~22–28% opacity.
- **Glass Surfaces (`GlassCard` & `GlassBottomBar`):** Translucent frosted glass (`#FFFFFF` at 5–7% opacity) with backdrop blur where supported (graceful translucent fallback on older APIs), `1dp` hairline border in `#F4F3EE` at 10–12% opacity, so the dot matrix visibly refracts/blurs behind cards while staying crisp in the open gaps.
- **Primary Text & Icons:** Bone white (`#F4F3EE`).
- **Secondary / Metadata Text:** Warm muted gray (`#B1ADA1`).
- **Primary Accent:** Burnt terracotta orange (`#B34F2B`) for active timeline badges, segmented pill selections, the raised center Search button, habit streak checks, Pomodoro progress arc, and search match highlights.
- **Light Mode Variant:** Background `#F4F3EE`, primary text `#000000`, glass cards `#FFFFFF` at 55% opacity, dots `#B1ADA1` at 35% opacity.
- **Fonts:** Bundled locally in `res/font/` (never downloaded at runtime).

---

## 14. Rich text & `DeltaCodec` (LOCKED)

- Wrap the editor behind `RichTextEditor` (Compose) and `DeltaCodec` (Quill-compatible Delta JSON ↔ plain text + 200-char preview).
- Toolbar docked above keyboard: Bold, Italic, Underline, Strikethrough, H1/H2, Bullet list, Numbered list, Checklist, Blockquote, Undo/Redo.
- Auto-save with 500 ms debounce + immediate flush on exit/pause. Discard completely empty entries on close.
- Strip unsupported embeds/inline images on paste.

---

## 15. Attachments and media store (LOCKED)

`AttachmentStore` manages all file I/O under `context.filesDir/attachments/`:
- Max 10 images per entry. Compressed to max 1920px longest edge, JPEG quality 85.
- `resolveFile(relPath)` rejects path traversal (`..`).
- Gallery strip sits **below** the text body with tap-to-zoom fullscreen preview and remove button.

---

## 16. Testing strategy (LOCKED)

1. **JVM Unit Tests:** `RecurrenceEngine`, `CountdownFormatter`, `ReminderPlanner`, `SearchQueryBuilder` (syntax sanitization, stop words, AND→OR fallback), `BackupCodec` (round-trip & checksum verification), `DeltaCodec`.
2. **Room In-Memory DB Tests:** Schema constraints, soft-delete/restore cascades, `SearchIndexer` sync across entries/events/habits/tags/people, Hindi/Devanagari FTS5 check documented in `docs/DECISIONS.md`.
3. **Compose UI Tests:** Empty-entry discard on editor close, search highlight span rendering, 5-tab navigation + `Stories | Events` and `Habits | Timer` toggles.

---

## 17. Implementation phases (LOCKED)

Every phase ends with Gradle build clean, tests green, and running on emulator/device:
- **Phase 0 — Project setup & `DESIGN.md`:** Read `design_refs/*.html` → generate `DESIGN.md`. Initialize Kotlin/Compose/Room/Hilt Android project (`minSdk 24`, no `INTERNET` permission, `allowBackup="false"`), bundle fonts, add `docs/SPEC.md` and `docs/DECISIONS.md`.
- **Phase 1 — Theme & reusable glass primitives:** Build `Color.kt`, `Theme.kt`, `Type.kt`, `DotMatrixBackground`, `GlassCard`, `GlassBottomBar` (5 slots with raised center Search), `SegmentedPill`, and `MiniTimerPill`.
- **Phase 2 — Core UI shell (dummy data):** Convert all 8 Stitch HTML screens into native Jetpack Compose in small batches: (a) Journal (`Stories` + `Events`), (b) `Notes`, (c) `Focus` (`Habits` + `Timer`), (d) `Search`, `Profile`, and `Entry Editor`.
- **Phase 3 — Pure domain & unit tests:** Implement `Clock`, `RecurrenceEngine`, `CountdownFormatter`, `ReminderPlanner`, `SearchQueryBuilder`, `Retriever`, `BackupCodec`, and `DeltaCodec` with full JVM tests.
- **Phase 4 — Room data layer & FTS5:** Create Room entities, DAOs, FTS5 virtual table, `SearchIndexer`, `FtsRetriever`, `AttachmentStore`, and repositories with in-memory DB tests.
- **Phase 5 — Wire live state:** Replace dummy UI data with Hilt-injected `ViewModel`s + `StateFlow` across Journal, Notes, Search, Focus (Habits + Pomodoro timer), Profile, Editor, Events, Tags, People, and Trash.
- **Phase 6 — Notifications, Backup & App Lock:** Implement `AlarmManager` scheduling + boot receiver, `.zip` SAF export/import with staging/rollback, `androidx.biometric` + `FLAG_SECURE`, and `TrashService`.
- **Phase 7 — Polish & release verification:** 60fps list & blur check on physical Android device, accessibility labels, APK size check, confirm zero `INTERNET` permission in merged `AndroidManifest.xml`.

---

## 18. Future readiness: on-device AI search (Informational)

No AI packages or models are included in v1. Keep these boundaries intact for future v2 hybrid/semantic search:
1. Search UI depends solely on `Retriever.search(SearchQuery)` so a future `HybridRetriever` can fuse FTS5 + vector scores transparently.
2. `entries.body_plain`, `events.notes`, and `habits.description` store clean plain text ready for on-device embedding without parsing Deltas.
3. Future embeddings can live in a separate derived table (`search_embeddings`) excluded from `.zip` backups.
4. UUID v4 `ref_id` values and `updated_at_utc` timestamps enable incremental background indexing.