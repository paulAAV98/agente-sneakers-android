package com.example.identificador

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

data class ChatMessage(
    val isUser: Boolean,
    val text: String,
    val imageUris: List<Uri> = emptyList(),
    val products: List<String> = emptyList(),
    val intent: String? = null
)

class MainViewModel : ViewModel() {

    var chatMessages = mutableStateListOf<ChatMessage>()
    var appLogs = mutableStateListOf<String>()

    fun log(msg: String) { appLogs.add("> $msg") }

    fun enviarSolicitud(context: Context, imageUris: List<Uri>, audioFile: File?, text: String) {
        viewModelScope.launch {

            val msgText = when {
                text.isNotEmpty() -> text
                audioFile != null -> "🎤 Voz enviada (transcribir)"
                imageUris.isNotEmpty() -> "📸 ${imageUris.size} foto(s) enviada(s)"
                else -> "Mensaje enviado"
            }

            chatMessages.add(ChatMessage(isUser = true, text = msgText, imageUris = imageUris))
            log("🚀 Enviando datos...")
            chatMessages.add(ChatMessage(isUser = false, text = "Procesando..."))

            try {
                val imageParts: List<MultipartBody.Part> = imageUris.mapIndexed { idx, uri ->
                    val file = uriToFile(context, uri, "upload_img_$idx.jpg")
                    val reqFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("images", file.name, reqFile)
                }

                val audioPart = audioFile?.let { file ->
                    val reqFile = file.asRequestBody("audio/mp4".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("audio", file.name, reqFile)
                }

                val textBody = (text).toRequestBody("text/plain".toMediaTypeOrNull())

                val response = RetrofitClient.api.analyze(imageParts, audioPart, textBody)

                log("✅ Respuesta recibida")
                if (chatMessages.isNotEmpty() && chatMessages.last().text == "Procesando...") {
                    chatMessages.removeLast()
                }

                chatMessages.add(
                    ChatMessage(
                        isUser = false,
                        text = response.refinedText,
                        products = emptyList(),
                        intent = response.intent
                    )
                )

            } catch (e: Exception) {
                log("❌ ERROR: ${e.message}")
                if (chatMessages.isNotEmpty() && chatMessages.last().text == "Procesando...") {
                    chatMessages.removeLast()
                }
                chatMessages.add(ChatMessage(isUser = false, text = "Error: ${e.message}"))
            } finally {
                // ✅ “No guardar audio”: borrar el archivo temporal siempre
                try {
                    if (audioFile != null && audioFile.exists()) {
                        val ok = audioFile.delete()
                        log(if (ok) "🧹 Audio temporal eliminado" else "⚠️ No se pudo borrar audio temporal")
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun uriToFile(context: Context, uri: Uri, fileName: String): File {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { outputStream ->
            inputStream?.copyTo(outputStream)
        }
        return file
    }
}