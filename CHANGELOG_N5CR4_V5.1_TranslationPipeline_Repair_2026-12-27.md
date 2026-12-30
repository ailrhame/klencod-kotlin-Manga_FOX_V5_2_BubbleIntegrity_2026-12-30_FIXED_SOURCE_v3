# Manga FOX V5.1 — Translation Pipeline Repair

Date: 2026-12-27

## Changes

### OCR and diagnostics
- Added engine/stage-specific error logging for ML Kit OCR calls.
- Added page-level OCR diagnostics: source bitmap dimensions, requested/detected language, recognizers used, OCR candidate/block counts, detected character count, verified bubble bounds, generated masks, and OCR error count.
- Added translation-layer inspection to the translation diagnostics screen. It checks the latest eight layer JSON files and reports valid/missing/corrupt files, record count, and non-empty translated records.
- Added the actual SharedPreferences XML path and current source-language/Qwen-quality values to the diagnostic output.

### Source language
- Kept the four recognizers already provided by this build: Latin, Japanese, Korean, and Chinese.
- Explicitly reports that Arabic OCR is not bundled. Arabic remains the translation target in this build; setting Arabic as the source does not create an Arabic OCR engine.

### Local Qwen
- Added GGUF signature/file validation and the model-specific available-RAM threshold to the diagnostic screen.
- Reduced batching budgets to fit the existing 2048-token llama.cpp context more conservatively.
- Split an oversized OCR bubble into ordered segments before inference. The original bubble is returned only when every expected segment has a valid Arabic translation.
- Added segment-count/order verification during result assembly, preventing partial segment maps from being treated as complete translations.
- Added character-reference data to the smaller-model prompt as well as the glossary.
- Corrected invalid escaped JSON quoting in the per-bubble retry prompt.
- Added one narrowly scoped recovery parse for model output that incorrectly escapes the outer JSON quotes.
- Rejected remaining Latin letters in Qwen Arabic output validation, in addition to the existing CJK residue, repetition, and minimum-Arabic checks.

### External translation fallback
- Expanded explicitly enabled LibreTranslate/MyMemory fallback from Chinese-only to all four OCR source languages: Chinese, Japanese, Korean, and English.
- Kept Arabic as the target language.
- Kept MyMemory request chunks below 500 UTF-8 bytes (480-byte chunk target) without splitting Unicode code points; Chinese source uses `zh-CN` or `zh-TW` according to the simplified/traditional script setting.
- Tightened fallback-result validation to reject CJK and Latin script residue and require a stronger Arabic-letter share.
- Preserved provider/HTTP failure details for display in diagnostics.

### Bubble geometry and rendering
- Kept uncertain/guessed rectangles out of the trusted speech-bubble container field.
- Rebuilt the pixel mask using the union of every OCR line in a shared balloon so that a mask derived from the first line does not protect text pixels on later lines.
- Kept one reflowed translated paragraph per exact verified balloon group and clip rendering to the detected contour when a pixel mask is available.
- Kept conservative text-region clipping when no reliable balloon contour is available; no guessed expanded rectangle is promoted to a verified balloon.

### Fonts and checkpoint
- Kept Arabic glyph-coverage validation in font restore/import/download/selection paths.
- Exposed the actual private checkpoint path and current read/save status in diagnostics.
- Kept checkpoint writes synchronized, flushed, fsynced, and atomically replaced where the filesystem supports atomic moves, with a replacement-file fallback.

### QA tooling
- Added `tools/verify_source.py`, a standard-library-only source-integrity check.

## Existing behavior preserved
- Existing screens, features, OCR language engines, local Qwen selection/download, online provider opt-ins, chapter capture, layer editing, and archive/session data formats remain in the project.
- No model files, API keys, or provider credentials are embedded in the source archive.
