# Manga FOX V5.1 — Bubble Translation / Rendering Repair

## Changes

### 1. Translation quality gate
- Strengthened the cloud page-context and local Qwen prompts to reconstruct Arabic sentence order instead of following source-language word order.
- Explicitly checks subject/object, pronouns, negation, questions, and conditional meaning.
- Requires proper names to be transliterated into Arabic rather than left as Latin words.
- The local Qwen acceptance gate rejects remaining Latin words of two or more letters. The shared source-residue gate applies the same rule to CJK and non-CJK source translations.

### 2. Overlapping translated text
- `drawTranslatedLines` now consolidates OCR translation rows that share the exact same speech-bubble container.
- The rows are ordered top-to-bottom and right-to-left, their Arabic text is reflowed once, and the original OCR glyph rectangles are erased before any Arabic is drawn.
- Nearby bubbles are not merged based only on proximity or intersection.

### 3. Bubble boundary preservation
- A detected pixel contour remains the preferred clipping boundary.
- A validated container rectangle is used only when it contains the complete source region and stays within the existing page-area limit.
- If neither a reliable contour nor a trusted container exists, rendering falls back to a small OCR-bounds expansion instead of a speculative large rectangle.

### 4. Source glyph residue
- Increased the source-text erasure padding modestly.
- Reduced the interior exclusion margin and expanded antialias-fringe recovery from a 2-pixel to a 3-pixel neighborhood.
- Erasure remains constrained by the detected bubble mask when one is available.

## Files changed
- `app/src/main/java/com/manga/fox/MainActivity.kt`
- `app/src/main/java/com/manga/fox/MangaFoxLocalLlm.kt`

## Verification
- Source-level checks confirmed the new render grouping, two-pass erase-then-draw flow, mask clipping, stricter Latin-residue gate, and updated translation prompts are present.
- ZIP integrity is checked after packaging.
- Android Gradle build was attempted with `./gradlew :app:assembleDebug --offline --no-daemon`; it could not start because Gradle 8.14 is not cached and `services.gradle.org` is unreachable in this environment (`UnknownHostException`).
- No APK build or on-device visual test is claimed. Visual validation still requires running representative original manga pages through the app.
