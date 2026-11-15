package com.example.lectormedidor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.example.lectormedidor.ui.theme.Background
import com.example.lectormedidor.ui.theme.Blue
import com.example.lectormedidor.ui.theme.CardColor
import com.example.lectormedidor.ui.theme.Muted
import com.example.lectormedidor.ui.theme.White

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MedidorApp()
        }
    }
}


@Composable
fun MedidorApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showHistory by remember { mutableStateOf(false) }
    // Lista en RAM compartida entre pantallas mientras la actividad siga viva.
    val readings = remember { mutableStateListOf<ReadingRecord>() }

    BackHandler(enabled = showHistory) {
        showHistory = false
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue,
            secondary = Color(0xFF52B6FF),
            background = Background,
            surface = CardColor,
            onPrimary = White,
            onBackground = White,
            onSurface = White
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(
                    containerColor = CardColor,
                    contentColor = White
                ) {
                    val tabs = listOf(
                        Triple("Inicio", "⌂", 0),
                        Triple("Lectura", "▣", 1),
                        Triple("Ajustes", "⚙", 2)
                    )

                    tabs.forEach { (label, symbol, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index && !showHistory,
                            onClick = {
                                selectedTab = index
                                showHistory = false
                            },
                            icon = {
                                Text(
                                    text = symbol,
                                    fontSize = 23.sp
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Blue,
                                selectedTextColor = Blue,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                                indicatorColor = Blue.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        ) { padding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when {
                    showHistory -> HistoryScreen(
                        readings = readings,
                        onClearHistory = { readings.clear() }
                    )

                    selectedTab == 0 -> HomeScreen(
                        onNewReading = { selectedTab = 1 },
                        onHistory = { showHistory = true }
                    )

                    selectedTab == 1 -> NewReadingScreen(
                        onSaveReading = { record -> readings.add(0, record) }
                    )

                    selectedTab == 2 -> SettingsScreen()
                }
            }
        }
    }
}
