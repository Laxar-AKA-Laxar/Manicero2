package com.example.manicero.repository

import com.example.manicero.data.CarritoDao
import com.example.manicero.model.ItemCarrito
import com.example.manicero.model.Producto
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CarritoRepositoryTest {

    private val dao = mockk<CarritoDao>(relaxed = true)
    private val repositorio = CarritoRepository(dao)

    private val producto = Producto(
        id = 1,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 5,
        codigoQr = "OYL-001"
    )

    @Test
    fun `agregar crea el item cuando no existe`() = runTest {
        val guardado = slot<ItemCarrito>()
        coEvery { dao.buscar(3, 1) } returns null
        coEvery { dao.guardar(capture(guardado)) } returns Unit

        repositorio.agregar(3, producto, 2) shouldBe true

        guardado.captured.cantidad shouldBe 2
        guardado.captured.id shouldBe 0
    }

    @Test
    fun `agregar suma la cantidad al item existente`() = runTest {
        val guardado = slot<ItemCarrito>()
        coEvery { dao.buscar(3, 1) } returns ItemCarrito(id = 9, usuarioId = 3, productoId = 1, cantidad = 2)
        coEvery { dao.guardar(capture(guardado)) } returns Unit

        repositorio.agregar(3, producto, 2) shouldBe true

        guardado.captured.id shouldBe 9
        guardado.captured.cantidad shouldBe 4
    }

    @Test
    fun `agregar rechaza si supera el stock`() = runTest {
        coEvery { dao.buscar(3, 1) } returns ItemCarrito(id = 9, usuarioId = 3, productoId = 1, cantidad = 4)

        repositorio.agregar(3, producto, 2) shouldBe false

        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test
    fun `cambiarCantidad, quitar y vaciar delegan en el dao`() = runTest {
        repositorio.cambiarCantidad(3, 1, 4)
        repositorio.quitar(3, 1)
        repositorio.vaciar(3)

        coVerify(exactly = 1) { dao.actualizarCantidad(3, 1, 4) }
        coVerify(exactly = 1) { dao.quitar(3, 1) }
        coVerify(exactly = 1) { dao.vaciar(3) }
    }
}