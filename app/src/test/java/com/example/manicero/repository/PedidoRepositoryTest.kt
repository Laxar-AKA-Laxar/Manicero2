package com.example.manicero.repository

import com.example.manicero.data.AppDatabase
import com.example.manicero.data.CarritoDao
import com.example.manicero.data.PedidoDao
import com.example.manicero.data.remote.PedidoApiService
import com.example.manicero.data.remote.PedidoDto
import com.example.manicero.data.remote.PedidoItemDto
import com.example.manicero.data.remote.PedidoRequestDto
import com.example.manicero.model.ItemCarritoDetalle
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class PedidoRepositoryTest {

    private val base = mockk<AppDatabase>()
    private val pedidoDao = mockk<PedidoDao>(relaxed = true)
    private val carritoDao = mockk<CarritoDao>(relaxed = true)
    private val api = mockk<PedidoApiService>()
    private val catalogo = mockk<ProductoRepository>(relaxed = true)
    private lateinit var repositorio: PedidoRepository

    private val carrito = listOf(
        ItemCarritoDetalle(productoId = 1, nombre = "Almendras", precio = 2990, stock = 25, cantidad = 2)
    )

    private val creado = PedidoDto(
        id = 9,
        usuarioId = 3,
        fecha = 1L,
        total = 5980,
        estado = "Pendiente de Validación",
        entrega = "Retiro en tienda",
        items = listOf(PedidoItemDto(1, 1, "Almendras", 2990, 2))
    )

    @Before
    fun preparar() {
        every { base.pedidoDao() } returns pedidoDao
        every { base.carritoDao() } returns carritoDao
        repositorio = PedidoRepository(base, api, catalogo)
    }

    private fun error(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "".toResponseBody()))

    @Test
    fun `confirmar crea el pedido, lo guarda local, vacia el carrito y refresca el catalogo`() = runTest {
        val enviado = slot<PedidoRequestDto>()
        coEvery { carritoDao.listar(3) } returns carrito
        coEvery { api.crear(capture(enviado)) } returns creado

        val id = repositorio.confirmar(3, "Retiro en tienda")

        id shouldBe 9L
        enviado.captured.usuarioId shouldBe 3
        enviado.captured.items.single().cantidad shouldBe 2
        coVerify(exactly = 1) { pedidoDao.insertarPedido(match { it.id == 9 }) }
        coVerify(exactly = 1) { carritoDao.vaciar(3) }
        coVerify(exactly = 1) { catalogo.refrescar() }
    }

    @Test
    fun `confirmar con carrito vacio lanza error y no llama al servidor`() = runTest {
        coEvery { carritoDao.listar(3) } returns emptyList()

        shouldThrow<IllegalStateException> { repositorio.confirmar(3, "Retiro en tienda") }

        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test
    fun `confirmar con stock insuficiente lanza StockInsuficienteException`() = runTest {
        coEvery { carritoDao.listar(3) } returns listOf(carrito.first().copy(cantidad = 30))
        coEvery { api.crear(any()) } throws error(409)

        val falla = shouldThrow<StockInsuficienteException> {
            repositorio.confirmar(3, "Retiro en tienda")
        }

        falla.producto shouldBe "Almendras"
        coVerify(exactly = 0) { carritoDao.vaciar(any()) }
    }

    @Test
    fun `confirmar propaga otros errores del servidor`() = runTest {
        coEvery { carritoDao.listar(3) } returns carrito
        coEvery { api.crear(any()) } throws error(500)

        shouldThrow<HttpException> { repositorio.confirmar(3, "Retiro en tienda") }
    }

    @Test
    fun `cambiarEstado actualiza el estado local cuando el servidor acepta`() = runTest {
        coEvery { api.cambiarEstado(9, "Confirmado") } returns creado.copy(estado = "Confirmado")

        repositorio.cambiarEstado(9, "Confirmado") shouldBe true

        coVerify(exactly = 1) { pedidoDao.actualizarEstado(9, "Confirmado") }
    }

    @Test
    fun `cambiarEstado devuelve false si falla la conexion`() = runTest {
        coEvery { api.cambiarEstado(any(), any()) } throws IOException("sin red")

        repositorio.cambiarEstado(9, "Confirmado") shouldBe false

        coVerify(exactly = 0) { pedidoDao.actualizarEstado(any(), any()) }
    }

    @Test
    fun `refrescar guarda en local los pedidos y sus items`() = runTest {
        coEvery { api.listar(any()) } returns listOf(creado)

        repositorio.refrescar(3)

        coVerify(exactly = 1) { pedidoDao.insertarPedido(match { it.id == 9 && it.total == 5980 }) }
        coVerify(exactly = 1) { pedidoDao.insertarItems(match { it.single().pedidoId == 9 }) }
    }

    @Test
    fun `refrescar no falla si no hay conexion`() = runTest {
        coEvery { api.listar(any()) } throws IOException("sin red")

        repositorio.refrescar(null)

        coVerify(exactly = 0) { pedidoDao.insertarPedido(any()) }
    }
    @Test
    fun `cancelar elimina el pedido local y refresca el stock cuando el servidor acepta`() = runTest {
        coEvery { api.cancelar(9) } returns Response.success(Unit)

        repositorio.cancelar(9) shouldBe true

        coVerify(exactly = 1) { pedidoDao.eliminarItems(9) }
        coVerify(exactly = 1) { pedidoDao.eliminarPedido(9) }
        coVerify(exactly = 1) { catalogo.refrescar() }
    }

    @Test
    fun `cancelar no toca lo local si el servidor rechaza`() = runTest {
        coEvery { api.cancelar(9) } returns Response.error<Unit>(409, "".toResponseBody())

        repositorio.cancelar(9) shouldBe false

        coVerify(exactly = 0) { pedidoDao.eliminarPedido(any()) }
    }

    @Test
    fun `cancelar devuelve false si no hay conexion`() = runTest {
        coEvery { api.cancelar(9) } throws IOException("sin red")

        repositorio.cancelar(9) shouldBe false
    }
}