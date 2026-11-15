package com.example.lectormedidor

import android.net.Uri
import android.graphics.BitmapFactory
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.lectormedidor.ui.theme.Background
import com.example.lectormedidor.ui.theme.Blue
import com.example.lectormedidor.ui.theme.CardColor
import com.example.lectormedidor.ui.theme.Muted
import com.example.lectormedidor.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NewReadingScreen(onSaveReading: (ReadingRecord) -> Unit) {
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

    // Evita registrar dos veces el mismo par de reconocimientos.
    var pairSaved by remember { mutableStateOf(false) }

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

        pairSaved = false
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

                // Solo guardamos valores realmente reconocidos, nunca textos de error.
                val recognized = if (result.optBoolean("encontrado")) {
                    val value = if (tabToProcess == 0) {
                        result.optString("codigo")
                    } else {
                        result.optString("lectura")
                    }
                    value.trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }

                if (tabToProcess == 0) {
                    barcodeResult = recognized ?: "No se encontró ningún código."
                } else {
                    readingResult = recognized ?: "No se pudo reconocer la lectura."
                }

                val validCode = if (tabToProcess == 0) recognized else barcodeResult
                val validReading = if (tabToProcess == 1) recognized else readingResult

                // Al reconocer correctamente ambos campos, se guarda un único registro.
                if (!pairSaved && !validCode.isNullOrBlank() &&
                    !validReading.isNullOrBlank() &&
                    validCode != "No se encontró ningún código." &&
                    validReading != "No se pudo reconocer la lectura."
                ) {
                    onSaveReading(ReadingRecord(validCode, validReading))
                    pairSaved = true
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

        if (pairSaved) {
            Text(
                text = "✓ Código y lectura guardados en el historial temporal.",
                color = Color(0xFF4ADE80),
                fontSize = 13.sp
            )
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
