package com.example.identificador

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import java.io.File

// Clase Helper para Audio (Solo existe aquí)
class AudioRecorder(private val outputFile: File) {
    private var recorder: MediaRecorder? = null

    fun start() {
        recorder = MediaRecorder().apply {
            // ⚠️ orden recomendado
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128000)
            setAudioSamplingRate(44100)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }
    }

    fun stopSafe() {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CaptureChatScreen(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val bg = Color(0xFF0B1020)
    val panel = Color(0xFF121A33)
    val accent = Color(0xFF7C4DFF)

    var inputText by remember { mutableStateOf("") }
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var audioRecorder by remember { mutableStateOf<AudioRecorder?>(null) }
    var currentVoiceFile by remember { mutableStateOf<File?>(null) }
    var isMicPressed by remember { mutableStateOf(false) }

    var micPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val listState = rememberLazyListState()

    // Auto-scroll
    LaunchedEffect(viewModel.chatMessages.size) {
        if (viewModel.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.chatMessages.size - 1)
        }
    }

    // ✅ Permiso RECORD_AUDIO (verificamos resultado)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionGranted = granted
        viewModel.log(if (granted) "🎤 Permiso micrófono concedido" else "⛔ Permiso micrófono DENEGADO")
    }

    LaunchedEffect(Unit) {
        if (!micPermissionGranted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Galería multi-imagen
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        selectedImageUris = uris ?: emptyList()
        if (selectedImageUris.isNotEmpty()) viewModel.log("📸 ${selectedImageUris.size} imágenes seleccionadas")
    }

    Column(modifier = Modifier.fillMaxSize().background(bg).padding(12.dp)) {

        Text("👟 Agente Sneakers", color = Color.White, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))

        // CHAT AREA
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(viewModel.chatMessages) { msg ->
                ChatBubblePro(msg)
            }
        }

        // CONSOLA LOGS
        Divider(color = Color.Red, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
        Text("🛠️ SYSTEM LOGS:", color = Color.Red, fontSize = 10.sp)
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(100.dp).background(Color.Black).padding(4.dp)
        ) {
            items(viewModel.appLogs) { log ->
                Text(log, color = Color.Green, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // INPUT BAR
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(10.dp)) {

                if (selectedImageUris.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${selectedImageUris.size} imagen(es) lista(s)", color = accent, fontSize = 12.sp)
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { selectedImageUris = emptyList() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("X")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = Color.White)
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Escribe...", color = Color.Gray) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = accent
                        )
                    )

                    // MICROFONO (Mantener presionado)
                    FilledIconButton(
                        onClick = {},
                        modifier = Modifier.pointerInteropFilter { event ->
                            when (event.action) {

                                MotionEvent.ACTION_DOWN -> {
                                    if (!micPermissionGranted) {
                                        viewModel.log("⛔ No hay permiso RECORD_AUDIO. Pídelo y vuelve a intentar.")
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        return@pointerInteropFilter true
                                    }

                                    val file = File(context.cacheDir, "audio_temp.mp4")
                                    val r = AudioRecorder(file)
                                    try {
                                        r.start()
                                        audioRecorder = r
                                        currentVoiceFile = file
                                        isMicPressed = true
                                        viewModel.log("🎙️ Grabando...")
                                    } catch (e: Exception) {
                                        // ✅ aquí cae tu error setAudioSource failed
                                        isMicPressed = false
                                        audioRecorder?.stopSafe()
                                        audioRecorder = null
                                        currentVoiceFile = null
                                        viewModel.log("Error Mic: ${e.message} (¿permiso? ¿otra app usando mic? ¿emulador?)")
                                    }
                                    true
                                }

                                MotionEvent.ACTION_UP -> {
                                    isMicPressed = false
                                    audioRecorder?.stopSafe()

                                    val voiceFile = currentVoiceFile
                                    if (voiceFile == null || !voiceFile.exists() || voiceFile.length() < 500) {
                                        viewModel.log("⚠️ Audio no válido / muy corto. No se envía.")
                                        currentVoiceFile = null
                                        audioRecorder = null
                                        return@pointerInteropFilter true
                                    }

                                    viewModel.log("📤 Enviando audio para transcripción (se borrará al terminar)...")
                                    viewModel.enviarSolicitud(context, selectedImageUris, voiceFile, inputText)

                                    inputText = ""
                                    selectedImageUris = emptyList()
                                    currentVoiceFile = null
                                    audioRecorder = null
                                    true
                                }

                                else -> true
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isMicPressed) Color.Red else accent
                        )
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                    }

                    IconButton(onClick = {
                        viewModel.enviarSolicitud(context, selectedImageUris, null, inputText)
                        inputText = ""
                        selectedImageUris = emptyList()
                    }) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = accent)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubblePro(msg: ChatMessage) {
    val bg = if (msg.isUser) Color(0xFF2D2A7A) else Color(0xFF19234A)
    val align = if (msg.isUser) Alignment.End else Alignment.Start

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
        Card(
            colors = CardDefaults.cardColors(containerColor = bg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {

                Text(
                    if (msg.isUser) "Tú" else "Agente",
                    color = Color(0xFFDDE3FF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                if (msg.imageUris.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val rows = msg.imageUris.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { uri ->
                                    Image(
                                        painter = rememberAsyncImagePainter(uri),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(120.dp)
                                    )
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (!msg.isUser && !msg.intent.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "🧾 Guión elegido: ${msg.intent}",
                        color = Color(0xFFB7C3FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(msg.text, color = Color.White)

                if (msg.products.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Divider(color = Color.Gray)
                    msg.products.forEach {
                        Text("👟 $it", color = Color.Green, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}