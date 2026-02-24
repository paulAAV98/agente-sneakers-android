package com.example.identificador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
// Importar tu Theme si tienes uno, si no borrar la línea de abajo
// import com.example.identificador.ui.theme.IdentificadorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Llamamos directo a la pantalla nueva
            CaptureChatScreen()
        }
    }
}