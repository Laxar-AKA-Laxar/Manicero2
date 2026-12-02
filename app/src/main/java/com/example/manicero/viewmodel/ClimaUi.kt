package com.example.manicero.viewmodel

import com.example.manicero.model.Clima

sealed interface ClimaUi {
    data object Ninguno : ClimaUi
    data object Cargando : ClimaUi
    data class Listo(val clima: Clima) : ClimaUi
    data class Error(val mensaje: String) : ClimaUi
}