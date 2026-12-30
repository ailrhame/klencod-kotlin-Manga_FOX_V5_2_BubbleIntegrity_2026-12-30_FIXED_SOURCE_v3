# حالة البناء والاختبارات — Manga FOX V5.2.0

## فحوص المصدر
- `python3 tools/verify_source.py`: PASS — 35 فحص مصدر وقراءة 4 ملفات XML.
- `python3 -m py_compile tools/verify_source.py`: PASS.
- `MangaFoxExternalTranslation.kt` تجمّع بواسطة `kotlinc` ضد stubs مصغرة لـ Android Context وJSON: PASS.
- اختبار تقسيم UTF-8 للدوال الفعلية عبر reflection: PASS — نص ياباني وعربي ضمن 480 بايت، ونص ياباني طويل ضمن 3,500 بايت؛ لم تُفقد المحارف ولم تتغير ترتيبها.
- Kotlin mask harness باستخدام stubs مصغرة لواجهات Android Graphics: PASS.
  - قناع فقاعة بيضاء: PASS.
  - قناع فقاعة باستيل: PASS.
  - قناع فقاعة داكنة عند توافر حدود حاوية موثوقة: PASS.
  - دمج سطرين من الفقاعة نفسها: PASS.
  - فصل فقاعتين متجاورتين: PASS.

## فحص بناء Android
- الأمر: `./gradlew :app:assembleDebug --no-daemon`.
- النتيجة: NOT COMPLETED.
- السبب: Gradle Wrapper يحتاج تنزيل Gradle 8.14 من `services.gradle.org`، لكن DNS أعاد `UnknownHostException`.
- لم يتم إنتاج APK، ولم يتم الادعاء باجتياز ترجمة Android الكاملة.

## حدود التحقق
- اختبار القناع الاصطناعي يتحقق من خوارزمية `MangaFoxBubbleMask` بعد تجميعها ضد stubs؛ لا يحل محل Android SDK أو اختبار صور مانجا فعلية.
- يلزم اختبار بصري على صفحات فعلية تتضمن فقاعات بيضاء وملونة وداكنة وفقاعات مفتوحة/شائكة، لأن اكتشاف الحاويات ما زال يعتمد على مقترحات المناطق البكسلية وقرائن OCR.
- المصادر المحلية: Qwen GGUF بعد تنزيل ملف النموذج، وML Kit بعد تنزيل نموذج اللغة. المصادر الشبكية الاختيارية: OpenRouter المجاني، MyMemory، وLibreTranslate بخادم HTTPS مضبوط.
