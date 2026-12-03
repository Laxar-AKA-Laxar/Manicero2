package com.example.manicero.repository

import com.example.manicero.data.remote.ClimaActualDto
import com.example.manicero.data.remote.ClimaApiService
import com.example.manicero.data.remote.ClimaRespuesta
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ClimaRepositoryTest {

    private val servicio = mockk<ClimaApiService>()
    private val repositorio = ClimaRepository(servicio)

    @Test
    fun `obtener entrega la temperatura y la descripcion del clima`() = runTest {
        coEvery { servicio.obtenerClima(any(), any(), any()) } returns
                ClimaRespuesta(ClimaActualDto(temperatura = 24.5, codigo = 0))

        val clima = repositorio.obtener(-33.445, -70.66)

        clima.temperatura shouldBe 24.5
        clima.descripcion shouldBe "Despejado"
    }

    @Test
    fun `obtener consulta con las coordenadas y las variables esperadas`() = runTest {
        coEvery { servicio.obtenerClima(any(), any(), any()) } returns
                ClimaRespuesta(ClimaActualDto(temperatura = 10.0, codigo = 3))

        repositorio.obtener(-33.445, -70.66)

        coVerify(exactly = 1) {
            servicio.obtenerClima(-33.445, -70.66, "temperature_2m,weather_code")
        }
    }

    @Test
    fun `obtener propaga el error cuando no hay red`() = runTest {
        coEvery { servicio.obtenerClima(any(), any(), any()) } throws IOException("sin red")

        shouldThrow<IOException> { repositorio.obtener(-33.445, -70.66) }
    }

    @Test
    fun `describir traduce los codigos del clima a texto`() {
        repositorio.describir(0) shouldBe "Despejado"
        repositorio.describir(2) shouldBe "Parcialmente nublado"
        repositorio.describir(45) shouldBe "Niebla"
        repositorio.describir(53) shouldBe "Llovizna"
        repositorio.describir(63) shouldBe "Lluvia"
        repositorio.describir(75) shouldBe "Nieve"
        repositorio.describir(81) shouldBe "Chubascos"
        repositorio.describir(86) shouldBe "Chubascos de nieve"
        repositorio.describir(95) shouldBe "Tormenta"
        repositorio.describir(1000) shouldBe "Sin datos"
    }
}