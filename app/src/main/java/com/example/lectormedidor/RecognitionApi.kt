package com.example.lectormedidor

import android.net.Uri
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import okhttp3.Request
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

internal fun reconocerImagen(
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
