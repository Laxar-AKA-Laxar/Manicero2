package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.ItemCarritoDetalle
import com.example.manicero.repository.CarritoRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarritoViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<CarritoRepository>(relaxed = true)

    private val almendras = ItemCarritoDetalle(1, "Almendras", 1000, 10, 2)
    private val nueces = ItemCarritoDetalle(2, "Nueces", 500, 5, 1)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repositorio.items(any()) } returns flowOf(emptyList())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = CarritoViewModel(aplicacion, repositorio)

    @Test
    fun `el total y la cantidad se calculan con los items del usuario`() = runTest {
        every { repositorio.items(7) } returns flowOf(listOf(almendras, nueces))
        val viewModel = crear()

        viewModel.fijarUsuario(7)

        viewModel.total.first { it > 0 } shouldBe 2500
        viewModel.cantidadTotal.first { it > 0 } shouldBe 3
    }

    @Test
    fun `subir en el stock maximo muestra un aviso y luego lo oculta`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(7)

        viewModel.subir(almendras.copy(cantidad = 10))

        viewModel.aviso.value shouldBe "Stock máximo de Almendras: 10 un"
        coVerify(exactly = 0) { repositorio.cambiarCantidad(any(), any(), any()) }
        advanceTimeBy(3000)
        runCurrent()
        viewModel.aviso.value.shouldBeNull()
    }

    @Test
    fun `subir aumenta la cantidad en uno`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(7)

        viewModel.subir(almendras)

        coVerify(exactly = 1) { repositorio.cambiarCantidad(7, 1, 3) }
    }

    @Test
    fun `bajar disminuye la cantidad pero no baja de uno`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(7)

        viewModel.bajar(almendras)
        viewModel.bajar(nueces)

        coVerify(exactly = 1) { repositorio.cambiarCantidad(7, 1, 1) }
        coVerify(exactly = 0) { repositorio.cambiarCantidad(7, 2, any()) }
    }

    @Test
    fun `quitar elimina el producto del carrito del usuario`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(7)

        viewModel.quitar(almendras)

        coVerify(exactly = 1) { repositorio.quitar(7, 1) }
    }
}