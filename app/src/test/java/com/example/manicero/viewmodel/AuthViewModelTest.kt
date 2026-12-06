package com.example.manicero.viewmodel

import android.app.Application
import com.example.manicero.data.Seguridad
import com.example.manicero.data.SesionLocal
import com.example.manicero.model.Usuario
import com.example.manicero.repository.UsuarioRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<UsuarioRepository>()
    private val sesion = mockk<SesionLocal>(relaxed = true)

    private val ana = Usuario(
        id = 7,
        nombre = "Ana Torres",
        alias = "ana_t",
        correo = "ana@correo.cl",
        telefono = "+56 9 5678 1234",
        direccion = "Santiago",
        claveHash = "hash",
        rol = "CLIENTE"
    )

    private val registroValido = RegistroUi(
        nombre = "Ana Torres",
        alias = "ana_t",
        correo = "ana@correo.cl",
        telefono = "+56 9 5678 1234",
        direccion = "Santiago",
        clave = "ana12345",
        confirmacion = "ana12345"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { repositorio.asegurarAdministrador() } just Runs
        every { sesion.obtener() } returns -1
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear() = AuthViewModel(aplicacion, repositorio, sesion)

    @Test
    fun `al iniciar asegura el administrador y queda listo sin sesion`() {
        val viewModel = crear()

        viewModel.listo.value shouldBe true
        viewModel.usuario.value.shouldBeNull()
        coVerify(exactly = 1) { repositorio.asegurarAdministrador() }
    }

    @Test
    fun `al iniciar recupera la sesion guardada`() {
        every { sesion.obtener() } returns 7
        coEvery { repositorio.buscarPorId(7) } returns ana

        val viewModel = crear()

        viewModel.usuario.value shouldBe ana
        viewModel.listo.value shouldBe true
    }

    @Test
    fun `iniciar sesion con campos vacios no consulta al repositorio`() {
        val viewModel = crear()
        var entro = false

        viewModel.iniciarSesion { entro = true }

        entro shouldBe false
        viewModel.login.value.errAlias shouldBe "El alias es obligatorio"
        viewModel.login.value.errClave shouldBe "La contraseña es obligatoria"
        coVerify(exactly = 0) { repositorio.autenticar(any(), any()) }
    }

    @Test
    fun `iniciar sesion correcto guarda la sesion y limpia el formulario`() {
        coEvery { repositorio.autenticar("ana_t", Seguridad.hash("ana12345")) } returns ana
        val viewModel = crear()
        var entro = false
        viewModel.cambiarLoginAlias("  Ana_T ")
        viewModel.cambiarLoginClave("ana12345")

        viewModel.iniciarSesion { entro = true }

        entro shouldBe true
        viewModel.usuario.value shouldBe ana
        viewModel.login.value shouldBe LoginUi()
        verify(exactly = 1) { sesion.guardar(7) }
    }

    @Test
    fun `iniciar sesion con credenciales incorrectas muestra el error`() {
        coEvery { repositorio.autenticar(any(), any()) } returns null
        val viewModel = crear()
        var entro = false
        viewModel.cambiarLoginAlias("ana_t")
        viewModel.cambiarLoginClave("mala1234")

        viewModel.iniciarSesion { entro = true }

        entro shouldBe false
        viewModel.login.value.error shouldBe "Alias o contraseña incorrectos"
        viewModel.login.value.cargando shouldBe false
        viewModel.usuario.value.shouldBeNull()
        verify(exactly = 0) { sesion.guardar(any()) }
    }

    @Test
    fun `escribir en el formulario de login borra el error anterior`() {
        coEvery { repositorio.autenticar(any(), any()) } returns null
        val viewModel = crear()
        viewModel.cambiarLoginAlias("ana_t")
        viewModel.cambiarLoginClave("mala1234")
        viewModel.iniciarSesion { }

        viewModel.cambiarLoginClave("otra1234")

        viewModel.login.value.error.shouldBeNull()
    }

    @Test
    fun `registrar con datos validos crea el cliente con la clave cifrada`() {
        val enviado = slot<Usuario>()
        coEvery { repositorio.registrar(capture(enviado)) } answers { enviado.captured.copy(id = 7) }
        val viewModel = crear()
        var entro = false
        viewModel.actualizarRegistro {
            registroValido.copy(alias = "Ana_T", correo = " ana@correo.cl ")
        }

        viewModel.registrar { entro = true }

        entro shouldBe true
        enviado.captured.alias shouldBe "ana_t"
        enviado.captured.correo shouldBe "ana@correo.cl"
        enviado.captured.rol shouldBe "CLIENTE"
        enviado.captured.claveHash shouldBe Seguridad.hash("ana12345")
        enviado.captured.claveHash shouldNotBe "ana12345"
        viewModel.usuario.value?.id shouldBe 7
        viewModel.registro.value shouldBe RegistroUi()
        verify(exactly = 1) { sesion.guardar(7) }
    }

    @Test
    fun `registrar con un alias repetido marca el campo y no inicia sesion`() {
        coEvery { repositorio.registrar(any()) } returns null
        val viewModel = crear()
        var entro = false
        viewModel.actualizarRegistro { registroValido }

        viewModel.registrar { entro = true }

        entro shouldBe false
        viewModel.registro.value.aliasEnUso shouldBe "ana_t"
        viewModel.registro.value.errAlias shouldBe "Ese alias ya está en uso"
        viewModel.registro.value.cargando shouldBe false
        verify(exactly = 0) { sesion.guardar(any()) }
    }

    @Test
    fun `registrar con el formulario vacio no consulta al repositorio`() {
        val viewModel = crear()
        var entro = false

        viewModel.registrar { entro = true }

        entro shouldBe false
        viewModel.registro.value.intento shouldBe true
        viewModel.registro.value.errNombre shouldBe "El nombre es obligatorio"
        coVerify(exactly = 0) { repositorio.registrar(any()) }
    }

    @Test
    fun `cerrar sesion borra la sesion local y el usuario`() {
        coEvery { repositorio.autenticar(any(), any()) } returns ana
        val viewModel = crear()
        viewModel.cambiarLoginAlias("ana_t")
        viewModel.cambiarLoginClave("ana12345")
        viewModel.iniciarSesion { }

        viewModel.cerrarSesion()

        viewModel.usuario.value.shouldBeNull()
        verify(exactly = 1) { sesion.cerrar() }
    }
    @Test
    fun `iniciar sesion sin conexion muestra el error de conexion y no guarda la sesion`() {
        coEvery { repositorio.autenticar(any(), any()) } throws IOException("sin red")
        val viewModel = crear()
        var entro = false
        viewModel.cambiarLoginAlias("ana_t")
        viewModel.cambiarLoginClave("ana12345")

        viewModel.iniciarSesion { entro = true }

        entro shouldBe false
        viewModel.login.value.error shouldBe "No se pudo conectar con el servidor"
        viewModel.login.value.cargando shouldBe false
        verify(exactly = 0) { sesion.guardar(any()) }
    }

    @Test
    fun `registrar sin conexion muestra el error de conexion y no inicia sesion`() {
        coEvery { repositorio.registrar(any()) } throws IOException("sin red")
        val viewModel = crear()
        var entro = false
        viewModel.actualizarRegistro { registroValido }

        viewModel.registrar { entro = true }

        entro shouldBe false
        viewModel.registro.value.error shouldBe "No se pudo conectar con el servidor"
        viewModel.registro.value.cargando shouldBe false
        verify(exactly = 0) { sesion.guardar(any()) }
    }
}