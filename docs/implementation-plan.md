> **ملاحظة:** هذه الوثيقة تحتفظ بخطة الميزات والملاحظات التاريخية السابقة. لمتابعة التنفيذ الحالي وترتيب الأولويات، اعتمد [خارطة الطريق التنفيذية الحالية](PROJECT_ROADMAP_AR.md) و[سجل الحالة](../PROJECT_EXECUTION_STATUS.md). عند التعارض، المستندات الحالية هي المرجع.

# SAMAVOD incremental implementation plan

## Existing architecture (reviewed before changes)

- Native Android Views app, with `MainActivity` as the current screen host and `Sections`/`SideDrawer` as the single navigation system.
- OpenList requests are centralized in `OpenListApi`; `OpenListRepository` wraps responses and uses `CacheManager`.
- `AccountRepository` stores account metadata in SQLite and secrets in `SecureStore`.
- `ScanDatabase` is the local source for account metadata, favorites, recent locations/files, operation history/queue, and scanned cloud inventory.
- `MainActivity.fileManager()` owns the current browser UI and delegates list, rename, copy, move, delete, and folder creation to the existing repository.
- `OperationQueue` serializes background mutations and persists task summaries. It now also stores a credential-free transfer descriptor so eligible cross-server copy/move jobs can be rebuilt and safely retried after process death.
- Selection remains in the current Activity; the application clipboard is now persisted independently in SQLite, so Copy/Cut entries survive process death.

## Phases

1. **Architecture and UI foundation** — keep the existing Activity, API, repository, database, and navigation; extract a reusable Operations Center view and add a persisted app clipboard service using a forward-only SQLite migration. **Complete**
2. **Operations Center and Clipboard** — expose queued/running/history tasks, progress and pause/resume/cancel controls; persist Copy/Cut selections and validate paste targets. Retry is offered only for cross-server transfers with idempotent conflict handling; other mutation types need durable, operation-specific recovery rules.
3. **Advanced search and multi-selection filters** — operators `extension:`, `size:`, `type:`, `folder:`, and `date:` now filter OpenList results; selection supports video, subtitle, size, recent, and invert actions. **Complete**
4. **Favorites, recents, and file information** — folder, file and account favorites are available; long press removes a favorite. Recent folders and remote files have separate bounded local histories and are included in JSON backup/restore. Recent files are opened via their saved account connection. File details include a background folder-content/size scan with a 50,000-entry cap, plus copyable text and path/link actions.
5. **Smart rename and saved batch commands** — bulk prefix/suffix/replace/numbering previews and locally saved rename presets exist; reusable multi-step commands remain.
6. **Duplicate finder improvements** — cloud indexes group files by supplied content hash or normalized name+size and folders by name for review. Cloud rows include account/path/date/size, protected accounts cannot be selected, and deletion revalidates details before a queued destructive action. **No automatic deletion. Folder groups are name candidates, not verified identical contents.**
7. **Account comparison and cross-account transfers** — comparison uses indexed relative paths and sizes, reduces missing items to top-level paths, calculates indexed folder byte totals, then previews and confirms copying. Cross-server transfers recursively create/merge folders, paginate listings, skip same-size files, reject conflicts, check cancellation, and verify transferred sizes. Credential-free descriptors allow safe cross-server retries after a process restart. **Comparison only knows files present in each saved scan index.**
8. **Dashboard and quick actions** — the home screen now summarizes saved accounts, indexed files, active operations and favorites; recent video cards load from bounded database queries. A compact global action menu exposes folder creation, upload, paste, search, refresh, and accounts.
9. **File preview and classification suggestions** — images up to 20 MB are downsampled into a temporary in-app preview; video, audio, and PDF use Android handlers; TXT/JSON files up to 1 MB get an in-app preview. Current-folder video/series/subtitle classification is suggestion-only and can select candidates.
10. **Automation rules** — save extension/name rules, preview matches in the open folder, then confirm a queued copy/move; no automatic background mutation.
11. **Settings, notifications, and activity filters** — optional operation notifications can be enabled in Settings; logs support search, category filters, copy, clear, and share/export. Settings now include Arabic/English, dark/light, contrast, text and file-icon sizing, page size, reduced drawer motion, and operation notifications.
12. **Bulk export** — selected remote entries can be saved through Android's document picker as credential-free JSON, CSV or TXT.

Each phase builds before the next begins. Existing API endpoints and navigation remain the integration points; no new network client or backend is planned.

## Latest verification

- Fixed and built cloud duplicate selection/details/confirmation flow.
- Added a schema migration for saved retry descriptors; secrets are never placed in the descriptor.
- Added background paginated structured search for the current directory and stale-result suppression when the query changes.
- Added recent remote-file history, display controls, home summary cards, and queued create-folder/single-rename actions.
- The most recent successful build includes the settings and dashboard changes; installing/upgrading the existing app and launching it kept the app process alive with no database migration or fatal runtime exception.
- Cross-account preflight now checks every destination page before presenting conflicts, displays indexed folder sizes, preserves skipped cut items in the clipboard, and removes deleted cloud subtrees from the local index.
- Bulk rename and single rename now check every page in the source folder before queueing a mutation; duplicate target names and conflicts fail closed. Custom-extension multiselection is available.
- Log redaction now masks bearer authorization values, cookies, credential-like assignments, and token/key/password query parameters before storing log text.
- Expired directory-cache entries can be shown as explicitly offline/stale listings when OpenList is unreachable, and mutations invalidate every cached page of affected folders.
- Automatic reconnect keeps the last folder visible during reconnection; switching accounts clears the previous account's visible listing.
- Manual install/launch verification was clean after database migrations through schema version 9; the app process stayed alive and logcat had no fatal or SQLite schema errors. The Operations Center now filters all, active, failed/cancelled, and completed tasks while preserving overall counters; its build, install, and launch smoke check passed.
- Added credential-free JSON/CSV/TXT export for the current remote selection.
- Final `gradle assembleDebug` for this batch succeeded (all tasks up to date), then the APK installed and launched on the attached emulator. A screen capture confirmed the RTL settings page renders; no live OpenList mutation tests were run because no test account was selected.

## Latest additions

- Saved batch workflows: filter by extension or name, optionally rename (prefix/suffix/find-and-replace/numbering), then copy or move — every run previews conflicts first and aborts on any conflict.
- Auto-connect on app open now restores the last OpenList account and the last folder that was open, so the connection is saved and resumed across launches.
- Backup & restore card redesigned with the app's brand colors (dark green + gold gradient primary button), a brand accent strip, and a "Last backup" timestamp.

## Remaining work

- Upload/download and other same-server task recovery is not yet durable after process death; only eligible cross-server transfers can be reconstructed from saved descriptors.
- Grid/list and sorting already exist; grid density and more detailed settings are still limited. Folder compare size totals rely on the locally indexed subtree.
- Broader validation across narrow screens/RTL/English/network loss needs follow-up verification.
## Documentation entry point

For the current documentation map, see [docs/README.md](README.md). Technical references now include architecture, SQLite schema/migrations, OpenList API contract, security/privacy, test strategy, and development troubleshooting. This historical plan should be reconciled with current source and status before being used as an implementation instruction.
