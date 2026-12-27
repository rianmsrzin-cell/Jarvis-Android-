package com.rian.jarvis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val MODELO = "gpt-6.2-sol"

class OpenAIClient(private val actions: JarvisActions) {
    private val http = OkHttpClient.Builder().readTimeout(90, TimeUnit.SECONDS).build()
    private var ultimaResposta: String? = null

    private fun ferramenta(nome: String, descricao: String, vararg campos: String) = JSONObject()
        .put("type", "function").put("name", nome).put("description", descricao)
        .put("parameters", JSONObject()
            .put("type", "object")
            .put("properties", JSONObject().apply {
                campos.forEach { put(it, JSONObject().put("type", "string")) }
            })
            .put("required", JSONArray(campos.toList()))
            .put("additionalProperties", false))

    private val tools = JSONArray()
        .put(ferramenta("abrir_aplicativo", "Abre um app instalado no Android.", "nome_app"))
        .put(ferramenta("enviar_whatsapp", "Prepara uma mensagem no WhatsApp.", "contato", "mensagem"))

    suspend fun perguntar(chave: String, texto: String): String = withContext(Dispatchers.IO) {
        var input = JSONArray().put(JSONObject().put("role", "user").put("content", texto))
        var anterior = ultimaResposta

        repeat(5) {
            val corpo = JSONObject()
                .put("model", MODELO)
                .put("instructions", "Você é o Jarvis. Responda em português do Brasil, em frases curtas.")
                .put("input", input)
                .put("tools", tools)
            anterior?.let { corpo.put("previous_response_id", it) }

            val pedido = Request.Builder()
                .url("https://api.openai.com/v1/responses")
                .header("Authorization", "Bearer $chave")
                .post(corpo.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val json = http.newCall(pedido).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("API ${r.code}: $body")
                JSONObject(body)
            }
            anterior = json.getString("id")

            val saida = json.getJSONArray("output")
            val resultados = JSONArray()
            val resposta = StringBuilder()

            for (i in 0 until saida.length()) {
                val item = saida.getJSONObject(i)
                when (item.getString("type")) {
                    "function_call" -> {
                        val a = JSONObject(item.getString("arguments"))
                        val args = a.keys().asSequence().associateWith { k -> a.getString(k) }
                        val resultado = withContext(Dispatchers.Main) {
                            actions.executar(item.getString("name"), args)
                        }
                        resultados.put(JSONObject()
                            .put("type", "function_call_output")
                            .put("call_id", item.getString("call_id"))
                            .put("output", resultado))
                    }
                    "message" -> {
                        val partes = item.getJSONArray("content")
                        for (j in 0 until partes.length()) {
                            resposta.append(partes.getJSONObject(j).optString("text"))
                        }
                    }
                }
            }

            if (resultados.length() == 0) {
                ultimaResposta = anterior
                return@withContext resposta.toString()
            }
            input = resultados
        }
        "Não consegui concluir o comando."
    }
}
