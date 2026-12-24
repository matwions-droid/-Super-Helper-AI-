package com.matwions.superhelperai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {
    // Model ID is kept in one place so it can be updated without changing the UI.
    private const val MODEL = "gemini-4-hydrogen"

    fun ask(apiKey: String, prompt: String): String {
        val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val part = JSONObject().put("text", prompt)
            val parts = JSONArray().put(part)
            val content = JSONObject().put("parts", parts)
            val body = JSONObject().put("contents", JSONArray().put(content))
                .put("generationConfig", JSONObject().put("maxOutputTokens", 1024))
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "HTTP $status. Перевір ключ і доступ до моделі.")
            }
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini не повернув відповідь.")
            val candidate = candidates.optJSONObject(0)
                ?: throw IllegalStateException("Gemini не повернув текст.")
            val responseParts = candidate.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("У відповіді немає тексту.")
            val result = buildString {
                for (i in 0 until responseParts.length()) {
                    val text = responseParts.optJSONObject(i)?.optString("text").orEmpty()
                    if (text.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(text)
                    }
                }
            }
            return result.ifBlank { "Gemini повернув порожню відповідь." }
        } finally {
            connection.disconnect()
        }
    }
}
