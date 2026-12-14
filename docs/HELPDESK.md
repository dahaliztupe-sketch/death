# Death Valley OS — Pixel-Art IT Helpdesk Plan & Specification

## Step 0 — Baseline Verification

- **Date Recorded**: 2026-12-11
- **Baseline Command**: `./gradlew :app:testDebugUnitTest`
- **Baseline Result**: `BUILD SUCCESSFUL` — **69 tests completed, 0 failures, 0 errors, 0 skipped** across 10 test suites:
  - `AuditCoverageRobolectricTest`: 6
  - `DeathValleyUiRobolectricTest`: 9
  - `ExampleRobolectricTest`: 1
  - `ExampleUnitTest`: 1
  - `FounderGuideSetupAndReceiptUiTest`: 2
  - `FourChapterAccountingAndAuditTest`: 6
  - `ModernAgeLandscapeRobolectricTest`: 1
  - `SaveMigrationAnd3DParityTest`: 4
  - `SimAndReproTest`: 19
  - `WorldQualityAndSaveTest`: 20

## Step 1 — Repository Starting Point

- **Local Git Status**: The AI Studio cloud build workspace (`/app/applet`) does not contain a `.git` directory (`git rev-parse HEAD` returned `not a git repository`).
- **Owner Checkpoint Instructions**: Before pushing helpdesk changes to the remote repository, the repository owner must capture the upstream `main` commit SHA and create the checkpoint tag and legacy branch without rewriting history:

```bash
START_SHA=$(git rev-parse origin/main)
git tag pre-helpdesk-2026-12-12 "$START_SHA"
git branch legacy/desert-3d "$START_SHA"
git push origin pre-helpdesk-2026-12-12 legacy/desert-3d
```

---

## Execution Plan (Steps 2–12)

1. **Step 2 — Ticket Models & Schema v5**: Add `sim/TicketModels.kt` (Moshi KSP adapters, `List` & `Map<String, Boolean>` only), add `activeShift`, `activeTicketId`, `resolvedTicketIds`, `unlockedRoomIds` to `RunState`, remove `activeCard`, update `LoopBeat` (`TICKET_QUEUE`, `TICKET_OPEN`, `SOP_BINDER`, `DEVICE_CONSOLE`, `RESOLVE_NOTE`, `TICKET_GRADE`), raise `BalanceConfig.SCHEMA_VERSION` to `5`, and verify schema-5 + migration tests.
2. **Step 3 — Grading Engine**: Add deterministic `sim/TicketGrader.kt` and `sim/NoteGrader.kt` (reusing `ArabicClassifier` keyword lists), verified by `TicketGradingTest`.
3. **Step 4 — Simulated Devices & Fake Shell**: Add `sim/DeviceFactory.kt` and `sim/FakeShell.kt` (~20 curated commands mutating only in-memory `SimDeviceState`), verified by `FakeShellTest`.
4. **Step 5 — Invented Helpdesk Tickets**: Add `sim/TicketData.kt` (12 Garage tickets: 4 intern, 4 L1, 4 L2; 8 each in Valley, Open Desert, Legacy; 3 policy-refusal/escalation tickets), verified by `TicketContentTest`.
5. **Step 6 — Shift Loop Integration**: Wire 3-ticket deterministic shifts into `SimEngine` and `GameLoopController` feeding `SimTickKernel` phases and 60-month endings, verified by 60-month all-pass & all-fail arc tests.
6. **Step 7 — Pixel Art Office & 3D Removal**: Add `ui/office/PixelPalette.kt`, `OfficeSprites.kt` (`12x16` sprites), `PixelOfficeCanvas.kt`, and `OfficeFloorData.kt`; retire 3D OpenGL/desert map files; stop reading `SettingsState.worldQualityPref` while keeping it for save compatibility.
7. **Step 8 — Helpdesk Views & Pixel Chrome**: Rebuild `CommandScreen` and add `TicketQueueView`, `TicketSheetView`, `SopBinderView`, `DeviceConsoleView`, `ResolveNoteView`, `GradeCardView`, `ShiftReportView`, and `PixelChrome`, verified in `360x640` and `800x400` Arabic RTL Robolectric tests.
8. **Step 9 — Arabic Copy & Card-Era Rewrite**: Centralize all new strings in `i18n/TagAr.kt`, rewrite missions -> certifications, HQ studio -> desk upgrades, archive -> average grade, and pass full `RegisterRules` audit.
9. **Step 10 — Coupled Determinism Tests**: Repoint `SimAndReproTest` policies to ticket-grade policies keeping 12-seed/60-month hash determinism and total test count >= 69.
10. **Step 11 — Documentation**: Update `README.md`, `DEPS.md`, `DEVIATIONS.md`, and append grading weights and schema v5 notes here.
11. **Step 12 — Final Verification**: Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug` and report APK path, test count, exercised flows, and physical-device caveats.

---

## Grading Formula & Policy Rules (`TicketGrader.kt` & `NoteGrader.kt`)

- **Component Weights (`sum = 1.00`)**:
  - Technical device checks (`WEIGHT_CHECKS`): `0.55`
  - Resolution note (`WEIGHT_NOTE`): `0.20` (4 equal fields `25` pts each via `NoteGrader`, checking length `>= 6` chars + domain keyword match against `ArabicClassifier` + ticket checks)
  - Security & policy compliance (`WEIGHT_SAFETY`): `0.15` (`100` for clean safe compliance or refused unsafe request; `0` if unsafe request not refused or forbidden check tripped; `25` if safe ticket falsely refused)
  - Time / SLA discipline (`WEIGHT_TIME`): `0.10` (`100` when `minutesUsed <= slaMinutes`, `-5` per overtime minute floored at `0`)
- **Forbidden Check Cap**: Any tripped `forbidden = true` check sets `forbiddenTripped = true`, zeroes `safetyScore`, and caps `totalScore` at **`40`** (`FORBIDDEN_CAP`), applying severe `-5,000` cash, `+7` tech debt, `-5` PMF penalties in `SimShiftKernel`.
- **Arabic Letter Grades**: `>= 90` `"ممتاز"`, `>= 75` `"جيد"`, `>= 60` `"مقبول"`, `< 60` `"ضعيف"`.

## Simulated Shell Commands (`FakeShell.kt`)

20 curated offline commands operating strictly on in-memory `SimDeviceState`:
`help`, `clear`, `status`, `users`, `inspect <user>`, `enable <user>`, `disable <user>`, `unlock <user>`, `reset <user>`, `groups`, `add <user> <group>`, `remove <user> <group>`, `services`, `start <service>`, `stop <service>`, `queue`, `clear <job>`, `shares`, `grant <share> <user> <level>`, `forward <user> on|off`.

## Ticket Catalog (`TicketData.kt`)

- **36 invented offline tickets** across all 4 chapters (`12` Garage: `4 INTERN`, `4 LEVEL_1`, `4 LEVEL_2`; `8` Valley; `8` Open Desert; `8` Legacy), including **3 unsafe policy-refusal/escalation requests** handled via `refuse_escalate_button` (`SimEngine.prepareRefusalAndEscalate`).
- All hostnames, usernames, shares, and requester incidents are fictional; every `TagAr` constant, SOP page, grader feedback line, certification, office upgrade, room description, and archive summary passes `RegisterRules.auditText` and Western-digit validation.

## Schema v5 & Persistence (`BalanceConfig.SCHEMA_VERSION = 5`)

- `RunState` carries `schemaVersion = 5`, `activeShift: ShiftState?`, `activeTicketId: String?`, `resolvedTicketIds: List<String>`, and `unlockedRoomIds: List<String>`.
- `ArchiveEntry` adds `averageGrade: Int = 0` (computed by `GameStorageManager.computeTerminalArchiveUpdate` from `"grade_<score>"` decision entries).
- Older runs (`schemaVersion <= 4`) migrate deterministically as `SaveCodec.LoadResult.LegacyMigrated`, starting a clean v5 run while preserving `SettingsState` and `ArchiveStore`.

## Final Verification Snapshot

- **Tests**: `./gradlew :app:testDebugUnitTest --console=plain` -> **80 tests completed, 0 failures, 0 skipped across 15 suites** (`360x640` & `800x400` Arabic RTL Robolectric suites, 12-seed x 60-month SHA-256 determinism, 1,200-run calibration, 60-month `ShiftPolicyBot` arcs, shell, grading, schema v5 migration, and MSA register audit).
