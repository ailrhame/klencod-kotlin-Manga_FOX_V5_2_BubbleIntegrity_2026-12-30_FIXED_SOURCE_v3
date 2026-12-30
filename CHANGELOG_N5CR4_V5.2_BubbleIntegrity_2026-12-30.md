# Manga FOX V5.2.0 — Bubble Integrity Repair

**Date:** 2026-12-30  
**Base:** `Manga_FOX_V5_1_Hybrid_Phase1_2026-12-28_1798645586613.zip`

## Bubble grouping
- Removed proximity-only OCR line clustering. Two OCR candidates now join only when they share the same detected bubble identity or when the pixel mask proves both boxes touch the same connected balloon-fill component.
- Bubble identities are derived from connected-component bounds and pixel signatures, not region-list indices; two separate interiors inside one broad bright-region proposal remain distinct.
- Duplicate OCR candidates with conflicting known bubble IDs are retained separately.
- Added `bubbleId` to translation blocks and render lines, persisted it in translation-layer JSON, restored it for saved-layer rerendering, and grouped rendering by identity before erasure and Arabic typesetting.

## Bubble masks
- Added local fill-color estimation around the OCR text box. The mask now supports uniform pale, pastel, and dark fills when a trusted container region has already been detected.
- Added `containsInteriorNear` and `sharesInterior` to test actual flood-filled balloon background rather than trusting OCR-box proximity.
- Each candidate receives a component identity only after its own mask passes validation; unverified candidates remain independent and are never clustered by proximity.
- Preserved conservative failure behavior: when a trusted container or connected interior cannot be proven, the renderer remains confined to a narrow OCR-text area.
- Expanded bright-region proposals to include moderately saturated pastel fills while retaining component-size and page-margin rejection gates.

## Translation sources
- Corrected the pipeline documentation to match the implementation: Qwen GGUF and ML Kit Translation are on-device after their models are downloaded; OpenRouter, MyMemory, and configured LibreTranslate are optional network paths.
- MyMemory and LibreTranslate fallback support the project's OCR source languages: Chinese, Japanese, Korean, and English.
- LibreTranslate now splits long UTF-8 text into bounded 3,500-byte chunks; MyMemory retains its stricter 480-byte chunks under the documented 500-byte request ceiling.
- No unsupported Argos, OPUS-MT, or MADLAD runtime is claimed or exposed.

## Repository cleanup
- Removed the unreferenced `MangaFoxTranslation.kt` prototype. It was not part of the active pipeline and contained invalid top-level references (`this`, non-existent path helpers, and incompatible result access) that would prevent compilation.
- Updated Android version metadata to `versionCode 7`, `versionName 5.2.0`.

## Verification
- `python3 tools/verify_source.py`: PASS — 35 source assertions and 4 XML files.
- `python3 -m py_compile tools/verify_source.py`: PASS.
- `MangaFoxExternalTranslation.kt` compiled with `kotlinc` against minimal Android/JSON stubs: PASS.
- UTF-8 chunking tests using the actual private splitter: PASS — Japanese/Arabic 480-byte chunks and Japanese 3,500-byte chunks, no loss or reordering.
- Kotlin mask harness compiled against minimal Android-graphics stubs: PASS — white, pastel, and dark fill masks; same-balloon grouping; adjacent-balloon separation.
- Full Android Gradle build: blocked in this environment because Gradle 8.14 must be downloaded from `services.gradle.org` and DNS resolution fails (`UnknownHostException`).
- No APK/device visual test is claimed.
