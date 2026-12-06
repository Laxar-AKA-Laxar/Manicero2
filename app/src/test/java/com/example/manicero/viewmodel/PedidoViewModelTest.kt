package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.EstadoPedido
import com.example.manicero.model.Pedido
import com.example.manicero.model.PedidoItem
import com.example.manicero.model.Usuario
import com.example.manicero.repository.NotificacionRepository
import com.example.manicero.repository.PedidoRepository
import com.example.manicero.repository.StockInsuficienteException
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
class PedidoViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<PedidoRepository>()
    private val notificaciones = mockk<NotificacionRepository>()

    private val cliente = Usuario(
        id = 7,
        nombre = "Ana Torres",
        alias = "ana_t",
        correo = "ana@correo.cl",
        telefono = "+56 9 5678 1234",
        direccion = "Santiago",
        claveHash = "",
        rol = "CLIENTE"
    )
    private val admin = cliente.copy(id = 1, alias = "admin", rol = "ADMIN")

    private val pendiente = Pedido(
        id = 1,
        usuarioId = 7,
        fecha = 1L,
        total = 5000,
        estado = EstadoPedido.PENDIENTE,
        entrega = "Retiro en tienda"
    )
    private val confirmado = pendiente.copy(id = 2, estado = EstadoPedido.CONFIRMADO)
    private val entregado = pendiente.copy(id = 3, estado = EstadoPedido.ENTREGADO)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { repositorio.refrescar(any()) } just Runs
        every { repositorio.delUsuario(7) } returns flowOf(listOf(pendiente, confirmado))
        every { repositorio.todos() } returns flowOf(listOf(pendiente, confirmado, entregado))
        coEvery { notificaciones.nuevoPedido(any()) } just Runs
        coEvery { notificaciones.estadoCambiado(any(), any()) } just Runs
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = PedidoViewModel(aplicacion, repositorio, notificaciones)

    @Test
    fun `sin usuario no hay pedidos ni se consulta al servidor`() = runTest {
        val viewModel = crear()

        viewModel.pedidos.first() shouldBe emptyList()
        coVerify(exactly = 0) { repositorio.refrescar(any()) }
    }

    @Test
    fun `un cliente ve solo sus pedidos y se refresca con su id`() = runTest {
        val viewModel = crear()

        viewModel.fijarUsuario(cliente)

        viewModel.pedidos.first { it.size == 2 }.map { it.id } shouldBe listOf(1, 2)
        viewModel.esAdmin.first() shouldBe false
        coVerify(exactly = 1) { repositorio.refrescar(7) }
    }

    @Test
    fun `un administrador ve todos los pedidos y refresca sin filtro de usuario`() = runTest {
        val viewModel = crear()

        viewModel.fijarUsuario(admin)

        viewModel.pedidos.first { it.size == 3 }.size shouldBe 3
        viewModel.esAdmin.first { it } shouldBe true
        coVerify(exactly = 1) { repositorio.refrescar(null) }
    }

    @Test
    fun `el filtro deja solo los pedidos del estado elegido`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(admin)
        viewModel.pedidos.first { it.size == 3 }

        viewModel.cambiarFiltro(EstadoPedido.CONFIRMADO)

        viewModel.filtro.value shouldBe EstadoPedido.CONFIRMADO
        viewModel.pedidos.first { it.size == 1 }.first().id shouldBe 2

        viewModel.cambiarFiltro(null)

        viewModel.pedidos.first { it.size == 3 }.size shouldBe 3
    }

    @Test
    fun `cambiar la entrega actualiza la modalidad y borra el error`() {
        val viewModel = crear()

        viewModel.cambiarEntrega("Despacho a domicilio")

        viewModel.confirmar.value.entrega shouldBe "Despacho a domicilio"
        viewModel.confirmar.value.error shouldBe null
    }

    @Test
    fun `avanzar pasa al estado siguiente y avisa al cliente`() {
        coEvery { repositorio.cambiarEstado(1, EstadoPedido.CONFIRMADO) } returns true
        val viewModel = crear()

        viewModel.avanzar(pendiente)

        coVerify(exactly = 1) { repositorio.cambiarEstado(1, EstadoPedido.CONFIRMADO) }
        coVerify(exactly = 1) { notificaciones.estadoCambiado(pendiente, EstadoPedido.CONFIRMADO) }
    }

    @Test
    fun `avanzar no avisa si el servidor rechaza el cambio`() {
        coEvery { repositorio.cambiarEstado(1, EstadoPedido.CONFIRMADO) } returns false
        val viewModel = crear()

        viewModel.avanzar(pendiente)

        coVerify(exactly = 0) { notificaciones.estadoCambiado(any(), any()) }
    }

    @Test
    fun `un pedido entregado no avanza mas`() {
        val viewModel = crear()

        viewModel.avanzar(entregado)

        coVerify(exactly = 0) { repositorio.cambiarEstado(any(), any()) }
    }

    @Test
    fun `confirmar sin usuario no hace nada`() {
        val viewModel = crear()
        var navego = false

        viewModel.confirmarPedido { navego = true }

        navego shouldBe false
        coVerify(exactly = 0) { repositorio.confirmar(any(), any()) }
    }

    @Test
    fun `confirmar correcto avisa al administrador y navega con el numero de pedido`() {
        coEvery { repositorio.confirmar(7, "Retiro en tienda") } returns 12L
        val viewModel = crear()
        viewModel.fijarUsuario(cliente)
        var recibido = -1

        viewModel.confirmarPedido { recibido = it }

        recibido shouldBe 12
        viewModel.confirmar.value shouldBe ConfirmarUi()
        coVerify(exactly = 1) { notificaciones.nuevoPedido(12) }
    }

    @Test
    fun `confirmar con stock insuficiente indica que producto corregir`() {
        coEvery { repositorio.confirmar(any(), any()) } throws StockInsuficienteException("Almendras")
        val viewModel = crear()
        viewModel.fijarUsuario(cliente)
        var navego = false

        viewModel.confirmarPedido { navego = true }

        navego shouldBe false
        viewModel.confirmar.value.error shouldBe "Stock insuficiente de Almendras. Ajusta tu carrito."
        viewModel.confirmar.value.cargando shouldBe false
    }

    @Test
    fun `confirmar con el carrito vacio muestra el aviso`() {
        coEvery { repositorio.confirmar(any(), any()) } throws IllegalStateException("carrito vacio")
        val viewModel = crear()
        viewModel.fijarUsuario(cliente)

        viewModel.confirmarPedido { }

        viewModel.confirmar.value.error shouldBe "Tu carrito está vacío"
        viewModel.confirmar.value.cargando shouldBe false
    }

    @Test
    fun `confirmar sin conexion muestra el error del servidor`() {
        coEvery { repositorio.confirmar(any(), any()) } throws RuntimeException("sin red")
        val viewModel = crear()
        viewModel.fijarUsuario(cliente)

        viewModel.confirmarPedido { }

        viewModel.confirmar.value.error shouldBe "No se pudo conectar con el servidor"
        viewModel.confirmar.value.cargando shouldBe false
        coVerify(exactly = 0) { notificaciones.nuevoPedido(any()) }
    }

    @Test
    fun `items entrega los productos del pedido pedido`() = runTest {
        val item = PedidoItem(
            id = 1,
            pedidoId = 1,
            productoId = 5,
            nombre = "Almendras",
            precio = 2990,
            cantidad = 2
        )
        every { repositorio.items(1) } returns flowOf(listOf(item))
        val viewModel = crear()

        viewModel.items(1).first() shouldBe listOf(item)
    }
    @Test
    fun `cancelar avisa cuando el servidor acepta`() = runTest {
        coEvery { repositorio.cancelar(1) } returns true
        val viewModel = crear()

        viewModel.cancelar(pendiente)

        viewModel.aviso.value shouldBe "Pedido cancelado"
        coVerify(exactly = 1) { repositorio.cancelar(1) }
    }

    @Test
    fun `cancelar avisa del error si el servidor rechaza`() = runTest {
        coEvery { repositorio.cancelar(1) } returns false
        val viewModel = crear()

        viewModel.cancelar(pendiente)

        viewModel.aviso.value shouldBe "No se pudo cancelar el pedido. Revisa la conexión con el servidor"
    }
}