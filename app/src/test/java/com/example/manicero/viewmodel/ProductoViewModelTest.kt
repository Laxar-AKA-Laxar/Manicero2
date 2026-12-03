package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.Producto
import com.example.manicero.repository.ProductoRepository
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductoViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<ProductoRepository>(relaxed = true)

    private val almendras = Producto(
        id = 1,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 10,
        codigoQr = "OYL-001"
    )
    private val chia = almendras.copy(id = 2, nombre = "Chía", categoria = "Semillas", codigoQr = "OYL-004")
    private val oculto = almendras.copy(id = 3, nombre = "Oculto", codigoQr = "OYL-009", activo = false)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repositorio.productos } returns flowOf(listOf(almendras, chia, oculto))
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = ProductoViewModel(aplicacion, repositorio)

    @Test
    fun `al iniciar carga los datos de prueba`() {
        crear()

        coVerify(exactly = 1) { repositorio.cargarDatosDePrueba() }
    }

    @Test
    fun `el catalogo solo muestra productos activos`() = runTest {
        val viewModel = crear()

        viewModel.productos.first { it.isNotEmpty() }.map { it.nombre } shouldBe
                listOf("Almendras", "Chía")
    }

    @Test
    fun `filtrar por categoria deja solo esa categoria`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarCategoria("Semillas")

        viewModel.productos.first { it.size == 1 }.single().nombre shouldBe "Chía"
        viewModel.categoria.value shouldBe "Semillas"
    }

    @Test
    fun `buscar filtra por nombre`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarBusqueda("alm")

        viewModel.productos.first { it.size == 1 }.single().nombre shouldBe "Almendras"
        viewModel.busqueda.value shouldBe "alm"
    }
}