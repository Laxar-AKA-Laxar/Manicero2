package com.example.manicero.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface UsuarioApiService {

    @GET("api/usuarios")
    suspend fun listar(): List<UsuarioDto>

    @GET("api/usuarios/{id}")
    suspend fun obtener(@Path("id") id: Int): UsuarioDto

    @POST("api/usuarios")
    suspend fun registrar(@Body datos: UsuarioRequestDto): UsuarioDto

    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginRequestDto): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Int, @Body datos: UsuarioRequestDto): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Int): Response<Unit>
}

interface ProductoApiService {

    @GET("api/productos")
    suspend fun listar(@Query("categoria") categoria: String? = null): List<ProductoDto>

    @GET("api/productos/{id}")
    suspend fun obtener(@Path("id") id: Int): ProductoDto

    @GET("api/productos/qr/{codigo}")
    suspend fun obtenerPorQr(@Path("codigo") codigo: String): ProductoDto

    @POST("api/productos")
    suspend fun crear(@Body producto: ProductoDto): ProductoDto

    @PUT("api/productos/{id}")
    suspend fun actualizar(@Path("id") id: Int, @Body producto: ProductoDto): ProductoDto

    @PATCH("api/productos/{id}/stock")
    suspend fun ajustarStock(@Path("id") id: Int, @Query("delta") delta: Int): ProductoDto

    @DELETE("api/productos/{id}")
    suspend fun eliminar(@Path("id") id: Int): Response<Unit>
}

interface PedidoApiService {

    @GET("api/pedidos")
    suspend fun listar(@Query("usuarioId") usuarioId: Int? = null): List<PedidoDto>

    @GET("api/pedidos/{id}")
    suspend fun obtener(@Path("id") id: Int): PedidoDto

    @POST("api/pedidos")
    suspend fun crear(@Body pedido: PedidoRequestDto): PedidoDto

    @PATCH("api/pedidos/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Int, @Query("estado") estado: String): PedidoDto

    @DELETE("api/pedidos/{id}")
    suspend fun cancelar(@Path("id") id: Int): Response<Unit>
}