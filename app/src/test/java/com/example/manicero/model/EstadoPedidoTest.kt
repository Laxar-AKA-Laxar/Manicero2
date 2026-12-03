package com.example.manicero.model

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class EstadoPedidoTest {

    @Test
    fun `el pedido avanza por los estados en orden`() {
        EstadoPedido.siguiente(EstadoPedido.PENDIENTE) shouldBe EstadoPedido.CONFIRMADO
        EstadoPedido.siguiente(EstadoPedido.CONFIRMADO) shouldBe EstadoPedido.PREPARADO
        EstadoPedido.siguiente(EstadoPedido.PREPARADO) shouldBe EstadoPedido.ENTREGADO
    }

    @Test
    fun `un pedido entregado no tiene estado siguiente`() {
        EstadoPedido.siguiente(EstadoPedido.ENTREGADO).shouldBeNull()
    }

    @Test
    fun `un estado desconocido no tiene siguiente`() {
        EstadoPedido.siguiente("Cancelado").shouldBeNull()
    }

    @Test
    fun `la lista de estados tiene los cuatro del caso en orden`() {
        EstadoPedido.todos shouldBe listOf(
            "Pendiente de Validación",
            "Confirmado",
            "Preparado",
            "Entregado"
        )
    }
}