package com.example.manicero.viewmodel

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class ValidadorProductoTest {

    @Test
    fun `nombre de producto exige al menos tres caracteres`() {
        ValidadorProducto.nombre("") shouldBe "El nombre es obligatorio"
        ValidadorProducto.nombre("Ma") shouldBe "Debe tener al menos 3 caracteres"
        ValidadorProducto.nombre("Maní").shouldBeNull()
    }

    @Test
    fun `categoria debe estar elegida`() {
        ValidadorProducto.categoria(null) shouldBe "Elige una categoría"
        ValidadorProducto.categoria("  ") shouldBe "Elige una categoría"
        ValidadorProducto.categoria("Semillas").shouldBeNull()
    }

    @Test
    fun `presentacion es obligatoria`() {
        ValidadorProducto.presentacion("") shouldBe "La presentación es obligatoria (ej. 250 g)"
        ValidadorProducto.presentacion("250 g").shouldBeNull()
    }

    @Test
    fun `precio debe ser un entero positivo y razonable`() {
        ValidadorProducto.precio("") shouldBe "El precio es obligatorio"
        ValidadorProducto.precio("abc") shouldBe "Ingresa solo números"
        ValidadorProducto.precio("0") shouldBe "Debe ser mayor a 0"
        ValidadorProducto.precio("-5") shouldBe "Debe ser mayor a 0"
        ValidadorProducto.precio("2000000") shouldBe "Valor demasiado alto"
        ValidadorProducto.precio("1990").shouldBeNull()
    }

    @Test
    fun `stock acepta cero pero no negativos`() {
        ValidadorProducto.stock("") shouldBe "El stock es obligatorio"
        ValidadorProducto.stock("x") shouldBe "Ingresa solo números"
        ValidadorProducto.stock("-1") shouldBe "No puede ser negativo"
        ValidadorProducto.stock("200000") shouldBe "Valor demasiado alto"
        ValidadorProducto.stock("0").shouldBeNull()
        ValidadorProducto.stock("30").shouldBeNull()
    }

    @Test
    fun `movimiento de salida no puede superar el stock disponible`() {
        ValidadorProducto.movimiento("", "Entrada", 10) shouldBe "Ingresa una cantidad"
        ValidadorProducto.movimiento("x", "Entrada", 10) shouldBe "Ingresa solo números"
        ValidadorProducto.movimiento("0", "Entrada", 10) shouldBe "Debe ser mayor a 0"
        ValidadorProducto.movimiento("200000", "Entrada", 10) shouldBe "Cantidad demasiado alta"
        ValidadorProducto.movimiento("11", "Salida", 10) shouldBe "No hay stock suficiente (disponible: 10)"
        ValidadorProducto.movimiento("10", "Salida", 10).shouldBeNull()
        ValidadorProducto.movimiento("500", "Entrada", 10).shouldBeNull()
    }
}