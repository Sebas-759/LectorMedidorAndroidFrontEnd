package com.example.lectormedidor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lectormedidor.ui.theme.Background
import com.example.lectormedidor.ui.theme.Blue
import com.example.lectormedidor.ui.theme.CardColor
import com.example.lectormedidor.ui.theme.Muted
import com.example.lectormedidor.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    readings: List<ReadingRecord>,
    onClearHistory: () -> Unit
) {
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy · HH:mm:ss", Locale.getDefault())

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Historial", color = White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "Registros temporales en memoria (se borran al reiniciar la app).",
            color = Muted,
            fontSize = 14.sp
        )

        if (readings.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${readings.size} registro(s)", color = Muted, fontSize = 13.sp)
                TextButton(onClick = onClearHistory) {
                    Text("Borrar historial", color = Blue)
                }
            }
        }

        if (readings.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardColor),
                shape = RoundedCornerShape(18.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Todavía no hay lecturas registradas.", color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(readings) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardColor),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("MEDIDOR", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(record.codigo, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Lectura: ${record.lectura} kWh", color = White, fontSize = 15.sp)
                            Text(dateFormatter.format(Date(record.timestamp)), color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
