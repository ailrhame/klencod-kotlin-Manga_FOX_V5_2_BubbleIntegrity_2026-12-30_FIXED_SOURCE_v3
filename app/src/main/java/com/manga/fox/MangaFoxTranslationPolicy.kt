package com.manga.fox

import android.content.Context

/**
 * Privacy boundary for translation requests.
 * DOWNLOAD_ONLY permits model-file downloads but never sends OCR text to a remote translator.
 * ONLINE_TEXT requires an explicit user selection and the provider's own opt-in/key settings.
 */
internal object MangaFoxTranslationPolicy {
    const val PREF_KEY = "translation_network_policy_v1"
    const val DOWNLOAD_ONLY = "download_only"
    const val ONLINE_TEXT = "online_text"

    fun current(context: Context): String {
        val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_KEY, DOWNLOAD_ONLY)
        return if (stored == ONLINE_TEXT) ONLINE_TEXT else DOWNLOAD_ONLY
    }

    fun allowsRemoteText(context: Context): Boolean = current(context) == ONLINE_TEXT

    fun set(context: Context, policy: String) {
        require(policy == DOWNLOAD_ONLY || policy == ONLINE_TEXT) { "سياسة اتصال غير معروفة" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(PREF_KEY, policy).apply()
    }

    fun label(context: Context): String = when (current(context)) {
        ONLINE_TEXT -> "اتصال الإنترنت مسموح للنصوص عند تفعيل مزود ترجمة"
        else -> "تنزيل النماذج فقط · لا تُرسل نصوص الصفحات إلى الإنترنت"
    }
}
