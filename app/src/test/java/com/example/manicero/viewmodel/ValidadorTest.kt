package com.example.manicero.viewmodel

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class ValidadorTest {

    @Test
    fun `requerido rechaza el texto en blanco usando el nombre del campo`() {
        Validador.requerido("  ", "El alias") shouldBe "El alias es obligatorio"
        Validador.requerido("ana", "El alias").shouldBeNull()
    }

    @Test
    fun `nombre exige un largo minimo y no acepta numeros`() {
        Validador.nombre("") shouldBe "El nombre es obligatorio"
        Validador.nombre("Al") shouldBe "Debe tener al menos 3 caracteres"
        Validador.nombre("Ana1") shouldBe "No puede contener números"
        Validador.nombre("Ana Torres").shouldBeNull()
    }

    @Test
    fun `alias exige largo minimo y solo letras numeros o guion bajo`() {
        Validador.alias("") shouldBe "El alias es obligatorio"
        Validador.alias("ana") shouldBe "Debe tener al menos 4 caracteres"
        Validador.alias("ana-t") shouldBe "Solo letras, números y guion bajo"
        Validador.alias("ana_t").shouldBeNull()
    }

    @Test
    fun `correo exige un formato valido`() {
        Validador.correo("") shouldBe "El correo es obligatorio"
        Validador.correo("mal") shouldBe "Ingresa un correo válido"
        Validador.correo("ana@correo") shouldBe "Ingresa un correo válido"
        Validador.correo("ana@correo.cl").shouldBeNull()
    }

    @Test
    fun `telefono acepta formato chileno con o sin prefijo`() {
        Validador.telefono("") shouldBe "El teléfono es obligatorio"
        Validador.telefono("12345") shouldBe "Formato válido: +56 9 1234 5678"
        Validador.telefono("812345678") shouldBe "Formato válido: +56 9 1234 5678"
        Validador.telefono("+56 9 5678 1234").shouldBeNull()
        Validador.telefono("912345678").shouldBeNull()
    }

    @Test
    fun `clave exige largo minimo y mezclar letras con numeros`() {
        Validador.clave("") shouldBe "La contraseña es obligatoria"
        Validador.clave("ab1") shouldBe "Debe tener al menos 6 caracteres"
        Validador.clave("abcdefgh") shouldBe "Debe incluir letras y números"
        Validador.clave("12345678") shouldBe "Debe incluir letras y números"
        Validador.clave("ana12345").shouldBeNull()
    }

    @Test
    fun `confirmacion debe coincidir con la clave`() {
        Validador.confirmacion("ana12345", "") shouldBe "Repite la contraseña"
        Validador.confirmacion("ana12345", "otra") shouldBe "Las contraseñas no coinciden"
        Validador.confirmacion("ana12345", "ana12345").shouldBeNull()
    }

    @Test
    fun `requerido concuerda el genero cuando el campo es femenino`() {
        Validador.requerido("", "La contraseña", femenino = true) shouldBe
                "La contraseña es obligatoria"
        Validador.requerido("clave", "La contraseña", femenino = true).shouldBeNull()
    }
}