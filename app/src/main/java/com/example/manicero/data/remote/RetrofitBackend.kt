package com.example.manicero.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitBackend {

    private const val HOST = "http://10.0.2.2"

    private fun <T> crear(puerto: Int, servicio: Class<T>): T =
        Retrofit.Builder()
            .baseUrl("$HOST:$puerto/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(servicio)

    val usuarios: UsuarioApiService by lazy { crear(8081, UsuarioApiService::class.java) }

    val productos: ProductoApiService by lazy { crear(8082, ProductoApiService::class.java) }

    val pedidos: PedidoApiService by lazy { crear(8083, PedidoApiService::class.java) }
}