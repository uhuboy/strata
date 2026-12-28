# Strata

**Strata** is an offline-first Android project, issue, and cycle tracker inspired by [Plane](https://github.com/makeplane/plane). Every project, issue, checklist, note, cycle, and reminder lives strictly on your device—no server, account, or internet connection required.

- **Package / Application ID:** `com.voidfullstack.strata`
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 37
- **Tech Stack:** Kotlin, Jetpack Compose (Material 3), Room (KSP), DataStore Preferences, Coil, Coroutines & Flow

---

## Features

### Workspaces & Projects
- Create and organize multiple local projects with custom keys (e.g., `STR`, `CORE`, `OPS`), accent colors, descriptions, and auto-incrementing issue IDs.
- Dashboard summary showing open, active, and overdue counts plus a **Pinned Focus** strip for starred issues.

### Kanban Board & Grouped List
- Switch between a horizontal **Kanban Board** (`Backlog`, `Todo`, `In Progress`, `Done`, `Cancelled`) and a **Grouped List** view.
- Quick-add issues directly inside any workflow lane or move issues between states with one tap.
- Instant search across issue keys, titles, and notes, plus filter chips for **Starred**, **Priority**, and **Labels**.

### Issue Details
- Edit titles, descriptions, workflow state, priority (`Urgent`, `High`, `Medium`, `Low`, `None`), assigned cycle, due date, and multi-select labels.
- Interactive **Sub-tasks** checklist with live completion progress.
- Local **Activity & Notes Log** automatically tracking state, priority, cycle, and due-date changes alongside manual comments.
- Share a plain-text issue summary via the Android Share Sheet.

### Cycles & Due Date Radar
- Plan time-boxed sprints (1-, 2-, or 4-week presets) with progress bars, remaining-day indicators, expandable issue lists, and complete/reopen controls.
- **Due Date Radar** listing all uncompleted issues with target dates sorted chronologically.

### Local Push Notifications & Inbox
- Schedule offline reminders on individual issues using `AlarmManager` (`setAndAllowWhileIdle`).
- Notification actions let you jump straight to an issue or tap **Mark Done** from the notification shade.
- Optional **Daily Focus Digest** summarizing open and overdue tasks at a chosen hour.
- `BootReceiver` automatically reschedules pending reminders after device reboot.
- Built-in **Inbox** tab showing unread alerts, upcoming scheduled reminders, runtime notification permission flow (Android 13+), and a one-tap test alert button.

### Offline JSON Backup & Restore
- Export your entire local vault (projects, cycles, labels, issues, sub-tasks, activity logs, and notifications) to a portable `.json` file using Android's zero-permission Storage Access Framework.
- Restore a workspace anytime from a previously exported JSON snapshot; scheduled reminders are automatically re-registered on restore.

### Adaptive UI & Theming
- Edge-to-edge Material 3 interface supporting **System**, **Light**, and **Dark** themes.
- Automatically switches from a bottom `NavigationBar` on phones to a side `NavigationRail` on tablets and foldables (`>= 600.dp`).
- Bundled local fonts: **Plus Jakarta Sans** (UI/display) and **JetBrains Mono** (issue keys, counts, dates).

---

## Permissions

| Permission | Purpose |
| --- | --- |
| `POST_NOTIFICATIONS` | Requested at runtime on Android 13+ to display local task reminders and daily digests. |
| `RECEIVE_BOOT_COMPLETED` | Re-schedules pending local reminders and daily digests after the device restarts. |

No `INTERNET` permission or broad storage permissions are requested.

---

## Project Structure

```text
app/src/main/java/com/voidfullstack/strata/
├── MainActivity.kt                  # Edge-to-edge host, adaptive navigation, modals & SAF launchers
├── StrataApplication.kt             # AppContainer DI graph, notification channels & first-run seeding
├── data/
│   ├── backup/BackupManager.kt      # JSON workspace export & restore (org.json)
│   ├── local/
│   │   ├── Converters.kt            # Room TypeConverters for workflow enums
│   │   ├── DatabaseSeeder.kt        # Starter local workspace seeded once when empty
│   │   ├── Entities.kt              # Room entities, relations & cross-reference tables
│   │   ├── StrataDao.kt             # Reactive Flow queries & suspend mutations
│   │   └── StrataDatabase.kt        # Room database singleton (strata_local.db)
│   ├── preferences/UserPreferences.kt # DataStore settings (project, view mode, theme, digest)
│   └── repository/StrataRepository.kt # Single source of truth coordinating Room & reminders
├── notifications/
│   ├── BootReceiver.kt              # Reschedules reminders on BOOT_COMPLETED
│   ├── NotificationHelper.kt        # Channels, notification builders & deep-link intents
│   ├── ReminderReceiver.kt          # Fires reminders, digests & Mark Done action
│   └── ReminderScheduler.kt         # AlarmManager scheduling helpers
└── ui/
    ├── StrataViewModel.kt           # StateFlows, filtering, actions & backup orchestration
    ├── components/
    │   ├── SheetsAndDialogs.kt      # Create Issue/Project/Cycle & Quick Move modals
    │   └── StrataDesign.kt          # Shared badges, pills, IssueCard & empty states
    ├── screens/
    │   ├── BoardScreen.kt           # Kanban board & grouped list views
    │   ├── CyclesScreen.kt          # Sprint tracking & due-date radar
    │   ├── InboxScreen.kt           # Local alerts, digest toggle & permission prompt
    │   ├── IssueDetailScreen.kt     # Full issue editor, checklist & activity log
    │   ├── ProjectsScreen.kt        # Workspace hero, metrics, pinned focus & project cards
    │   └── SettingsSheet.kt         # Theme, digest schedule & JSON backup/restore
    └── theme/                       # Material 3 ColorScheme, Typography & Shapes
```

---

## Building & Testing

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Run local JVM unit and Robolectric tests:

```bash
./gradlew :app:testDebugUnitTest
```
