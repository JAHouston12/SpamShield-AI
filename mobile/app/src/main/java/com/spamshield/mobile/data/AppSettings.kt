package com.spamshield.mobile.data

import android.content.Context
import com.spamshield.mobile.BuildConfig

/** Tiny SharedPreferences wrapper so the demo server URL can be changed without rebuilding. */
class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("spamshield", Context.MODE_PRIVATE)

    var apiUrl: String
        get() = prefs.getString(KEY_API_URL, null) ?: BuildConfig.DEFAULT_API_URL
        set(value) = prefs.edit().putString(KEY_API_URL, ApiClient.normalizeBaseUrl(value)).apply()

    /** When true the app never touches the network (used for flaky Wi-Fi during a live demo). */
    var offlineMode: Boolean
        get() = prefs.getBoolean(KEY_OFFLINE, false)
        set(value) = prefs.edit().putBoolean(KEY_OFFLINE, value).apply()

    fun resetApiUrl() = prefs.edit().remove(KEY_API_URL).apply()

    private companion object {
        const val KEY_API_URL = "api_url"
        const val KEY_OFFLINE = "offline_mode"
    }
}
