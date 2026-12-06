package com.example.manicero.repository

import com.example.manicero.data.ProductoDao
import com.example.manicero.data.remote.ProductoApiService
import com.example.manicero.data.remote.ProductoDto
import com.example.manicero.data.remote.RetrofitBackend
import com.example.manicero.model.Producto
import java.util.Locale
import kotlinx.coroutines.flow.Flow

class ProductoRepository(
    private val dao: ProductoDao,
    private val api: ProductoApiService = RetrofitBackend.productos
) {

    val productos: Flow<List<Producto>> = dao.obtenerTodos()

    fun observarPorId(id: Int): Flow<Producto?> = dao.observarPorId(id)

    suspend fun buscarPorId(id: Int): Producto? = dao.buscarPorId(id)

    suspend fun buscarPorQr(codigo: String): Producto? = dao.buscarPorQr(codigo)

    suspend fun refrescar() {
        try {
            dao.insertarTodos(api.listar().map { it.aModelo() })
        } catch (e: Exception) {
        }
    }

    suspend fun guardar(producto: Producto): Boolean = try {
        dao.insertar(api.crear(producto.aDto()).aModelo())
        true
    } catch (e: Exception) {
        false
    }

    suspend fun actualizar(producto: Producto): Boolean = try {
        dao.insertar(api.actualizar(producto.id, producto.aDto()).aModelo())
        true
    } catch (e: Exception) {
        false
    }

    suspend fun cambiarActivo(id: Int, activo: Boolean) {
        val actual = dao.buscarPorId(id) ?: return
        actualizar(actual.copy(activo = activo))
    }

    suspend fun ajustarStock(id: Int, cambio: Int) {
        try {
            dao.insertar(api.ajustarStock(id, cambio).aModelo())
        } catch (e: Exception) {
        }
    }
    suspend fun eliminar(id: Int): Boolean = try {
        val respuesta = api.eliminar(id)
        if (respuesta.isSuccessful) dao.eliminar(id)
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }

    suspend fun nuevoCodigo(): String =
        "OYL-" + String.format(Locale.US, "%03d", dao.maximoId() + 1)

    suspend fun cargarDatosDePrueba() {
        try {
            if (api.listar().isEmpty()) {
                datosDePrueba.forEach { api.crear(it.aDto()) }
            }
        } catch (e: Exception) {
        }
        refrescar()
    }

    private fun ProductoDto.aModelo() = Producto(
        id = id,
        nombre = nombre,
        categoria = categoria,
        precio = precio,
        stock = stock,
        imagenUri = imagenUri,
        codigoQr = codigoQr,
        descripcion = descripcion ?: "",
        presentacion = presentacion ?: "",
        activo = activo,
        stockMinimo = stockMinimo
    )

    private fun Producto.aDto() = ProductoDto(
        id = id,
        nombre = nombre,
        categoria = categoria,
        precio = precio,
        stock = stock,
        imagenUri = imagenUri,
        codigoQr = codigoQr,
        descripcion = descripcion,
        presentacion = presentacion,
        activo = activo,
        stockMinimo = stockMinimo
    )

    private val datosDePrueba = listOf(
        Producto(
            nombre = "Almendras",
            categoria = "Frutos secos",
            precio = 2990,
            stock = 25,
            codigoQr = "OYL-001",
            presentacion = "250 g",
            descripcion = "Almendras naturales de alta calidad"
        ),
        Producto(
            nombre = "Nueces",
            categoria = "Frutos secos",
            precio = 3490,
            stock = 18,
            codigoQr = "OYL-002",
            presentacion = "250 g",
            descripcion = "Nueces peladas, ricas en grasas buenas"
        ),
        Producto(
            nombre = "Mix Premium",
            categoria = "Frutos secos",
            precio = 3990,
            stock = 40,
            codigoQr = "OYL-003",
            presentacion = "250 g",
            descripcion = "Mezcla de frutos secos seleccionados",
            stockMinimo = 10
        ),
        Producto(
            nombre = "Semillas de Chía",
            categoria = "Semillas",
            precio = 2290,
            stock = 22,
            codigoQr = "OYL-004",
            presentacion = "200 g",
            descripcion = "Semillas de chía ricas en fibra"
        ),
        Producto(
            nombre = "Pasas",
            categoria = "Deshidratados",
            precio = 2490,
            stock = 30,
            codigoQr = "OYL-005",
            presentacion = "250 g",
            descripcion = "Pasas rubias sin semilla"
        ),
        Producto(
            nombre = "Cranberries",
            categoria = "Deshidratados",
            precio = 2890,
            stock = 16,
            codigoQr = "OYL-006",
            presentacion = "200 g",
            descripcion = "Cranberries deshidratados"
        )
    )
}