package com.example.azimuth_mobile.data.remote

import android.net.Uri

/**
 * Конфигурация адреса backend и построение ссылок на его ресурсы.
 */
object BackendConfig {
    /** Базовый адрес backend без пути API. */
    const val ORIGIN = "https://azimuth-5rph.onrender.com"

    /** Базовый URL API, используемый Retrofit. */
    const val API_BASE_URL = "$ORIGIN/api/v1/"

    /** Преобразует относительный путь ресурса в абсолютный URL; для null и пустой строки возвращает null. */
    fun resolveAssetUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("https://") || path.startsWith("http://")) return path

        val builder = Uri.parse(ORIGIN).buildUpon()
        path.trimStart('/').split('/').forEach { segment ->
            builder.appendPath(segment)
        }
        return builder.build().toString()
    }
}
