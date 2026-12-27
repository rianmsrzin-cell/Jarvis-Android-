package com.seuapp.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var tvResponse: TextView
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvResponse = findViewById(R.id.tvResponse)
        tvStatus = findViewById(R.id.tvStatus)
        val btnActivate: Button = findViewById(R.id.btnActivate)

        // Solicita permissão de microfone
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }

        // Inicializa Voz (TTS) e Reconhecimento
        tts = TextToSpeech(this, this)
        setupSpeechRecognizer()

        btnActivate.setOnClickListener {
            startListening()
        }
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                tvStatus.text = "OUVINDO..."
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val userCommand = matches[0]
                    tvResponse.text = "Você: $userCommand"
                    processCommand(userCommand)
                }
                tvStatus.text = "J.A.R.V.I.S // ONLINE"
            }

            override fun onError(error: Int) {
                tvStatus.text = "ERRO DE ÁUDIO ($error)"
            }

            // Métodos obrigatórios vazios
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        }
        speechRecognizer.startListening(intent)
    }

    private fun processCommand(command: String) {
        // Aqui você conecta com o SDK do Gemini para respostas inteligentes.
        // Exemplo de resposta local imediata:
        val reply = when {
            command.contains("bom dia", ignoreCase = true) -> "Bom dia, senhor. Todos os sistemas estão operando com cem por cento de capacidade."
            command.contains("horas", ignoreCase = true) -> "Verificando relógio interno. Agora são ${java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date())}."
            else -> "Comando recebido: $command. Processando dados na rede."
        }
        
        tvResponse.text = reply
        speak(reply)
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("pt", "BR")
            tts.setPitch(0.85f) // Tom de voz levemente mais grave estilo Jarvis
            tts.setSpeechRate(1.05f)
        }
    }

    override fun onDestroy() {
        speechRecognizer.destroy()
        tts.shutdown()
        super.onDestroy()
    }

    
