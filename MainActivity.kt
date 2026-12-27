package com.rian.jarvis

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var voz: TextToSpeech

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voz = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) voz.language = Locale("pt", "BR") }
        val cliente = OpenAIClient(JarvisActions(applicationContext))
        val prefs = getSharedPreferences("jarvis", MODE_PRIVATE)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF00E676))) {
                var chave by remember { mutableStateOf(prefs.getString("chave", "").orEmpty()) }
                var status by remember { mutableStateOf("Pronto") }
                var historico by remember { mutableStateOf("") }
                val escopo = rememberCoroutineScope()

                val microfone = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { r ->
                    val texto = r.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                    if (texto == null) {
                        status = "Pronto"
                    } else {
                        status = "Pensando"
                        historico += "Você: $texto\n"
                        escopo.launch {
                            val resposta = try {
                                cliente.perguntar(chave, texto)
                            } catch (e: Exception) {
                                "Erro: ${e.message}"
                            }
                            historico += "Jarvis: $resposta\n\n"
                            status = "Pronto"
                            voz.speak(resposta, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
                        }
                    }
                }

                DisposableEffect(Unit) {
                    voz.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) { status = "Falando" }
                        override fun onDone(id: String?) { status = "Pronto" }
                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) { status = "Pronto" }
                    })
                    onDispose { }
                }

                Column(
                    Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("JARVIS · $status", color = Color(0xFF00E676), fontSize = 24.sp)
                    RoboJarvis(status, Modifier.fillMaxWidth().height(220.dp))
                    OutlinedTextField(
                        value = chave,
                        onValueChange = { chave = it.trim(); prefs.edit().putString("chave", chave).apply() },
                        label = { Text("Chave da API") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        historico, color = Color.White,
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    )
                    Button(
                        enabled = chave.isNotBlank() && (status == "Pronto" || status == "Falando"),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            voz.stop()
                            status = "Ouvindo"
                            try {
                                microfone.launch(
                                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                                )
                            } catch (e: Exception) {
                                status = "Pronto"
                                historico += "Reconhecimento de voz indisponível.\n"
                            }
                        }
                    ) { Text("Falar") }
                }
            }
        }
    }

    override fun onDestroy() {
        voz.shutdown()
        super.onDestroy()
    }
}
