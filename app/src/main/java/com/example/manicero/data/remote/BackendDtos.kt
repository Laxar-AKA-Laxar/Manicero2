package com.example.manicero.data.remote

data class UsuarioDto(
    val id: Int,
    val nombre: String,
    val alias: String,
    val correo: String,
    val telefono: String?,
    val direccion: String?,
    val rol: String
)

data class UsuarioRequestDto(
    val nombre: String,
    val alias: String,
    val correo: String,
    val telefono: String,
    val direccion: String,
    val clave: String?,
    val rol: String? = null
)

data class LoginRequestDto(
    val alias: String,
    val clave: String
)

data class ProductoDto(
    val id: Int = 0,
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val stock: Int,
    val imagenUri: String? = null,
    val codigoQr: String,
    val descripcion: String? = "",
    val presentacion: String? = "",
    val activo: Boolean = true,
    val stockMinimo: Int = 5
)

data class PedidoItemDto(
    val id: Int,
    val productoId: Int,
    val nombre: String,
    val precio: Int,
    val cantidad: Int
)

data class PedidoDto(
    val id: Int,
    val usuarioId: Int,
    val fecha: Long,
    val total: Int,
    val estado: String,
    val entrega: String,
    val items: List<PedidoItemDto>
)

data class ItemPedidoRequestDto(
    val productoId: Int,
    val cantidad: Int
)

data class PedidoRequestDto(
    val usuarioId: Int,
    val entrega: String,
    val items: List<ItemPedidoRequestDto>
)