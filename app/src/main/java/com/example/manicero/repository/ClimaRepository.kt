package com.example.manicero.repository

import com.example.manicero.data.remote.ClimaApiService
import com.example.manicero.data.remote.RetrofitClima
import com.example.manicero.model.Clima

class ClimaRepository(
    private val servicio: ClimaApiService = RetrofitClima.servicio
) {

    suspend fun obtener(latitud: Double, longitud: Double): Clima {
        val respuesta = servicio.obtenerClima(latitud, longitud, "temperature_2m,weather_code")
        return Clima(
            temperatura = respuesta.current.temperatura,
            descripcion = describir(respuesta.current.codigo)
        )
    }

    fun describir(codigo: Int): String = when (codigo) {
        0 -> "Despejado"
        1, 2, 3 -> "Parcialmente nublado"
        45, 48 -> "Niebla"
        in 51..57 -> "Llovizna"
        in 61..67 -> "Lluvia"
        in 71..77 -> "Nieve"
        in 80..82 -> "Chubascos"
        in 85..86 -> "Chubascos de nieve"
        in 95..99 -> "Tormenta"
        else -> "Sin datos"
    }
}