package com.example.lectormedidor

// Solo datos en memoria: no usa Room, SQLite ni archivos.
data class ReadingRecord(
    val codigo: String,
    val lectura: String,
    val timestamp: Long = System.currentTimeMillis()
)
