package com.example.appalertagalpones.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// un retrofit por microservicio (cada uno con su puerto) y otro para la api externa
object RetrofitClient {

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            // log de cada petición en logcat (tag okhttp.OkHttpClient)
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
    }

    private fun crear(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val usuarios: UsuariosService by lazy { crear(ApiConfig.URL_USUARIOS).create(UsuariosService::class.java) }

    val monitoreo: MonitoreoService by lazy { crear(ApiConfig.URL_MONITOREO).create(MonitoreoService::class.java) }

    // open-meteo, no es nuestro
    val openMeteo: OpenMeteoService by lazy { crear(ApiConfig.URL_OPEN_METEO).create(OpenMeteoService::class.java) }
}
