package com.example.manicero.repository

import com.example.manicero.data.ProductoDao
import com.example.manicero.data.remote.ProductoApiService
import com.example.manicero.data.remote.ProductoDto
import com.example.manicero.model.Producto
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

class ProductoRepositoryTest {

    private val dao = mockk<ProductoDao>(relaxed = true)
    private val api = mockk<ProductoApiService>()
    private lateinit var repositorio: ProductoRepository

    private val dto = ProductoDto(
        id = 5,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 10,
        codigoQr = "OYL-001",
        descripcion = null,
        presentacion = null
    )

    private val local = Producto(
        id = 5,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 10,
        codigoQr = "OYL-001"
    )

    @Before
    fun preparar() {
        every { dao.obtenerTodos() } returns flowOf(emptyList())
        repositorio = ProductoRepository(dao, api)
    }

    @Test
    fun `refrescar guarda en local los productos del servidor`() = runTest {
        val guardados = slot<List<Producto>>()
        coEvery { api.listar(any()) } returns listOf(dto)
        coEvery { dao.insertarTodos(capture(guardados)) } returns Unit

        repositorio.refrescar()

        guardados.captured.single().nombre shouldBe "Almendras"
        guardados.captured.single().descripcion shouldBe ""
    }

    @Test
    fun `refrescar no toca la base local si no hay conexion`() = runTest {
        coEvery { api.listar(any()) } throws IOException("sin red")

        repositorio.refrescar()

        coVerify(exactly = 0) { dao.insertarTodos(any()) }
    }

    @Test
    fun `guardar crea el producto en el servidor y copia el resultado a local`() = runTest {
        coEvery { api.crear(any()) } returns dto

        repositorio.guardar(local.copy(id = 0))

        coVerify(exactly = 1) { dao.insertar(match { it.id == 5 && it.nombre == "Almendras" }) }
    }

    @Test
    fun `guardar no toca la base local si el servidor falla`() = runTest {
        coEvery { api.crear(any()) } throws IOException("sin red")

        repositorio.guardar(local)

        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun `actualizar envia el id correcto al servidor`() = runTest {
        coEvery { api.actualizar(5, any()) } returns dto.copy(precio = 3500)

        repositorio.actualizar(local.copy(precio = 3500))

        coVerify(exactly = 1) { api.actualizar(5, any()) }
        coVerify(exactly = 1) { dao.insertar(match { it.precio == 3500 }) }
    }

    @Test
    fun `cambiarActivo desactiva el producto en el servidor`() = runTest {
        val enviado = slot<ProductoDto>()
        coEvery { dao.buscarPorId(5) } returns local
        coEvery { api.actualizar(5, capture(enviado)) } returns dto.copy(activo = false)

        repositorio.cambiarActivo(5, false)

        enviado.captured.activo shouldBe false
    }

    @Test
    fun `cambiarActivo no llama al servidor si el producto no existe local`() = runTest {
        coEvery { dao.buscarPorId(99) } returns null

        repositorio.cambiarActivo(99, false)

        coVerify(exactly = 0) { api.actualizar(any(), any()) }
    }

    @Test
    fun `ajustarStock actualiza el stock local con la respuesta del servidor`() = runTest {
        coEvery { api.ajustarStock(5, -3) } returns dto.copy(stock = 7)

        repositorio.ajustarStock(5, -3)

        coVerify(exactly = 1) { dao.insertar(match { it.stock == 7 }) }
    }

    @Test
    fun `ajustarStock no cambia nada si el servidor rechaza`() = runTest {
        coEvery { api.ajustarStock(5, -50) } throws IOException("conflicto")

        repositorio.ajustarStock(5, -50)

        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun `nuevoCodigo continua desde el mayor id`() = runTest {
        coEvery { dao.maximoId() } returns 6

        repositorio.nuevoCodigo() shouldBe "OYL-007"
    }

    @Test
    fun `cargarDatosDePrueba crea 6 productos si el servidor esta vacio`() = runTest {
        coEvery { api.listar(any()) } returns emptyList()
        coEvery { api.crear(any()) } returns dto

        repositorio.cargarDatosDePrueba()

        coVerify(exactly = 6) { api.crear(any()) }
    }

    @Test
    fun `cargarDatosDePrueba no crea nada si el servidor ya tiene productos`() = runTest {
        coEvery { api.listar(any()) } returns listOf(dto)

        repositorio.cargarDatosDePrueba()

        coVerify(exactly = 0) { api.crear(any()) }
    }
    @Test
    fun `eliminar borra el producto local si el servidor responde bien`() = runTest {
        coEvery { api.eliminar(5) } returns Response.success(Unit)

        repositorio.eliminar(5) shouldBe true

        coVerify(exactly = 1) { dao.eliminar(5) }
    }

    @Test
    fun `eliminar no toca la base local si el servidor rechaza`() = runTest {
        coEvery { api.eliminar(5) } returns Response.error<Unit>(404, "".toResponseBody())

        repositorio.eliminar(5) shouldBe false

        coVerify(exactly = 0) { dao.eliminar(any()) }
    }

    @Test
    fun `eliminar devuelve false si no hay conexion`() = runTest {
        coEvery { api.eliminar(5) } throws IOException("sin red")

        repositorio.eliminar(5) shouldBe false
    }
    @Test
    fun `guardar devuelve true cuando el servidor acepta`() = runTest {
        coEvery { api.crear(any()) } returns dto

        repositorio.guardar(local.copy(id = 0)) shouldBe true
    }

    @Test
    fun `guardar devuelve false si el servidor falla`() = runTest {
        coEvery { api.crear(any()) } throws IOException("sin red")

        repositorio.guardar(local) shouldBe false
    }

    @Test
    fun `actualizar devuelve false si el servidor falla`() = runTest {
        coEvery { api.actualizar(any(), any()) } throws IOException("sin red")

        repositorio.actualizar(local) shouldBe false
    }
}