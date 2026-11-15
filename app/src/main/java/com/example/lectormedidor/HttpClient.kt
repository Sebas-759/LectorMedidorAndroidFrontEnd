package com.example.lectormedidor

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

internal val serverHttpClient = OkHttpClient.Builder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(120, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()
