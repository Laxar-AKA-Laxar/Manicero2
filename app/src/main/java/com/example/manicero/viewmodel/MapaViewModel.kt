package com.example.manicero.viewmodel

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.manicero.model.Tienda
import com.example.manicero.repository.ClimaRepository
import com.example.manicero.repository.TiendaRepository
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class UbicacionUsuario(val latitud: Double, val longitud: Double)

class MapaViewModel(
    private val climaRepositorio: ClimaRepository = ClimaRepository()
) : ViewModel() {

    val tiendas: List<Tienda> = TiendaRepository.tiendas

    private val _seleccionada = MutableStateFlow<Tienda?>(null)
    val seleccionada: StateFlow<Tienda?> = _seleccionada

    private val _ubicacion = MutableStateFlow<UbicacionUsuario?>(null)
    val ubicacion: StateFlow<UbicacionUsuario?> = _ubicacion

    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso

    private val _clima = MutableStateFlow<ClimaUi>(ClimaUi.Ninguno)
    val clima: StateFlow<ClimaUi> = _clima

    private var trabajoClima: Job? = null

    fun seleccionar(tienda: Tienda?) {
        _seleccionada.value = tienda
        if (tienda == null) {
            trabajoClima?.cancel()
            _clima.value = ClimaUi.Ninguno
        } else {
            cargarClima(tienda)
        }
    }

    fun reintentarClima() {
        _seleccionada.value?.let { cargarClima(it) }
    }

    fun fijarUbicacion(latitud: Double, longitud: Double) {
        _ubicacion.value = UbicacionUsuario(latitud, longitud)
        _aviso.value = null
    }

    fun avisar(texto: String?) {
        _aviso.value = texto
    }

    fun distanciaKm(tienda: Tienda): Double? {
        val usuario = _ubicacion.value ?: return null
        val resultado = FloatArray(1)
        Location.distanceBetween(
            usuario.latitud,
            usuario.longitud,
            tienda.latitud,
            tienda.longitud,
            resultado
        )
        return resultado[0] / 1000.0
    }

    private fun cargarClima(tienda: Tienda) {
        trabajoClima?.cancel()
        trabajoClima = viewModelScope.launch {
            _clima.value = ClimaUi.Cargando
            _clima.value = try {
                ClimaUi.Listo(climaRepositorio.obtener(tienda.latitud, tienda.longitud))
            } catch (e: IOException) {
                ClimaUi.Error("Sin conexión. Revisa tu internet.")
            } catch (e: HttpException) {
                ClimaUi.Error("El servicio de clima respondió con error ${e.code()}")
            } catch (e: JsonParseException) {
                ClimaUi.Error("Respuesta inesperada del servicio de clima")
            }
        }
    }
}