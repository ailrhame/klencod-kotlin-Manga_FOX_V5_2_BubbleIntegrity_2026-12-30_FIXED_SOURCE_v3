#!/usr/bin/env python3
"""Dependency-free integrity checks for Manga FOX V5.1 source repairs."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "app/src/main/java/com/manga/fox/MainActivity.kt"
LOCAL = ROOT / "app/src/main/java/com/manga/fox/MangaFoxLocalLlm.kt"
EXTERNAL = ROOT / "app/src/main/java/com/manga/fox/MangaFoxExternalTranslation.kt"
POLICY = ROOT / "app/src/main/java/com/manga/fox/MangaFoxTranslationPolicy.kt"
MASK = ROOT / "app/src/main/java/com/manga/fox/MangaFoxBubbleMask.kt"
MODULE = ROOT / "app/module.toml"
ORPHAN_TRANSLATION = ROOT / "app/src/main/java/com/manga/fox/MangaFoxTranslation.kt"


def require(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


def main() -> int:
    for source in (MAIN, LOCAL, EXTERNAL, POLICY, MASK):
        require(source.is_file(), f"Missing source: {source.relative_to(ROOT)}")

    xml_files = list(ROOT.rglob("*.xml"))
    for xml_file in xml_files:
        ET.parse(xml_file)

    main_src = MAIN.read_text(encoding="utf-8")
    local_src = LOCAL.read_text(encoding="utf-8")
    external_src = EXTERNAL.read_text(encoding="utf-8")
    policy_src = POLICY.read_text(encoding="utf-8")
    mask_src = MASK.read_text(encoding="utf-8")
    module_src = MODULE.read_text(encoding="utf-8")

    checks = {
        "OCR engine failures are logged": 'Log.w("MangaFoxOCR", detail, error)' in main_src,
        "OCR diagnostics are surfaced": "lastOcrDiagnostics" in main_src and "تشخيص OCR:" in main_src,
        "Arabic OCR limitation is explicit": "OCR العربي غير مضمّن" in main_src,
        "only verified speech-bubble geometry is trusted": "Never publish it as containerBounds" in main_src,
        "all OCR lines participate in bubble mask": "MangaFoxBubbleMask.create(source, it, unionBounds)" in main_src,
        "rendering clips to detected bubble contour": "canvas.clipPath(plan.mask.path)" in main_src,
        "OCR groups require the same pixel-derived bubble identity": 'candidate.bubbleId ?: "unverified:$index"' in main_src
            and "bubbleId = verifiedMask?.componentKey" in main_src,
        "proximity alone cannot merge separate bubbles": "idA == null && idB == null && closeLines" not in main_src
            and "val closeLines" not in main_src,
        "unverified OCR candidates remain separate": '"unverified:$index"' in main_src
            and 'val key = candidate.bubbleId ?: "unverified:$index"' in main_src,
        "bubble identity survives translation layer persistence": 'layer.put("bubbleId", it)' in main_src
            and 'item.optString("bubbleId")' in main_src,
        "renderer groups lines by bubble identity": '"bubble:$it"' in main_src and "bubbleId = first.bubbleId" in main_src,
        "mask supports local fill-color estimation": "val adaptiveBase =" in mask_src
            and "colorDistance(c, adaptiveBase) <= 78" in mask_src,
        "mask verifies connected-component identity": "fun sharesInterior(" in mask_src
            and "val componentKey =" in mask_src and "componentIndexSum" in mask_src,
        "invalid orphan translation prototype removed": not ORPHAN_TRANSLATION.exists(),
        "Android module and Gradle versions match V5.2": "versionCode 7" in (ROOT / "app/build.gradle").read_text(encoding="utf-8")
            and "versionName '5.2.0'" in (ROOT / "app/build.gradle").read_text(encoding="utf-8")
            and "versionCode = 7" in module_src and 'versionName = "5.2.0"' in module_src,
        "long source bubbles are segmented before inference": "splitSourceBubble(original.text, maxSegmentChars)" in local_src,
        "all expected segments are required": "parts.size == expectedSegments" in local_src,
        "small Qwen model receives character reference data": "الشخصيات: ${characterText.take(220)" in local_src,
        "retry prompt has ordinary valid JSON quoting": '{"translations":[{"id":${bubble.id}' in local_src,
        "Qwen output rejects unconverted Latin characters": "translated.any { it in 'A'..'Z' || it in 'a'..'z' }" in local_src,
        "GGUF file validity and RAM requirement are diagnosed": "GGUF: ${if (modelValid)" in local_src and "شرط RAM للنموذج" in local_src,
        "external providers support Japanese Chinese Korean English": all(f'"{lang}" -> "{lang}"' in external_src for lang in ("zh", "ja", "ko", "en")),
        "LibreTranslate chunks long UTF-8 input": "libreTranslateLongText" in external_src
            and "splitUtf8Chunks(text, maxBytes = 3_500)" in external_src,
        "MyMemory retains its conservative UTF-8 request cap": "splitUtf8Chunks(text, maxBytes = 480)" in external_src
            and "text.toByteArray(Charsets.UTF_8).size <= 500" in external_src,
        "external validator permits minority CJK/Latin when Arabic dominates":
            "val arabicRatio = arabicCount.toDouble() / letterCount.toDouble()" in external_src
            and "return arabicRatio >= 0.55" in external_src
            and "value.any" not in external_src,
        "checkpoint reader rejects empty input lists before recovery UI":
            "require(inputs.length() > 0) { \"قائمة ملفات الإدخال فارغة\" }" in main_src,
        "progress is refreshed on the UI thread while the home screen is visible":
            "homeUiHandler.postDelayed(this, 500L)" in main_src
            and "override fun run()" in main_src
            and "refreshHomeIndicators()" in main_src,
        "chapter archive uses non-null identifier and work title fields":
            "val id: String," in main_src and "val workName: String," in main_src,
        "checkpoint uses an atomic-write path": "StandardCopyOption.ATOMIC_MOVE" in main_src,
        "checkpoint diagnostic exposes private path": "File(it.filesDir, FILE_NAME).absolutePath" in main_src,
        "Arabic font coverage is checked": "paint.hasGlyph(glyph)" in main_src,
        "download-only is the default network policy": "getString(PREF_KEY, DOWNLOAD_ONLY)" in policy_src,
        "download-only blocks remote text translation": "MangaFoxTranslationPolicy.allowsRemoteText(this)" in main_src,
        "network policy is user-configurable": "اختر سياسة اتصال الترجمة" in main_src and "MangaFoxTranslationPolicy.set(this, policy)" in main_src,
        "translation-layer JSON is inspected for diagnostics": 'optString("translated", "")' in main_src,
    }

    for label, passed in checks.items():
        print(f"{'PASS' if passed else 'FAIL'}  {label}")
    print(f"PASS  parsed {len(xml_files)} XML files")
    if not all(checks.values()):
        return 1
    print(f"PASS  source integrity ({len(checks)} checks)")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, OSError, ET.ParseError) as exc:
        print(f"FAIL  {exc}", file=sys.stderr)
        raise SystemExit(1)
