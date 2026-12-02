package com.example.manicero.data.remote

import com.google.gson.annotations.SerializedName

data class ClimaRespuesta(
    val current: ClimaActualDto
)

data class ClimaActualDto(
    @SerializedName("temperature_2m")
    val temperatura: Double,
    @SerializedName("weather_code")
    val codigo: Int
)