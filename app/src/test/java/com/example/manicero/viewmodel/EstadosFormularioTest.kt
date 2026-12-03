package com.example.manicero.viewmodel

import com.example.manicero.model.Producto
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class EstadosFormularioTest {

    private val registroValido = RegistroUi(
        nombre = "Ana Torres",
        alias = "ana_t",
        correo = "ana@correo.cl",
        telefono = "+56 9 5678 1234",
        direccion = "Santiago",
        clave = "ana12345",
        confirmacion = "ana12345"
    )

    private val productoValido = FormProductoUi(
        nombre = "Maní",
        categoria = "Frutos secos",
        precio = "1990",
        stock = "30",
        presentacion = "300 g"
    )

    private val almendras = Producto(
        id = 1,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 25,
        codigoQr = "OYL-001"
    )

    @Test
    fun `login vacio no muestra errores hasta intentar entrar`() {
        val estado = LoginUi()

        estado.errAlias.shouldBeNull()
        estado.errClave.shouldBeNull()
        estado.valido shouldBe false
    }

    @Test
    fun `login vacio muestra errores despues de intentar entrar`() {
        val estado = LoginUi(intento = true)

        estado.errAlias shouldBe "El alias es obligatorio"
        estado.errClave shouldBe "La contraseña es obligatoria"
    }

    @Test
    fun `login con alias y clave es valido`() {
        LoginUi(alias = "ana", clave = "x").valido shouldBe true
    }

    @Test
    fun `registro con todos los datos correctos es valido y sin errores`() {
        registroValido.valido shouldBe true
        registroValido.errNombre.shouldBeNull()
        registroValido.errAlias.shouldBeNull()
        registroValido.errCorreo.shouldBeNull()
        registroValido.errTelefono.shouldBeNull()
        registroValido.errClave.shouldBeNull()
        registroValido.errConfirmacion.shouldBeNull()
    }

    @Test
    fun `registro con alias ya usado se marca como invalido`() {
        val estado = registroValido.copy(aliasEnUso = "ana_t")

        estado.errAlias shouldBe "Ese alias ya está en uso"
        estado.valido shouldBe false
    }

    @Test
    fun `registro con contrasenas distintas muestra el error de confirmacion`() {
        val estado = registroValido.copy(confirmacion = "otra123")

        estado.errConfirmacion shouldBe "Las contraseñas no coinciden"
        estado.valido shouldBe false
    }

    @Test
    fun `registro vacio muestra los errores solo despues de intentar`() {
        RegistroUi().errNombre.shouldBeNull()

        val estado = RegistroUi(intento = true)

        estado.errNombre shouldBe "El nombre es obligatorio"
        estado.errAlias shouldBe "El alias es obligatorio"
        estado.errCorreo shouldBe "El correo es obligatorio"
        estado.errTelefono shouldBe "El teléfono es obligatorio"
        estado.errClave shouldBe "La contraseña es obligatoria"
    }

    @Test
    fun `formulario de producto completo es valido`() {
        productoValido.valido shouldBe true
    }

    @Test
    fun `formulario de producto sin categoria exige elegirla al intentar guardar`() {
        productoValido.copy(categoria = null).errCategoria.shouldBeNull()

        val estado = productoValido.copy(categoria = null, intento = true)

        estado.errCategoria shouldBe "Elige una categoría"
        estado.valido shouldBe false
    }

    @Test
    fun `precio no numerico muestra el error en el formulario de producto`() {
        productoValido.copy(precio = "abc").errPrecio shouldBe "Ingresa solo números"
    }

    @Test
    fun `movimiento no muestra error hasta escribir una cantidad`() {
        MovimientoUi(almendras).error.shouldBeNull()
        MovimientoUi(almendras, intento = true).error shouldBe "Ingresa una cantidad"
    }

    @Test
    fun `movimiento de salida mayor al stock muestra el error`() {
        val estado = MovimientoUi(almendras, tipo = "Salida", cantidad = "30")

        estado.error shouldBe "No hay stock suficiente (disponible: 25)"
    }

    @Test
    fun `movimiento de entrada con cantidad valida no tiene error`() {
        MovimientoUi(almendras, tipo = "Entrada", cantidad = "30").error.shouldBeNull()
    }
}