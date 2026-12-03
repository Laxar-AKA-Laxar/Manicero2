package com.example.manicero.viewmodel

import com.example.manicero.model.Clima
import com.example.manicero.repository.ClimaRepository
import com.google.gson.JsonParseException
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapaViewModelTest {

    private val climaRepositorio = mockk<ClimaRepository>()
    private lateinit var viewModel: MapaViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = MapaViewModel(climaRepositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al seleccionar una tienda carga el clima`() {
        coEvery { climaRepositorio.obtener(any(), any()) } returns Clima(21.0, "Despejado")
        val tienda = viewModel.tiendas.first()

        viewModel.seleccionar(tienda)

        viewModel.seleccionada.value shouldBe tienda
        viewModel.clima.value shouldBe ClimaUi.Listo(Clima(21.0, "Despejado"))
        coVerify(exactly = 1) { climaRepositorio.obtener(tienda.latitud, tienda.longitud) }
    }

    @Test
    fun `si no hay red muestra el mensaje de sin conexion`() {
        coEvery { climaRepositorio.obtener(any(), any()) } throws IOException()

        viewModel.seleccionar(viewModel.tiendas.first())

        viewModel.clima.value shouldBe ClimaUi.Error("Sin conexión. Revisa tu internet.")
    }

    @Test
    fun `si la respuesta tiene un formato invalido muestra el error correspondiente`() {
        coEvery { climaRepositorio.obtener(any(), any()) } throws JsonParseException("mal formato")

        viewModel.seleccionar(viewModel.tiendas.first())

        viewModel.clima.value shouldBe ClimaUi.Error("Respuesta inesperada del servicio de clima")
    }

    @Test
    fun `al quitar la seleccion se limpia el clima`() {
        coEvery { climaRepositorio.obtener(any(), any()) } returns Clima(21.0, "Despejado")
        viewModel.seleccionar(viewModel.tiendas.first())

        viewModel.seleccionar(null)

        viewModel.seleccionada.value.shouldBeNull()
        viewModel.clima.value shouldBe ClimaUi.Ninguno
    }

    @Test
    fun `reintentar consulta de nuevo el clima de la tienda elegida`() {
        coEvery { climaRepositorio.obtener(any(), any()) } throws IOException() andThen
                Clima(18.0, "Lluvia")
        viewModel.seleccionar(viewModel.tiendas.first())

        viewModel.reintentarClima()

        viewModel.clima.value shouldBe ClimaUi.Listo(Clima(18.0, "Lluvia"))
        coVerify(exactly = 2) { climaRepositorio.obtener(any(), any()) }
    }

    @Test
    fun `fijar la ubicacion la guarda y limpia el aviso`() {
        viewModel.avisar("Activa el GPS")

        viewModel.fijarUbicacion(-33.4, -70.6)

        viewModel.ubicacion.value shouldBe UbicacionUsuario(-33.4, -70.6)
        viewModel.aviso.value.shouldBeNull()
    }

    @Test
    fun `avisar guarda el texto del aviso`() {
        viewModel.avisar("Permiso denegado")

        viewModel.aviso.value shouldBe "Permiso denegado"
    }
}