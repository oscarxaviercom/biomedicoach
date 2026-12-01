package com.coachbiomedico.app.data.ai

import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal suspend fun executeWithTransientRetry(
    client: OkHttpClient,
    request: Request,
    maxRetries: Int = 2
): Response {
    var attempt = 0
    while (true) {
        val response = client.newCall(request).execute()
        if ((response.code == 503 || response.code == 429) && attempt < maxRetries) {
            response.close()
            attempt++
            delay(1200L * attempt)
            continue
        }
        return response
    }
}

internal fun formatHttpError(providerLabel: String, code: Int, detail: String): String {
    val cleanDetail = detail.trim()
    val suffix = if (cleanDetail.isNotEmpty()) " ($cleanDetail)" else ""
    return when (code) {
        503 -> "$providerLabel saturado (HTTP 503)$suffix. Reintenta o cambia de modelo."
        429 -> "$providerLabel: límite/cuota (HTTP 429)$suffix."
        401, 403 -> "$providerLabel: API Key inválida o sin permisos (HTTP $code)$suffix"
        else -> "Error $providerLabel ($code)$suffix"
    }
}
