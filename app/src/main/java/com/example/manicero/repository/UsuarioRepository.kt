package com.example.manicero.repository

import com.example.manicero.data.Seguridad
import com.example.manicero.data.remote.LoginRequestDto
import com.example.manicero.data.remote.RetrofitBackend
import com.example.manicero.data.remote.UsuarioApiService
import com.example.manicero.data.remote.UsuarioDto
import com.example.manicero.data.remote.UsuarioRequestDto
import com.example.manicero.model.Usuario

class UsuarioRepository(
    private val api: UsuarioApiService = RetrofitBackend.usuarios
) {

    suspend fun registrar(usuario: Usuario): Usuario? = try {
        api.registrar(
            UsuarioRequestDto(
                nombre = usuario.nombre,
                alias = usuario.alias,
                correo = usuario.correo,
                telefono = usuario.telefono,
                direccion = usuario.direccion,
                clave = usuario.claveHash,
                rol = usuario.rol
            )
        ).aModelo()
    } catch (e: Exception) {
        null
    }

    suspend fun autenticar(alias: String, claveHash: String): Usuario? = try {
        api.login(LoginRequestDto(alias, claveHash)).aModelo()
    } catch (e: Exception) {
        android.util.Log.e("LOGIN", "fallo login: " + e.toString())
        null
    }

    suspend fun buscarPorId(id: Int): Usuario? = try {
        api.obtener(id).aModelo()
    } catch (e: Exception) {
        null
    }

    suspend fun asegurarAdministrador() {
        try {
            api.registrar(
                UsuarioRequestDto(
                    nombre = "Administrador",
                    alias = "admin",
                    correo = "admin@admin.cl",
                    telefono = "+56 9 1234 1234",
                    direccion = "Santiago",
                    clave = Seguridad.hash("admin123"),
                    rol = "ADMIN"
                )
            )
        } catch (e: Exception) {
        }
    }

    private fun UsuarioDto.aModelo() = Usuario(
        id = id,
        nombre = nombre,
        alias = alias,
        correo = correo,
        telefono = telefono ?: "",
        direccion = direccion ?: "",
        claveHash = "",
        rol = rol
    )
}