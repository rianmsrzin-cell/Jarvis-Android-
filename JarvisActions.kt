package com.rian.jarvis

import android.content.Context
import android.content.Intent
import android.net.Uri

class JarvisActions(private val context: Context) {

    fun executar(nome: String, args: Map<String, String>): String = try {
        when (nome) {
            "abrir_aplicativo" -> abrirApp(args["nome_app"].orEmpty())
            "enviar_whatsapp" -> whatsapp(args["contato"].orEmpty(), args["mensagem"].orEmpty())
            else -> "Função desconhecida."
        }
    } catch (e: Exception) {
        "Erro: ${e.message}"
    }

    private fun abrirApp(nomeApp: String): String {
        val pm = context.packageManager
        val busca = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val app = pm.queryIntentActivities(busca, 0)
            .find { it.loadLabel(pm).toString().equals(nomeApp.trim(), ignoreCase = true) }
            ?: return "Não encontrei o aplicativo $nomeApp."
        val intent = pm.getLaunchIntentForPackage(app.activityInfo.packageName)
            ?: return "Não consigo abrir $nomeApp."
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "$nomeApp aberto."
    }

    private fun whatsapp(contato: String, mensagem: String): String {
        // Com número, abre a conversa; com nome, o WhatsApp deixa você escolher o contato.
        val ehNumero = contato.isNotBlank() && contato.all { it.isDigit() || it in "+ -()" }
        val numero = if (ehNumero) contato.filter { it.isDigit() } else ""
        val uri = Uri.parse("https://wa.me/$numero?text=${Uri.encode(mensagem)}")
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "WhatsApp aberto com a mensagem pronta. Falta o usuário tocar em enviar."
    }
}
