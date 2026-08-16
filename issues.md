# Expense Tracker — issues found before APK release

## App structure reviewed

- **Platform:** Kotlin Android app using Jetpack Compose and Material 3.
- **Storage:** Room database (`expenses`) for transactions; DataStore for currency/theme/first-run state.
- **Presentation:** one `ExpenseViewModel`, five bottom-navigation screens (Dashboard, History, Calendar, Reports, Settings), shared add/edit and delete dialogs.
- **File features:** CSV/PDF export through `FileProvider`; JSON and raw SQLite database backup/restore through Android's Storage Access Framework.

## Release blockers

### 1. The project is not reproducibly buildable from a clean checkout

**Evidence:** There is no checked-in `gradlew`, `gradlew.bat`, or `gradle/wrapper/` directory. `build-debug.log` also records a failed build because `ANDROID_HOME` / `local.properties` was not configured.

**Impact:** A developer or CI machine cannot reliably produce the debug APK or release APK. This must be fixed and validated before release.

**Fix:** Generate and commit the Gradle wrapper; document only SDK setup (or provide a non-committed `local.properties` template); make CI run `./gradlew :app:assembleDebug` and `:app:assembleRelease`.

### 2. Release signing is incomplete and will fail unless private environment values and a keystore are supplied

**Evidence:** `app/build.gradle.kts` configures the release build to use `my-upload-key.jks` by default, but that keystore is absent. Passwords and key alias depend on environment variables, while the expected alias is hard-coded as `upload`.

**Impact:** `assembleRelease` cannot create a signed installable APK/AAB in the current checkout.

**Fix:** Keep the upload keystore out of source control, but add secure CI/Android Studio signing instructions and validate a signed release build. Fail early with a clear Gradle message when signing values are absent.

### 3. Raw SQLite restore invalidates the database used by the live ViewModel

**Evidence:** `BackupUtils.restoreDatabaseFileFromStream()` closes and resets the Room singleton, then opens a new instance. `ExpenseViewModel` and its repository retain the DAO from the old, closed Room instance.

**Impact:** After importing a `.db` backup, existing flows may stop updating and later add/edit/delete operations can fail against a closed database. The UI currently reports success without recreating the activity/ViewModel.

**Fix:** Prefer a supported logical import (validated JSON) over replacing the live database file. If raw database restore remains, run it off the UI thread, verify compatibility, then restart/recreate the app process and rebuild all database-dependent objects before allowing further actions.

### 4. JSON restore can irreversibly erase data and has no validation/transactional safety

**Evidence:** `ExpenseViewModel.restoreBackup()` runs `deleteAll()` followed by `insertAll()` as separate operations. `parseJsonBackup()` silently returns an empty or partial list if any parsing error occurs, and imported content is not schema/version validated.

**Impact:** A malformed, incompatible, or interrupted import can leave the user with a partially restored database or no data.

**Fix:** Parse and validate the complete backup first, show a replace/merge confirmation and backup reminder, then perform the replace in one Room transaction. Include a backup schema version and explicit error details.

## High-priority functional issues

### 5. Editing an expense overwrites its original `createdAt` timestamp

**Evidence:** `updateExpense()` creates a new `Expense` without passing the old `createdAt`; the data class default is the current time. Room `@Update` writes that new value.

**Impact:** Audit/history metadata becomes incorrect after every edit.

**Fix:** Pass the original entity to the update method or preserve its `createdAt` when constructing the updated object.

### 6. First launch inserts random sample transactions into the user's real ledger

**Evidence:** On first run, `ExpenseViewModel` calls `seedSampleData()` and then marks first run complete. The sample records look like genuine expenses and are stored in the production Room database.

**Impact:** Totals, reports, exports, and backups are wrong before the user adds anything. An app termination during seeding can also cause duplicated sample records on next launch because the completion marker is set only afterwards.

**Fix:** Remove automatic sample seeding from production. If a demo is needed, make it an explicit, clearly labelled opt-in action and insert/mark completion atomically.

### 7. Backup/export and report generation perform disk I/O on the main thread

**Evidence:** Settings activity-result callbacks directly call synchronous database copy/JSON methods; Reports button callbacks directly generate PDF/CSV. These methods copy files, serialize potentially all expenses, or draw/write a PDF.

**Impact:** Large datasets can freeze the UI and trigger Android "app isn't responding" behavior on a phone.

**Fix:** Move all file/database/PDF/CSV work to `Dispatchers.IO`, expose progress and errors to the UI, and prevent duplicate taps while work is running.

### 8. Database file backups are not a safe concurrent snapshot

**Evidence:** The raw `.db` export checkpoints WAL then copies only the primary database file while the app remains able to write to it. It does not use a consistent SQLite backup API/transaction nor copy a matching WAL/SHM snapshot.

**Impact:** An exported `.db` can be inconsistent or unusable when a transaction races with export.

**Fix:** Use logical JSON backup as the supported format, or implement a properly coordinated SQLite backup/snapshot while database writes are blocked. Verify every export by opening it before presenting success.

### 9. Monthly report chart omits days 29–31

**Evidence:** `ReportsScreen` creates only `Wk 1` through `Wk 4`, each covering seven days. The monthly total includes the entire month, but the period chart excludes the remaining days.

**Impact:** The monthly chart does not reconcile with the total, especially in every month longer than 28 days.

**Fix:** Add a fifth/final partial week, or group by actual calendar weeks and label them correctly.

### 10. Expense category is incorrectly derived from the free-text note

**Evidence:** `AddEditExpenseDialog` offers payment-method selection but no category picker. On save it supplies `trimmedNote.take(30)` as `category`.

**Impact:** Category filtering and category charts fragment into arbitrary note text; the enum of valid categories is effectively unused.

**Fix:** Add a required category selector using `ExpenseCategory`, preserve it during edit, and save the selected category separately from the description.

## Quality and APK-readiness gaps

### 11. Test coverage is effectively placeholder-only

**Evidence:** Unit coverage is `2 + 2 = 4`; the Robolectric test only checks the app name; the instrumented test is the default template. No tests cover CRUD, updates, filters, date calculations, backup restore, exports, navigation, or configuration changes.

**Impact:** Regressions in core money data and phone flows will reach the APK unnoticed.

**Fix:** Add Room/ViewModel unit tests, backup parser/restore tests, and device/emulator Compose tests for add/edit/delete, filters, exports, dark mode, rotation, and small-screen/keyboard behavior.

### 12. The app has no demonstrated device build/test result yet

**Evidence:** The available recorded Gradle build failed at SDK discovery. During this audit a build was started with the workspace SDK path, but it exceeded the available command window before completing, so no successful APK or test result can be claimed.

**Impact:** Compile errors, manifest merge problems, and runtime behavior on an actual phone remain unverified.

**Fix:** Complete a clean debug build, install on at least one API 24+ physical device/emulator, run the critical-path test matrix, then produce and install a signed release APK/AAB.

## Recommended resolution order

1. Make builds/signing reproducible (issues 1–2) and obtain a successful debug build.
2. Protect user data: replace unsafe restore/backup paths (issues 3–4, 7–8).
3. Correct ledger behavior and reporting (issues 5–6, 9–10).
4. Add tests and complete phone/release verification (issues 11–12).

## Audit scope

This is a static code and build-configuration audit. No source code was changed. The previous build log was inspected; it failed due to missing SDK configuration. A build reattempt using the workspace SDK did not finish within the command time limit, so this document deliberately does not claim that the app currently compiles or runs on a phone.
