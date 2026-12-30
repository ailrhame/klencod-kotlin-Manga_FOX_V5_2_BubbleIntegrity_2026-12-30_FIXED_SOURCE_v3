# Change Log — Manga FOX V5.1 Repository Audit Fix

**Date:** 2026-12-28
**Base:** `Manga_FOX_V5_1_TranslationPipeline_Repair_2026-12-27.zip`

## Applied changes

1. `MangaFoxExternalTranslation.isPlausibleArabic` no longer hard-rejects every Latin or CJK character. It now requires at least two Arabic letters and an Arabic-letter ratio of at least 55% of all letters. This accepts Arabic-dominant text containing a limited foreign-script name or sound effect, while rejecting predominantly untranslated source text.
2. `MainActivity.offerInterruptedOperationRecovery` now distinguishes a missing Accessibility service from a failed resume operation. The old branch was already null-safe; this is a diagnostic/UI clarity change, not a crash fix.
3. `MainActivity.addV5CoverRail` uses `عمل غير معروف` when an imported archive record has a blank work title. `workName` is a non-null Kotlin `String`; this prevents a blank card title, not an NPE.
4. `tools/verify_source.py` now verifies the mixed-script acceptance rule and records why several reported issues are already guarded in the current source.
5. `REPAIR_REPORT_AR_N5CR4_V5.1_2026-12-27.md` and the build-status report were updated to match the revised validation rule and current test results.

## Reviewed but not patched because the stated defect is not present

- Recovery `total == 0`: `MangaFoxOperationCheckpoint.read` already rejects an empty `inputs` array. The recovery dialog therefore cannot receive a valid empty-input checkpoint; the conditional division proposed in the review would not change the valid execution path.
- Qwen model-not-loaded guard: `translatePageContext` already calls `check(load(context)) { lastLoadFailure }` before using the model. `load` validates file presence, GGUF size/header and available RAM, catches load failures, and returns `false`; the caller wraps the operation in `runCatching` and reports the error. A suggested `lastLoadFailure != null` check would always be true because this property is a non-null `String`, disabling Qwen translation.
- Progress UI: `progressPercent` is `@Volatile`, and `homeUiTick` calls `refreshHomeIndicators()` on the main-thread `Handler` every 500 ms while the Activity is resumed. A new LiveData channel is not required to solve the described issue.
- Cover title NPE: `ChapterInfo.workName` and `Map` grouping keys are non-null `String` values. Blank values are now handled.
- Continue card NPE: `buildContinueCard` already uses `firstOrNull() ?: return null`; `ChapterInfo.id` is non-null, and archive loading rejects blank IDs.
- Null service toast NPE: the original safe-call result was checked, and `toast()` is a `MainActivity` method independent of the service reference. Only the message distinction was improved.

## Verification

- `python3 tools/verify_source.py`: PASS, 21 assertions; 4 XML files parsed.
- Exact Kotlin `isPlausibleArabic` function extracted from the modified source and compiled/executed: PASS, 9 cases.
- Kotlin UI/null-safety smoke test: PASS.
- ZIP integrity: PASS.
- `:app:assembleDebug`: not completed because the environment could not resolve `services.gradle.org` while downloading Gradle 8.14. No APK was produced or runtime-tested.
