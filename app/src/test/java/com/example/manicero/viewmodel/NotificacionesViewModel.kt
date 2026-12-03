package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.model.Notificacion
import com.example.manicero.repository.NotificacionRepository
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
class NotificacionesViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<NotificacionRepository>(relaxed = true)

    private val aviso = Notificacion(
        id = 4,
        usuarioId = 7,
        titulo = "Tu pedido cambió de estado",
        mensaje = "Pedido #000009: Confirmado",
        fecha = 1L,
        destino = "pedidos"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repositorio.lista(any()) } returns flowOf(emptyList())
        every { repositorio.noLeidas(any()) } returns flowOf(0)
        every { repositorio.lista(7) } returns flowOf(listOf(aviso))
        every { repositorio.noLeidas(7) } returns flowOf(1)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = NotificacionesViewModel(aplicacion, repositorio)

    @Test
    fun `entrega las notificaciones y las no leidas del usuario`() = runTest {
        val viewModel = crear()

        viewModel.fijarUsuario(7)

        viewModel.notificaciones.first { it.isNotEmpty() }.single() shouldBe aviso
        viewModel.noLeidas.first { it > 0 } shouldBe 1
    }

    @Test
    fun `abrir marca la notificacion como leida`() = runTest {
        val viewModel = crear()

        viewModel.abrir(aviso)

        coVerify(exactly = 1) { repositorio.marcarLeida(4) }
    }

    @Test
    fun `marcarTodas usa el usuario actual`() = runTest {
        val viewModel = crear()
        viewModel.fijarUsuario(7)

        viewModel.marcarTodas()

        coVerify(exactly = 1) { repositorio.marcarTodas(7) }
    }
}