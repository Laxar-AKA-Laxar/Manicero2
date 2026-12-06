package com.example.manicero.repository

import com.example.manicero.data.AppDatabase
import com.example.manicero.data.NotificacionDao
import com.example.manicero.data.Notificador
import com.example.manicero.data.remote.UsuarioApiService
import com.example.manicero.data.remote.UsuarioDto
import com.example.manicero.model.EstadoPedido
import com.example.manicero.model.Notificacion
import com.example.manicero.model.Pedido
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class NotificacionRepositoryTest {

    private val base = mockk<AppDatabase>()
    private val dao = mockk<NotificacionDao>(relaxed = true)
    private val notificador = mockk<Notificador>(relaxed = true)
    private val usuarios = mockk<UsuarioApiService>()
    private lateinit var repositorio: NotificacionRepository

    private val admin = UsuarioDto(1, "Administrador", "admin", "admin@admin.cl", null, null, "ADMIN")
    private val cliente = UsuarioDto(7, "Ana Torres", "ana_t", "ana@correo.cl", null, null, "CLIENTE")

    private val pedido = Pedido(
        id = 9,
        usuarioId = 7,
        fecha = 1L,
        total = 5000,
        estado = EstadoPedido.PENDIENTE,
        entrega = "Retiro en tienda"
    )

    private val aviso = Notificacion(
        id = 3,
        usuarioId = 7,
        titulo = "Tu pedido cambió de estado",
        mensaje = "Pedido #000009: Confirmado",
        fecha = 1L,
        destino = "pedidos"
    )

    @Before
    fun preparar() {
        every { base.notificacionDao() } returns dao
        repositorio = NotificacionRepository(base, notificador, usuarios)
    }

    @Test
    fun `lista devuelve las notificaciones del usuario`() = runTest {
        every { dao.observar(7) } returns flowOf(listOf(aviso))

        repositorio.lista(7).first() shouldBe listOf(aviso)
    }

    @Test
    fun `noLeidas devuelve la cantidad pendiente del usuario`() = runTest {
        every { dao.contarNoLeidas(7) } returns flowOf(4)

        repositorio.noLeidas(7).first() shouldBe 4
    }

    @Test
    fun `marcarLeida y marcarTodas delegan en el dao`() = runTest {
        repositorio.marcarLeida(3)
        repositorio.marcarTodas(7)

        coVerify(exactly = 1) { dao.marcarLeida(3) }
        coVerify(exactly = 1) { dao.marcarTodas(7) }
    }

    @Test
    fun `nuevoPedido avisa al administrador y muestra la notificacion`() = runTest {
        val guardada = slot<Notificacion>()
        coEvery { usuarios.listar() } returns listOf(cliente, admin)
        coEvery { dao.insertar(capture(guardada)) } returns 4L

        repositorio.nuevoPedido(9)

        guardada.captured.usuarioId shouldBe 1
        guardada.captured.titulo shouldBe "Nuevo pedido recibido"
        guardada.captured.mensaje shouldBe "Pedido #000009 pendiente de validación"
        guardada.captured.destino shouldBe "pedidos"
        verify(exactly = 1) {
            notificador.mostrar(4, "Nuevo pedido recibido", "Pedido #000009 pendiente de validación")
        }
    }

    @Test
    fun `nuevoPedido no hace nada si no existe el administrador`() = runTest {
        coEvery { usuarios.listar() } returns listOf(cliente)

        repositorio.nuevoPedido(9)

        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun `nuevoPedido no falla si no hay conexion`() = runTest {
        coEvery { usuarios.listar() } throws IOException("sin red")

        repositorio.nuevoPedido(9)

        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun `estadoCambiado avisa al dueno del pedido`() = runTest {
        val guardada = slot<Notificacion>()
        coEvery { dao.insertar(capture(guardada)) } returns 5L

        repositorio.estadoCambiado(pedido, EstadoPedido.CONFIRMADO)

        guardada.captured.usuarioId shouldBe 7
        guardada.captured.titulo shouldBe "Tu pedido cambió de estado"
        guardada.captured.mensaje shouldBe "Pedido #000009: Confirmado"
        verify(exactly = 1) {
            notificador.mostrar(5, "Tu pedido cambió de estado", "Pedido #000009: Confirmado")
        }
    }
}