# Manga FOX V5.1 — Hybrid Integration / Phase 1

**Date:** 2026-12-28  
**Base:** `Manga_FOX_V5_1_Repository_AuditFix_2026-12-28.zip`

## Implemented in this phase

### Explicit translation network policy
- Added `MangaFoxTranslationPolicy` with two states: `download_only` and `online_text`.
- The default is `download_only`, including for existing installations that do not yet have the preference key.
- Added a settings control to choose the policy explicitly.
- In `download_only`, page-context OpenRouter calls, per-bubble OpenRouter rescue calls, and LibreTranslate/MyMemory text fallback are blocked before invocation.
- Model-file downloads remain permitted; the policy concerns OCR/translation text only.
- Added the active policy to translation diagnostics.
- Provider enablement and stored API keys are preserved. Switching to `online_text` does not itself enable a provider; the existing provider opt-in and key checks still apply.

### Compatibility preserved
- Existing Qwen inference path is unchanged.
- Existing ML Kit translation fallback is unchanged.
- OCR recognizers, bubble geometry/masks, rendering, chapter capture, translation layers, archive schemas, and recovery checkpoints are unchanged.
- No model is downloaded automatically by this phase.

## Verification

- `python3 tools/verify_source.py`: PASS — 24 source assertions; 4 XML files parsed.
- `MangaFoxTranslationPolicy.kt` compiled with `kotlinc` against minimal Android API stubs: PASS.
- Full `:app:assembleDebug`: NOT RUN TO COMPLETION. Gradle 8.14 distribution download failed because this environment could not resolve `services.gradle.org` (`UnknownHostException`). No APK was produced.

## Not yet implemented

- OPUS-MT and MADLAD-400 runtime adapters and their verified model packages.
- Resumable optional model-package downloader UI for those engines.
- Actual four-way Qwen/OPUS/MADLAD/Hybrid inference comparison.

This phase intentionally does not label OPUS-MT or MADLAD as installed or executable. Their runtime integration must be completed before exposing a download action that claims the models can translate on-device.
