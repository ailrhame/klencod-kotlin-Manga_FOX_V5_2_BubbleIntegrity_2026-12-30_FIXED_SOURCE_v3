package com.manga.fox

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

/** Optional external fallbacks. Network use remains explicitly opt-in and never replaces local Qwen. */
internal object MangaFoxExternalTranslation {
    data class Result(val text: String, val provider: String)

    @Volatile private var failure: String = "لم تبدأ خدمة الترجمة الخارجية بعد"

    fun lastFailure(): String = failure

    fun translate(context: Context, source: String, sourceLanguage: String = "zh"): Result? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val normalized = source.trim()
        if (normalized.isBlank()) {
            failure = "النص المرسل إلى خدمة الترجمة فارغ"
            return null
        }
        val language = normalizeSourceLanguage(sourceLanguage)
        if (language == null) {
            failure = "لغة المصدر غير مدعومة في الخدمات الخارجية: $sourceLanguage"
            return null
        }
        val failures = ArrayList<String>(2)

        if (prefs.getBoolean("external_libre_enabled", false)) {
            val base = (prefs.getString("external_libre_url", "") ?: "").trim().trimEnd('/')
            val cacheKey = cacheKey("libre:${base.lowercase(Locale.ROOT)}:$language", normalized)
            prefs.getString(cacheKey, null)?.takeIf(::isPlausibleArabic)?.let {
                failure = "استخدمت نتيجة LibreTranslate محفوظة للغة $language"
                return Result(it, "LibreTranslate · cache")
            }
            try {
                val translated = libreTranslateLongText(context, normalized, language)
                require(isPlausibleArabic(translated)) { "LibreTranslate أعاد نصاً لا يبدو ترجمة عربية مكتملة" }
                prefs.edit().putString(cacheKey, translated).apply()
                failure = "نجحت LibreTranslate · المصدر $language"
                return Result(translated, "LibreTranslate")
            } catch (error: Throwable) {
                failures.add("LibreTranslate: ${error.message ?: error.javaClass.simpleName}")
            }
        }

        if (prefs.getBoolean("external_mymemory_enabled", false)) {
            val cacheKey = cacheKey("mymemory:$language-ar", normalized)
            prefs.getString(cacheKey, null)?.takeIf(::isPlausibleArabic)?.let {
                failure = "استخدمت نتيجة MyMemory محفوظة للغة $language"
                return Result(it, "MyMemory · cache")
            }
            try {
                val translated = myMemoryTranslateLongText(context, normalized, language)
                require(isPlausibleArabic(translated)) { "MyMemory أعاد نصاً لا يبدو ترجمة عربية مكتملة" }
                prefs.edit().putString(cacheKey, translated).apply()
                failure = "نجحت MyMemory · المصدر $language"
                return Result(translated, "MyMemory")
            } catch (error: Throwable) {
                failures.add("MyMemory: ${error.message ?: error.javaClass.simpleName}")
            }
        }

        failure = when {
            failures.isNotEmpty() -> failures.joinToString(" · ").take(360)
            else -> "لم تُفعّل أي خدمة ترجمة خارجية"
        }
        return null
    }

    private fun normalizeSourceLanguage(value: String): String? = when (value.lowercase(Locale.ROOT).substringBefore('-')) {
        "zh" -> "zh"
        "ja" -> "ja"
        "ko" -> "ko"
        "en" -> "en"
        else -> null
    }

    private fun myMemoryLanguageTag(context: Context, language: String): String = when (language) {
        "zh" -> {
            val script = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREF_ZH_SCRIPT, "auto") ?: "auto"
            if (script.equals("Hant", ignoreCase = true)) "zh-TW" else "zh-CN"
        }
        "ja" -> "ja"
        "ko" -> "ko"
        "en" -> "en"
        else -> error("Unsupported source language")
    }

    private fun cacheKey(providerScope: String, source: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest((providerScope + "\u0000" + source).toByteArray(Charsets.UTF_8))
        val digest = bytes.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        return "ext_translation_$digest"
    }

    private fun libreTranslateLongText(context: Context, text: String, sourceLanguage: String): String {
        val chunks = splitUtf8Chunks(text, maxBytes = 3_500)
        require(chunks.isNotEmpty()) { "لم يتم استخراج مقاطع قابلة للترجمة إلى LibreTranslate" }
        val translated = ArrayList<String>(chunks.size)
        for ((index, chunk) in chunks.withIndex()) {
            val value = libreTranslate(context, chunk, sourceLanguage)
            require(isPlausibleArabic(value)) {
                "نتيجة LibreTranslate للمقطع ${index + 1}/${chunks.size} ليست عربية صالحة"
            }
            translated.add(value)
        }
        return translated.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun libreTranslate(context: Context, text: String, sourceLanguage: String): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val base = (prefs.getString("external_libre_url", "") ?: "").trim().trimEnd('/')
        require(base.startsWith("https://", true)) { "LibreTranslate يتطلب عنوان HTTPS صالحاً" }
        val payload = JSONObject()
            .put("q", text)
            .put("source", sourceLanguage)
            .put("target", "ar")
            .put("format", "text")
        val key = MangaFoxSecureSecretStore.get(context, MangaFoxApiProvider.LIBRE).orEmpty()
        if (key.isNotBlank()) payload.put("api_key", key)
        val response = request("$base/translate", "POST", payload.toString(), "application/json")
        return JSONObject(response).optString("translatedText", "").trim()
    }

    private fun myMemoryTranslateLongText(context: Context, text: String, sourceLanguage: String): String {
        val chunks = splitUtf8Chunks(text, maxBytes = 480)
        require(chunks.isNotEmpty()) { "لم يتم استخراج مقاطع قابلة للترجمة" }
        val languageTag = myMemoryLanguageTag(context, sourceLanguage)
        val translated = ArrayList<String>(chunks.size)
        for ((index, chunk) in chunks.withIndex()) {
            val value = myMemoryTranslateChunk(chunk, languageTag)
            require(value.isNotBlank()) { "أعاد MyMemory ترجمة فارغة للمقطع ${index + 1}/${chunks.size}" }
            require(isPlausibleArabic(value)) { "نتيجة MyMemory للمقطع ${index + 1} ليست عربية صالحة" }
            translated.add(value)
        }
        return translated.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun splitUtf8Chunks(text: String, maxBytes: Int): List<String> {
        require(maxBytes in 64..10_000) { "حد تقسيم UTF-8 يجب أن يكون بين 64 و10,000 بايت" }
        val result = ArrayList<String>()
        val current = StringBuilder()
        var currentBytes = 0
        var index = 0

        fun flushAt(boundary: Int? = null) {
            val value = current.toString()
            if (value.isEmpty()) return
            if (boundary != null && boundary in 0 until value.length) {
                val head = value.substring(0, boundary + 1).trim()
                val tail = value.substring(boundary + 1).trimStart()
                if (head.isNotEmpty()) result.add(head)
                current.clear()
                current.append(tail)
                currentBytes = tail.toByteArray(Charsets.UTF_8).size
            } else {
                value.trim().takeIf { it.isNotEmpty() }?.let(result::add)
                current.clear()
                currentBytes = 0
            }
        }

        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val charCount = Character.charCount(codePoint)
            val token = text.substring(index, index + charCount)
            val tokenBytes = token.toByteArray(Charsets.UTF_8).size
            require(tokenBytes <= maxBytes) { "محرف Unicode منفرد أكبر من حد الطلب" }
            if (currentBytes + tokenBytes > maxBytes) {
                val value = current.toString()
                val boundary = value.indexOfLast { it.isWhitespace() || it in "。！？!?؟，,、；;：:" }
                val natural = boundary >= value.length * 2 / 3
                flushAt(if (natural) boundary else null)
                if (currentBytes + tokenBytes > maxBytes) flushAt()
            }
            current.append(token)
            currentBytes += tokenBytes
            index += charCount
            if (currentBytes >= maxBytes * 3 / 4 && token.any { it in "。！？!?؟；;" }) flushAt()
        }
        flushAt()
        check(result.all { it.toByteArray(Charsets.UTF_8).size <= maxBytes }) { "خطأ داخلي في تقسيم UTF-8" }
        return result
    }

    private fun myMemoryTranslateChunk(text: String, sourceLanguageTag: String): String {
        require(text.toByteArray(Charsets.UTF_8).size <= 500) {
            "مقطع MyMemory تجاوز حد 500 بايت UTF-8"
        }
        val query = URLEncoder.encode(text, "UTF-8")
        val pair = URLEncoder.encode("$sourceLanguageTag|ar", "UTF-8")
        val response = request("https://api.mymemory.translated.net/get?q=$query&langpair=$pair", "GET", null, null)
        val root = JSONObject(response)
        val status = root.optString("responseStatus", "")
        require(status == "200") {
            root.optString("responseDetails", "MyMemory أعاد حالة $status")
        }
        return root.optJSONObject("responseData")?.optString("translatedText", "")?.trim().orEmpty()
    }

    private fun request(address: String, method: String, body: String?, contentType: String?): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 9000
            readTimeout = 12000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MangaFOX-Android/5.1")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (body != null) doOutput = true
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val payload = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "خدمة الترجمة أعادت HTTP $code: ${payload.take(180)}" }
            return payload
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Accept predominantly Arabic translations that retain a small amount of source-script
     * material (for example a Japanese sound effect or a CJK name the provider could not
     * transliterate). A blanket CJK/Latin rejection discarded otherwise useful mixed-script
     * Arabic translations. Foreign text is still bounded by the Arabic-letter ratio.
     */
    internal fun isPlausibleArabic(value: String): Boolean {
        if (value.isBlank()) return false

        var letterCount = 0
        var arabicCount = 0
        for (character in value) {
            if (!character.isLetter()) continue
            letterCount++
            if (character in '\u0600'..'\u06FF' ||
                character in '\u0750'..'\u077F' ||
                character in '\u08A0'..'\u08FF' ||
                character in '\uFB50'..'\uFDFF' ||
                character in '\uFE70'..'\uFEFF'
            ) {
                arabicCount++
            }
        }

        if (arabicCount < 2 || letterCount == 0) return false
        val arabicRatio = arabicCount.toDouble() / letterCount.toDouble()
        // Arabic must remain the dominant script; minority CJK/Latin names or sound effects
        // are tolerated, but a mostly untranslated source string is rejected.
        return arabicRatio >= 0.55
    }
}