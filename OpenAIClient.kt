package com.rian.jarvis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Versão grátis: entende os comandos no próprio celular
class OpenAIClient(private val actions: JarvisActions) {

    suspend fun perguntar(chave: String, texto: String): String = withContext(Dispatchers.Main) {
        val frase = texto.trim().trimEnd('.', '!', '?')
        val abrir = Regex("\\b(abrir|abra|abre) +(o +|a +)?(.+)", RegexOption.IGNORE_CASE).find(frase)

        when {
            abrir != null -> actions.executar(
                "abrir_aplicativo", mapOf("nome_app" to abrir.groupValues[3])
            )
            frase.contains("horas", ignoreCase = true) ->
                "Agora são " + SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
            else -> "Diga, por exemplo: abra o YouTube."
        }
    }
}
