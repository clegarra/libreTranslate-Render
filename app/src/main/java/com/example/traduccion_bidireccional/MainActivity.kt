package com.example.traduccion_bidireccional

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import okhttp3.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.JsonReader
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okio.Buffer
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var spinnerSource: Spinner
    private lateinit var spinnerTarget: Spinner
    private lateinit var editText: EditText
    private lateinit var buttonTranslate: Button
    private lateinit var textResult: TextView

    private val client = OkHttpClient()

    data class TranslationResponse(val translatedText: String)

    private lateinit var responseAdapter: com.squareup.moshi.JsonAdapter<TranslationResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinnerSource = findViewById(R.id.spinnerSource)
        spinnerTarget = findViewById(R.id.spinnerTarget)
        editText = findViewById(R.id.editText)
        buttonTranslate = findViewById(R.id.buttonTranslate)
        textResult = findViewById(R.id.textResult)

        // Lista de idiomas con sus códigos
        val idiomas = mapOf(
            "Español" to "es",
            "Inglés" to "en",
            "Francés" to "fr",
            "Alemán" to "de",
            "Italiano" to "it",
            "Árabe" to "ar",
            "Rumano" to "ro",
            "Chino" to "zh"
        )

        val nombresIdiomas = idiomas.keys.toList()
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, nombresIdiomas)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        spinnerSource.adapter = adapter
        spinnerTarget.adapter = adapter

        // Por defecto: Español -> Inglés
        spinnerSource.setSelection(nombresIdiomas.indexOf("Español"))
        spinnerTarget.setSelection(nombresIdiomas.indexOf("Inglés"))

        // Configuración de Moshi
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        responseAdapter = moshi.adapter(TranslationResponse::class.java)

        buttonTranslate.setOnClickListener {
            val text = editText.text.toString()
            if (text.isNotBlank()) {
                val sourceCode = idiomas[spinnerSource.selectedItem.toString()] ?: "es"
                val targetCode = idiomas[spinnerTarget.selectedItem.toString()] ?: "en"
                textResult.text = "Traduciendo: \"$text\" de $sourceCode a $targetCode..."
                translateText(text, sourceCode, targetCode)
            } else {
                Toast.makeText(this, "Escribe un texto para traducir", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun translateText(text: String, source: String, target: String) {
        val formBody = FormBody.Builder()
            .add("q", text)
            .add("source", source)
            .add("target", target)
            .add("format", "text")
            .build()

        val request = Request.Builder()
            .url("https://libretranslate.de/translate")
            .post(formBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    textResult.text = "Error al traducir: ${e.message}"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) {
                        runOnUiThread {
                            textResult.text = "Error en la respuesta: ${response.code}"
                        }
                        return
                    }

                    val responseBody = it.body?.string()
                    if (responseBody != null) {
                        // Validar si la respuesta empieza con { (JSON)
                        if (responseBody.trim().startsWith("{")) {
                            try {
                                val reader = JsonReader.of(Buffer().writeUtf8(responseBody))
                                reader.isLenient = true
                                val translation = responseAdapter.fromJson(reader)
                                runOnUiThread {
                                    textResult.text = translation?.translatedText ?: "No se pudo traducir"
                                }
                            } catch (e: Exception) {
                                runOnUiThread {
                                    textResult.text = "Error al procesar JSON: ${e.message}"
                                }
                            }
                        } else {
                            // La respuesta no es JSON, mostrarla para depuración
                            runOnUiThread {
                                textResult.text = "Respuesta inesperada del servidor:\n$responseBody"
                            }
                        }
                    } else {
                        runOnUiThread {
                            textResult.text = "Respuesta vacía del servidor"
                        }
                    }
                }
            }
        })
    }
}
