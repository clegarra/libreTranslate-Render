package com.example.traduccion_bidireccional

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

object TranslationService {
    private val client = OkHttpClient()
    private const val API_URL = "https://libretranslate.de/translate"

    fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        try {
            val jsonBody = JSONObject()
            jsonBody.put("q", text)
            jsonBody.put("source", sourceLang)
            jsonBody.put("target", targetLang)
            jsonBody.put("format", "text")

            val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(API_URL)
                .post(body)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    onFailure("Error de red: ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (!it.isSuccessful) {
                            onFailure("Error en la respuesta: ${it.code}")
                        } else {
                            val responseBody = it.body?.string()
                            if (responseBody != null) {
                                try {
                                    val jsonResponse = JSONObject(responseBody)
                                    val translatedText = jsonResponse.getString("translatedText")
                                    onSuccess(translatedText)
                                } catch (e: Exception) {
                                    onFailure("Error al procesar respuesta: ${e.message}")
                                }
                            } else {
                                onFailure("Respuesta vacía")
                            }
                        }
                    }
                }
            })
        } catch (e: Exception) {
            onFailure("Error al preparar la solicitud: ${e.message}")
        }
    }
}
