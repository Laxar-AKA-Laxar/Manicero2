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
import io.mockk.coEvery

@OptIn(ExperimentalCoroutinesApi::class)
class GestionViewModelTest {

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
    private val nueces = almendras.copy(id = 2, nombre = "Nueces", codigoQr = "OYL-002", activo = false)
    private val pasas = almendras.copy(id = 3, nombre = "Pasas", codigoQr = "OYL-005")

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repositorio.productos } returns flowOf(listOf(almendras, nueces, pasas))
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = GestionViewModel(aplicacion, repositorio)

    @Test
    fun `por defecto muestra todos los productos`() = runTest {
        val viewModel = crear()

        viewModel.productos.first { it.isNotEmpty() }.size shouldBe 3
    }

    @Test
    fun `el filtro Activos oculta los desactivados`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarFiltro("Activos")

        viewModel.productos.first { it.size == 2 }.map { it.nombre } shouldBe
                listOf("Almendras", "Pasas")
    }

    @Test
    fun `el filtro Inactivos muestra solo los desactivados`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarFiltro("Inactivos")

        viewModel.productos.first { it.size == 1 }.single().nombre shouldBe "Nueces"
    }

    @Test
    fun `la busqueda filtra por nombre sin importar mayusculas`() = runTest {
        val viewModel = crear()
        viewModel.productos.first { it.isNotEmpty() }

        viewModel.cambiarBusqueda("PAS")

        viewModel.productos.first { it.size == 1 }.single().nombre shouldBe "Pasas"
    }

    @Test
    fun `cambiarActivo delega en el repositorio`() = runTest {
        val viewModel = crear()

        viewModel.cambiarActivo(almendras, false)

        coVerify(exactly = 1) { repositorio.cambiarActivo(1, false) }
    }
    @Test
    fun `pedirEliminar guarda el producto a la espera de confirmacion`() = runTest {
        val viewModel = crear()

        viewModel.pedirEliminar(almendras)

        viewModel.porEliminar.value shouldBe almendras
        coVerify(exactly = 0) { repositorio.eliminar(any()) }
    }

    @Test
    fun `cancelarEliminar descarta la solicitud`() = runTest {
        val viewModel = crear()
        viewModel.pedirEliminar(almendras)

        viewModel.cancelarEliminar()

        viewModel.porEliminar.value shouldBe null
        coVerify(exactly = 0) { repositorio.eliminar(any()) }
    }

    @Test
    fun `confirmarEliminar borra el producto y avisa`() = runTest {
        coEvery { repositorio.eliminar(1) } returns true
        val viewModel = crear()
        viewModel.pedirEliminar(almendras)

        viewModel.confirmarEliminar()

        viewModel.porEliminar.value shouldBe null
        viewModel.aviso.value shouldBe "Producto eliminado"
        coVerify(exactly = 1) { repositorio.eliminar(1) }
    }

    @Test
    fun `confirmarEliminar avisa del error si el servidor falla`() = runTest {
        coEvery { repositorio.eliminar(1) } returns false
        val viewModel = crear()
        viewModel.pedirEliminar(almendras)

        viewModel.confirmarEliminar()

        viewModel.aviso.value shouldBe "No se pudo eliminar el producto. Revisa la conexión con el servidor"
    }
}