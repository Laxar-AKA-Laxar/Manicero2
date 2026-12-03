package com.example.manicero.data

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class SeguridadTest {

    @Test
    fun `hash coincide con el vector de prueba conocido de SHA-256`() {
        Seguridad.hash("abc") shouldBe
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    }

    @Test
    fun `hash entrega 64 caracteres hexadecimales`() {
        val resultado = Seguridad.hash("ana12345")

        resultado.length shouldBe 64
        resultado.all { it in "0123456789abcdef" } shouldBe true
    }

    @Test
    fun `el mismo texto siempre produce el mismo hash`() {
        Seguridad.hash("admin123") shouldBe Seguridad.hash("admin123")
    }

    @Test
    fun `textos distintos producen hashes distintos y no se guarda el texto original`() {
        Seguridad.hash("admin123") shouldNotBe Seguridad.hash("admin124")
        Seguridad.hash("admin123") shouldNotBe "admin123"
    }
}