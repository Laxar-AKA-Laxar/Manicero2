package com.example.manicero.repository

import com.example.manicero.data.AppDatabase
import com.example.manicero.data.remote.ItemPedidoRequestDto
import com.example.manicero.data.remote.PedidoApiService
import com.example.manicero.data.remote.PedidoDto
import com.example.manicero.data.remote.PedidoRequestDto
import com.example.manicero.data.remote.RetrofitBackend
import com.example.manicero.model.Pedido
import com.example.manicero.model.PedidoItem
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

class StockInsuficienteException(val producto: String) : Exception()

class PedidoRepository(
    base: AppDatabase,
    private val api: PedidoApiService = RetrofitBackend.pedidos,
    private val catalogo: ProductoRepository = ProductoRepository(base.productoDao())
) {

    private val pedidos = base.pedidoDao()
    private val carrito = base.carritoDao()

    fun delUsuario(usuarioId: Int): Flow<List<Pedido>> = pedidos.observarPorUsuario(usuarioId)

    fun todos(): Flow<List<Pedido>> = pedidos.observarTodos()

    fun items(pedidoId: Int): Flow<List<PedidoItem>> = pedidos.observarItems(pedidoId)

    suspend fun refrescar(usuarioId: Int?) {
        try {
            guardarLocal(api.listar(usuarioId))
        } catch (e: Exception) {
        }
    }

    suspend fun cambiarEstado(id: Int, estado: String): Boolean = try {
        val actualizado = api.cambiarEstado(id, estado)
        pedidos.actualizarEstado(id, actualizado.estado)
        true
    } catch (e: Exception) {
        false
    }
    suspend fun cancelar(id: Int): Boolean = try {
        val respuesta = api.cancelar(id)
        if (respuesta.isSuccessful) {
            pedidos.eliminarItems(id)
            pedidos.eliminarPedido(id)
            catalogo.refrescar()
        }
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }

    suspend fun confirmar(usuarioId: Int, entrega: String): Long {
        val lista = carrito.listar(usuarioId)
        if (lista.isEmpty()) throw IllegalStateException("carrito vacio")
        val creado = try {
            api.crear(
                PedidoRequestDto(
                    usuarioId = usuarioId,
                    entrega = entrega,
                    items = lista.map { ItemPedidoRequestDto(it.productoId, it.cantidad) }
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 409) {
                val faltante = lista.firstOrNull { it.cantidad > it.stock }?.nombre ?: "un producto"
                throw StockInsuficienteException(faltante)
            }
            throw e
        }
        guardarLocal(listOf(creado))
        carrito.vaciar(usuarioId)
        catalogo.refrescar()
        return creado.id.toLong()
    }

    private suspend fun guardarLocal(lista: List<PedidoDto>) {
        lista.forEach { dto ->
            pedidos.insertarPedido(
                Pedido(
                    id = dto.id,
                    usuarioId = dto.usuarioId,
                    fecha = dto.fecha,
                    total = dto.total,
                    estado = dto.estado,
                    entrega = dto.entrega
                )
            )
            pedidos.insertarItems(
                dto.items.map {
                    PedidoItem(
                        id = it.id,
                        pedidoId = dto.id,
                        productoId = it.productoId,
                        nombre = it.nombre,
                        precio = it.precio,
                        cantidad = it.cantidad
                    )
                }
            )
        }
    }
}