package com.example.manicero.repository

import com.example.manicero.data.remote.LoginRequestDto
import com.example.manicero.data.remote.UsuarioApiService
import com.example.manicero.data.remote.UsuarioDto
import com.example.manicero.data.remote.UsuarioRequestDto
import com.example.manicero.model.Usuario
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import io.kotest.assertions.throwables.shouldThrow

class UsuarioRepositoryTest {

    private val api = mockk<UsuarioApiService>()
    private val repositorio = UsuarioRepository(api)

    private val dto = UsuarioDto(7, "Ana Torres", "ana_t", "ana@correo.cl", null, null, "CLIENTE")

    private val nuevo = Usuario(
        nombre = "Ana Torres",
        alias = "ana_t",
        correo = "ana@correo.cl",
        telefono = "+56 9 5678 1234",
        direccion = "Santiago",
        claveHash = "hash",
        rol = "CLIENTE"
    )

    private fun error(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "".toResponseBody()))

    @Test
    fun `registrar envia los datos y devuelve el usuario con su id`() = runTest {
        val enviado = slot<UsuarioRequestDto>()
        coEvery { api.registrar(capture(enviado)) } returns dto

        val creado = repositorio.registrar(nuevo)

        creado?.id shouldBe 7
        creado?.telefono shouldBe ""
        enviado.captured.alias shouldBe "ana_t"
        enviado.captured.clave shouldBe "hash"
        enviado.captured.rol shouldBe "CLIENTE"
    }

    @Test
    fun `registrar devuelve null si el alias ya existe`() = runTest {
        coEvery { api.registrar(any()) } throws error(409)

        repositorio.registrar(nuevo).shouldBeNull()
    }

    @Test
    fun `autenticar devuelve el usuario con credenciales correctas`() = runTest {
        coEvery { api.login(LoginRequestDto("ana_t", "hash")) } returns dto

        repositorio.autenticar("ana_t", "hash")?.alias shouldBe "ana_t"
    }

    @Test
    fun `autenticar devuelve null con credenciales incorrectas`() = runTest {
        coEvery { api.login(any()) } throws error(401)

        repositorio.autenticar("ana_t", "mala").shouldBeNull()
    }

    @Test
    fun `autenticar propaga el error si no hay conexion`() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        shouldThrow<IOException> { repositorio.autenticar("ana_t", "hash") }
    }

    @Test
    fun `registrar propaga el error si no hay conexion`() = runTest {
        coEvery { api.registrar(any()) } throws IOException("sin red")

        shouldThrow<IOException> { repositorio.registrar(nuevo) }
    }

    @Test
    fun `buscarPorId devuelve el usuario o null`() = runTest {
        coEvery { api.obtener(7) } returns dto
        coEvery { api.obtener(99) } throws error(404)

        repositorio.buscarPorId(7)?.nombre shouldBe "Ana Torres"
        repositorio.buscarPorId(99).shouldBeNull()
    }

    @Test
    fun `asegurarAdministrador crea el admin con rol ADMIN`() = runTest {
        val enviado = slot<UsuarioRequestDto>()
        coEvery { api.registrar(capture(enviado)) } returns dto

        repositorio.asegurarAdministrador()

        enviado.captured.alias shouldBe "admin"
        enviado.captured.rol shouldBe "ADMIN"
    }

    @Test
    fun `asegurarAdministrador no falla si el admin ya existe`() = runTest {
        coEvery { api.registrar(any()) } throws error(409)

        repositorio.asegurarAdministrador()

        coVerify(exactly = 1) { api.registrar(any()) }
    }
}