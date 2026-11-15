package com.example.lectormedidor

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lectormedidor.ui.theme.Background
import com.example.lectormedidor.ui.theme.Blue
import com.example.lectormedidor.ui.theme.CardColor
import com.example.lectormedidor.ui.theme.Muted
import com.example.lectormedidor.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request

@Composable
fun HomeScreen(
    onNewReading: () -> Unit,
    onHistory: () -> Unit
) {
    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
    }

    var serverStatus by remember {
        mutableStateOf("Comprobando...")
    }

    var refreshTrigger by remember {
        mutableIntStateOf(0)
    }

    val serverAddress = preferences.getString(
        SERVER_ADDRESS_KEY,
        "192.168.1.100"
    ) ?: "192.168.1.100"

    val serverPort = preferences.getString(
        SERVER_PORT_KEY,
        "8000"
    ) ?: "8000"

    val cleanAddress = serverAddress.trim()
        .removePrefix("http://")
        .removePrefix("https://")
        .trimEnd('/')

    val serverUrl = "http://$cleanAddress:$serverPort"

    LaunchedEffect(serverUrl, refreshTrigger) {
        while (true) {
            serverStatus = "Comprobando..."

            serverStatus = withContext(Dispatchers.IO) {
                try {
                    val request = Request.Builder()
                        .url("$serverUrl/salud")
                        .get()
                        .build()

                    serverHttpClient.newCall(request).execute().use {
                        if (it.isSuccessful) "ONLINE" else "OFFLINE"
                    }
                } catch (e: Exception) {
                    "OFFLINE"
                }
            }

            delay(10000)
        }
    }

    val statusColor = when (serverStatus) {
        "ONLINE" -> Color(0xFF00FFC8)
        "OFFLINE" -> Color(0xFFFF2D5E)
        else -> Color(0xFFFD9D33)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 30.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Column {
            Text(
                text = "MEDIDOR IA",
                color = Blue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )

            Text(
                text = "¡Bienvenido!",
                color = White,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Sistema inteligente de lectura",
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            statusColor,
                            RoundedCornerShape(50)
                        )
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Servidor Python",
                        color = White,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = when (serverStatus) {
                            "ONLINE" -> "Conexión establecida"
                            "OFFLINE" -> "No se pudo conectar"
                            else -> "Verificando conexión..."
                        },
                        color = Muted,
                        fontSize = 12.sp
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = serverStatus,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = {
                            refreshTrigger++
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Comprobar",
                            fontSize = 11.sp,
                            color = Blue
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = Blue
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "⌁",
                    fontSize = 34.sp,
                    color = White
                )

                Text(
                    text = "Nueva lectura",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = White
                )

                Text(
                    text = "Identifica el medidor y reconoce su consumo mediante inteligencia artificial.",
                    fontSize = 13.sp,
                    color = White.copy(alpha = 0.85f),
                    lineHeight = 20.sp
                )

                Button(
                    onClick = onNewReading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = White,
                        contentColor = Blue
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Comenzar lectura",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text(
            text = "ACCESOS RÁPIDOS",
            color = Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onHistory() },
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardColor
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "▤",
                    color = Blue,
                    fontSize = 30.sp
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "Historial de lecturas",
                        color = White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Consultar registros anteriores",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "›",
                    color = Blue,
                    fontSize = 28.sp
                )
            }
        }

        Text(
            text = "MEDIDOR IA • VERSIÓN 1.0",
            color = Muted.copy(alpha = 0.6f),
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 12.dp)
        )
    }
}
