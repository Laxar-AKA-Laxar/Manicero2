package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.Producto
import com.example.manicero.repository.ProductoRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EscanerViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<ProductoRepository>()

    private val producto = Producto(
        id = 1,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 10,
        codigoQr = "OYL-001"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = EscanerViewModel(aplicacion, repositorio)

    @Test
    fun `procesar un codigo existente entrega el producto`() {
        coEvery { repositorio.buscarPorQr("OYL-001") } returns producto
        val viewModel = crear()

        viewModel.procesar("  OYL-001 ")

        viewModel.resultado.value shouldBe ResultadoQr.Encontrado(producto)
    }

    @Test
    fun `procesar un codigo desconocido informa que no se encontro`() {
        coEvery { repositorio.buscarPorQr("XXX") } returns null
        val viewModel = crear()

        viewModel.procesar("XXX")

        viewModel.resultado.value shouldBe ResultadoQr.NoEncontrado("XXX")
    }

    @Test
    fun `procesar un codigo vacio no consulta`() {
        val viewModel = crear()

        viewModel.procesar("   ")

        viewModel.resultado.value shouldBe ResultadoQr.Ninguno
        coVerify(exactly = 0) { repositorio.buscarPorQr(any()) }
    }

    @Test
    fun `no vuelve a procesar mientras hay un resultado`() {
        coEvery { repositorio.buscarPorQr("OYL-001") } returns producto
        val viewModel = crear()

        viewModel.procesar("OYL-001")
        viewModel.procesar("OYL-001")

        coVerify(exactly = 1) { repositorio.buscarPorQr("OYL-001") }
    }

    @Test
    fun `buscar manual con el campo vacio muestra el error`() {
        val viewModel = crear()

        viewModel.buscarManual()

        viewModel.errorManual.value shouldBe "El código es obligatorio"
        coVerify(exactly = 0) { repositorio.buscarPorQr(any()) }
    }

    @Test
    fun `buscar manual con un codigo valido lo procesa`() {
        coEvery { repositorio.buscarPorQr("OYL-001") } returns producto
        val viewModel = crear()
        viewModel.cambiarManual("OYL-001")

        viewModel.buscarManual()

        viewModel.resultado.value shouldBe ResultadoQr.Encontrado(producto)
    }

    @Test
    fun `limpiar reinicia el resultado y el campo manual`() {
        coEvery { repositorio.buscarPorQr("OYL-001") } returns producto
        val viewModel = crear()
        viewModel.cambiarManual("OYL-001")
        viewModel.buscarManual()

        viewModel.limpiar()

        viewModel.resultado.value shouldBe ResultadoQr.Ninguno
        viewModel.manual.value shouldBe ""
    }
}