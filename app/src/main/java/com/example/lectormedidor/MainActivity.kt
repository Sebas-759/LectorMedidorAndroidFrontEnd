
package com.example.lectormedidor

import android.os.Bundle
import android.net.Uri
import android.graphics.BitmapFactory
import android.content.Context

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.core.content.FileProvider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

import org.json.JSONObject

import java.io.File
import java.util.concurrent.TimeUnit


private val Background = Color(0xFF0B1120)
private val CardColor = Color(0xFF151F32)
private val Blue = Color(0xFF2585FF)
private val Muted = Color(0xFF91A0B7)
private val White = Color(0xFFF3F6FC)

private const val PREFS_NAME = "medidor_settings"
private const val SERVER_ADDRESS_KEY = "server_address"
private const val SERVER_PORT_KEY = "server_port"


private val serverHttpClient = OkHttpClient.Builder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(120, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()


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
                    showHistory -> HistoryScreen()

                    selectedTab == 0 -> HomeScreen(
                        onNewReading = { selectedTab = 1 },
                        onHistory = { showHistory = true }
                    )

                    selectedTab == 1 -> NewReadingScreen()

                    selectedTab == 2 -> SettingsScreen()
                }
            }
        }
    }
}


// ----------------------------------------------------
// INICIO
// ----------------------------------------------------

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


// ----------------------------------------------------
// NUEVA LECTURA Y RECONOCIMIENTO
// ----------------------------------------------------

@Composable
fun NewReadingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var barcodePhotoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var readingPhotoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var cameraUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var isProcessing by remember {
        mutableStateOf(false)
    }

    var processingTab by remember {
        mutableIntStateOf(-1)
    }

    var barcodeResult by remember {
        mutableStateOf<String?>(null)
    }

    var readingResult by remember {
        mutableStateOf<String?>(null)
    }

    var recognitionError by remember {
        mutableStateOf<String?>(null)
    }

    val preferences = remember {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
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

    val photoUri = if (selectedTab == 0) {
        barcodePhotoUri
    } else {
        readingPhotoUri
    }

    fun setCurrentPhoto(uri: Uri?) {
        if (selectedTab == 0) {
            barcodePhotoUri = uri
            barcodeResult = null
        } else {
            readingPhotoUri = uri
            readingResult = null
        }

        recognitionError = null
    }

    fun procesarFotografia() {
        val imageToProcess = photoUri ?: return
        val tabToProcess = selectedTab

        recognitionError = null
        isProcessing = true
        processingTab = tabToProcess

        scope.launch {
            try {
                val endpoint = if (tabToProcess == 0) {
                    "reconocer-codigo"
                } else {
                    "reconocer-lectura"
                }

                val result = withContext(Dispatchers.IO) {
                    reconocerImagen(
                        context,
                        imageToProcess,
                        serverUrl,
                        endpoint
                    )
                }

                if (tabToProcess == 0) {
                    barcodeResult = if (result.optBoolean("encontrado")) {
                        result.optString("codigo")
                    } else {
                        "No se encontró ningún código."
                    }
                } else {
                    readingResult = if (result.optBoolean("encontrado")) {
                        result.optString("lectura")
                    } else {
                        "No se pudo reconocer la lectura."
                    }
                }

            } catch (e: Exception) {
                recognitionError = e.message
                    ?: "Ocurrió un error al procesar la imagen."
            } finally {
                isProcessing = false
                processingTab = -1
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            setCurrentPhoto(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            setCurrentPhoto(cameraUri)
        }
    }

    fun openCamera() {
        val directory = File(context.cacheDir, "lecturas")

        if (!directory.exists()) {
            directory.mkdirs()
        }

        val photoFile = File(
            directory,
            "medidor_${System.currentTimeMillis()}.jpg"
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )

        cameraUri = uri
        cameraLauncher.launch(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Nueva lectura",
            color = White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Selecciona el tipo de imagen que deseas capturar.",
            color = Muted,
            fontSize = 14.sp
        )

        // Pestañas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    CardColor,
                    RoundedCornerShape(14.dp)
                )
                .padding(4.dp)
        ) {
            listOf(
                "Código del medidor",
                "Lectura kWh"
            ).forEachIndexed { index, title ->

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (selectedTab == index)
                                Blue
                            else
                                Color.Transparent,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            selectedTab = index
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Text(
            text = if (selectedTab == 0)
                "Fotografía el código de barras del medidor."
            else
                "Fotografía los dígitos de consumo en kWh.",
            color = Muted,
            fontSize = 14.sp
        )

        // Vista previa
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardColor
            )
        ) {
            if (photoUri != null) {

                val bitmap = remember(photoUri) {
                    try {
                        context.contentResolver
                            .openInputStream(photoUri)
                            ?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                    } catch (e: Exception) {
                        null
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Fotografía del medidor",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(
                                    bitmap.width.toFloat() /
                                            bitmap.height.toFloat()
                                )
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text(
                            text = "No se pudo cargar la imagen.",
                            color = Muted
                        )
                    }

                    Text(
                        text = "Fotografía seleccionada",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedButton(
                        onClick = {
                            setCurrentPhoto(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cambiar fotografía")
                    }
                }

            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 42.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "▧",
                        color = Blue,
                        fontSize = 55.sp
                    )

                    Text(
                        text = "Sin fotografía",
                        color = White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Captura una imagen o selecciónala de tu galería.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Cámara
        Button(
            onClick = {
                openCamera()
            },
            enabled = !isProcessing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Blue
            )
        ) {
            Text("📷  Abrir cámara")
        }

        // Galería
        OutlinedButton(
            onClick = {
                galleryLauncher.launch("image/*")
            },
            enabled = !isProcessing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "▧  Seleccionar de galería",
                color = White
            )
        }

        // BOTÓN DE RECONOCIMIENTO
        Button(
            onClick = {
                procesarFotografia()
            },
            enabled = photoUri != null && !isProcessing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Blue
            )
        ) {
            if (isProcessing && processingTab == selectedTab) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = White,
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text("Procesando imagen...")
            } else {
                Text(
                    if (selectedTab == 0)
                        "Reconocer código"
                    else
                        "Reconocer lectura"
                )
            }
        }

        // RESULTADO DEL CÓDIGO
        if (selectedTab == 0 && barcodeResult != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "CÓDIGO RECONOCIDO",
                        color = Blue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        barcodeResult!!,
                        color = White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // RESULTADO DE LA LECTURA
        if (selectedTab == 1 && readingResult != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "LECTURA RECONOCIDA",
                        color = Blue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        readingResult!!,
                        color = White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "kWh",
                        color = Muted,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // ERRORES
        if (recognitionError != null) {
            Text(
                text = recognitionError!!,
                color = Color(0xFFFF2D5E),
                fontSize = 13.sp
            )
        }
    }
}


// ----------------------------------------------------
// HISTORIAL
// ----------------------------------------------------

@Composable
fun HistoryScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Historial",
            color = White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Aquí aparecerán las lecturas guardadas.",
            color = Muted,
            fontSize = 14.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = CardColor
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Todavía no hay lecturas registradas.",
                    color = Muted,
                    fontSize = 13.sp
                )
            }
        }
    }
}


// ----------------------------------------------------
// AJUSTES
// ----------------------------------------------------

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


// ----------------------------------------------------
// RECONOCIMIENTO DE IMÁGENES - API PYTHON
// ----------------------------------------------------

private fun reconocerImagen(
    context: Context,
    imageUri: Uri,
    serverUrl: String,
    endpoint: String
): JSONObject {

    val imageBytes = context.contentResolver
        .openInputStream(imageUri)
        ?.use { it.readBytes() }
        ?: throw Exception("No se pudo leer la imagen.")

    val imageBody = imageBytes.toRequestBody(
        "image/jpeg".toMediaType()
    )

    val multipartBody = MultipartBody.Builder()
        .setType(MultipartBody.FORM)
        .addFormDataPart(
            "imagen",
            "fotografia.jpg",
            imageBody
        )
        .build()

    val request = Request.Builder()
        .url("$serverUrl/$endpoint")
        .post(multipartBody)
        .build()

    return serverHttpClient.newCall(request).execute().use { response ->

        val responseText = response.body?.string()
            ?: throw Exception("El servidor no devolvió una respuesta.")

        if (!response.isSuccessful) {
            val detail = try {
                JSONObject(responseText).optString(
                    "detail",
                    "Error del servidor."
                )
            } catch (e: Exception) {
                "Error HTTP ${response.code}"
            }

            throw Exception(detail)
        }

        JSONObject(responseText)
    }
}
