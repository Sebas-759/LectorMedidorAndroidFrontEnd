package com.example.lectormedidor

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lectormedidor.ui.theme.Background
import com.example.lectormedidor.ui.theme.Blue
import com.example.lectormedidor.ui.theme.CardColor
import com.example.lectormedidor.ui.theme.Muted
import com.example.lectormedidor.ui.theme.White

@Composable
fun SettingsScreen() {
    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
    }

    var serverAddress by remember {
        mutableStateOf(
            preferences.getString(
                SERVER_ADDRESS_KEY,
                "192.168.1.100"
            ) ?: "192.168.1.100"
        )
    }

    var serverPort by remember {
        mutableStateOf(
            preferences.getString(
                SERVER_PORT_KEY,
                "8000"
            ) ?: "8000"
        )
    }

    var saved by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column {
            Text(
                text = "Ajustes",
                color = White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Configura la conexión de Medidor IA.",
                color = Muted,
                fontSize = 14.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardColor
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Text(
                    text = "SERVIDOR PYTHON",
                    color = Blue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Text(
                    text = "Dirección IP o dominio",
                    color = White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                OutlinedTextField(
                    value = serverAddress,
                    onValueChange = {
                        serverAddress = it
                        saved = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Ej. 192.168.1.100")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Blue,
                        unfocusedBorderColor = Muted.copy(alpha = 0.4f),
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        cursorColor = Blue
                    )
                )

                Text(
                    text = "Puerto del servidor",
                    color = White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                OutlinedTextField(
                    value = serverPort,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() }) {
                            serverPort = it
                            saved = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Ej. 8000")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Blue,
                        unfocusedBorderColor = Muted.copy(alpha = 0.4f),
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        cursorColor = Blue
                    )
                )

                Text(
                    text = "Dirección configurada:",
                    color = Muted,
                    fontSize = 12.sp
                )

                Text(
                    text = "http://${serverAddress.trim()}:${serverPort.trim()}",
                    color = Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                Button(
                    onClick = {
                        preferences.edit()
                            .putString(
                                SERVER_ADDRESS_KEY,
                                serverAddress.trim()
                            )
                            .putString(
                                SERVER_PORT_KEY,
                                serverPort.trim()
                            )
                            .apply()

                        saved = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = serverAddress.isNotBlank() &&
                            serverPort.isNotBlank() &&
                            (serverPort.toIntOrNull() ?: 0) in 1..65535,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        contentColor = White
                    )
                ) {
                    Text(
                        text = "Guardar configuración",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (saved) {
                    Text(
                        text = "✓ Configuración guardada correctamente",
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardColor
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "INFORMACIÓN",
                    color = Blue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Text(
                    text = "Medidor IA",
                    color = White,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Versión 1.0",
                    color = Muted,
                    fontSize = 12.sp
                )

                Text(
                    text = "Reconocimiento inteligente de medidores eléctricos.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}
