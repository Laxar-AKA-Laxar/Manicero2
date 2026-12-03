package com.example.manicero.viewmodel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import com.example.manicero.model.Producto
import com.example.manicero.repository.CarritoRepository
import com.example.manicero.repository.ProductoRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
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
class DetalleViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val productos = mockk<ProductoRepository>()
    private val carrito = mockk<CarritoRepository>()

    private val producto = Producto(
        id = 5,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 2,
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

    private fun crear(actual: Producto? = producto): DetalleViewModel {
        every { productos.observarPorId(5) } returns flowOf(actual)
        return DetalleViewModel(aplicacion, SavedStateHandle(mapOf("id" to 5)), productos, carrito)
    }

    @Test
    fun `subir no supera el stock del producto`() = runTest {
        val viewModel = crear()
        viewModel.producto.first { it != null }

        viewModel.subir()
        viewModel.subir()
        viewModel.subir()

        viewModel.cantidad.value shouldBe 2
    }

    @Test
    fun `bajar no baja de uno`() = runTest {
        val viewModel = crear()
        viewModel.producto.first { it != null }

        viewModel.subir()
        viewModel.bajar()
        viewModel.bajar()

        viewModel.cantidad.value shouldBe 1
    }

    @Test
    fun `subir sin producto cargado no cambia la cantidad`() = runTest {
        val viewModel = crear(null)

        viewModel.subir()

        viewModel.cantidad.value shouldBe 1
    }

    @Test
    fun `agregar con stock suficiente muestra exito y reinicia la cantidad`() = runTest {
        coEvery { carrito.agregar(3, producto, 2) } returns true
        val viewModel = crear()
        viewModel.producto.first { it != null }
        viewModel.subir()

        viewModel.agregar(3)

        viewModel.mensaje.value shouldBe MensajeUi("Agregado al carrito", true)
        viewModel.cantidad.value shouldBe 1
    }

    @Test
    fun `agregar sin stock suficiente muestra el error`() = runTest {
        coEvery { carrito.agregar(3, producto, 1) } returns false
        val viewModel = crear()
        viewModel.producto.first { it != null }

        viewModel.agregar(3)

        viewModel.mensaje.value shouldBe
                MensajeUi("No hay stock suficiente para esa cantidad", false)
    }

    @Test
    fun `agregar sin producto no llama al carrito`() = runTest {
        val viewModel = crear(null)

        viewModel.agregar(3)

        coVerify(exactly = 0) { carrito.agregar(any(), any(), any()) }
    }
}