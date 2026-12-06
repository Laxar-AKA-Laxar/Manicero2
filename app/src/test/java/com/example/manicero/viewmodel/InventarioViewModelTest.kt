package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.Producto
import com.example.manicero.repository.ProductoRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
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
class InventarioViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<ProductoRepository>()

    private val almendras = Producto(
        id = 1,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 3,
        codigoQr = "OYL-001"
    )
    private val nueces = almendras.copy(id = 2, nombre = "Nueces", codigoQr = "OYL-002", stock = 18)
    private val pasas = almendras.copy(id = 3, nombre = "Pasas", codigoQr = "OYL-005", stock = 2, activo = false)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repositorio.productos } returns flowOf(listOf(almendras, nueces, pasas))
        coEvery { repositorio.ajustarStock(any(), any()) } just Runs
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = InventarioViewModel(aplicacion, repositorio)

    @Test
    fun `por defecto muestra todos los productos`() = runTest {
        val viewModel = crear()

        viewModel.productos.first { it.isNotEmpty() }.size shouldBe 3
    }

    @Test
    fun `el filtro Stock bajo deja los productos en o bajo su minimo`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarFiltro("Stock bajo")

        viewModel.filtro.value shouldBe "Stock bajo"
        viewModel.productos.first { it.size == 2 }.map { it.nombre } shouldBe
                listOf("Almendras", "Pasas")
    }

    @Test
    fun `la busqueda filtra por nombre sin importar mayusculas`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarBusqueda("NUE")

        viewModel.busqueda.value shouldBe "NUE"
        viewModel.productos.first { it.size == 1 }.first().nombre shouldBe "Nueces"
    }

    @Test
    fun `el contador de stock bajo cuenta solo productos activos`() = runTest {
        val viewModel = crear()

        viewModel.cantidadBajos.first { it > 0 } shouldBe 1
    }

    @Test
    fun `abrir y cerrar el movimiento actualiza el estado`() {
        val viewModel = crear()

        viewModel.abrirMovimiento(almendras)

        viewModel.movimiento.value?.producto shouldBe almendras
        viewModel.movimiento.value?.tipo shouldBe "Entrada"

        viewModel.cerrarMovimiento()

        viewModel.movimiento.value.shouldBeNull()
    }

    @Test
    fun `cambiar tipo y cantidad modifica el movimiento abierto`() {
        val viewModel = crear()
        viewModel.abrirMovimiento(almendras)

        viewModel.cambiarTipo("Salida")
        viewModel.cambiarCantidad("2")

        viewModel.movimiento.value?.tipo shouldBe "Salida"
        viewModel.movimiento.value?.cantidad shouldBe "2"
    }

    @Test
    fun `sin movimiento abierto los cambios y la confirmacion no hacen nada`() {
        val viewModel = crear()

        viewModel.cambiarTipo("Salida")
        viewModel.cambiarCantidad("2")
        viewModel.confirmarMovimiento()

        viewModel.movimiento.value.shouldBeNull()
        coVerify(exactly = 0) { repositorio.ajustarStock(any(), any()) }
    }

    @Test
    fun `confirmar sin cantidad muestra el error y no llama al servidor`() {
        val viewModel = crear()
        viewModel.abrirMovimiento(almendras)

        viewModel.confirmarMovimiento()

        viewModel.movimiento.value?.intento shouldBe true
        viewModel.movimiento.value?.error shouldBe "Ingresa una cantidad"
        coVerify(exactly = 0) { repositorio.ajustarStock(any(), any()) }
    }

    @Test
    fun `una salida mayor al stock se rechaza`() {
        val viewModel = crear()
        viewModel.abrirMovimiento(almendras)
        viewModel.cambiarTipo("Salida")
        viewModel.cambiarCantidad("10")

        viewModel.confirmarMovimiento()

        viewModel.movimiento.value?.error shouldBe "No hay stock suficiente (disponible: 3)"
        coVerify(exactly = 0) { repositorio.ajustarStock(any(), any()) }
    }

    @Test
    fun `una entrada valida suma al stock y cierra el movimiento`() {
        val viewModel = crear()
        viewModel.abrirMovimiento(almendras)
        viewModel.cambiarCantidad("10")

        viewModel.confirmarMovimiento()

        coVerify(exactly = 1) { repositorio.ajustarStock(1, 10) }
        viewModel.movimiento.value.shouldBeNull()
    }

    @Test
    fun `una salida valida resta al stock y cierra el movimiento`() {
        val viewModel = crear()
        viewModel.abrirMovimiento(almendras)
        viewModel.cambiarTipo("Salida")
        viewModel.cambiarCantidad("2")

        viewModel.confirmarMovimiento()

        coVerify(exactly = 1) { repositorio.ajustarStock(1, -2) }
        viewModel.movimiento.value.shouldBeNull()
    }
}