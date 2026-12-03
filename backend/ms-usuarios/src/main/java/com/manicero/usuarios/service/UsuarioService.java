package com.manicero.usuarios.service;

import com.manicero.usuarios.dto.LoginRequest;
import com.manicero.usuarios.dto.UsuarioRequest;
import com.manicero.usuarios.dto.UsuarioResponse;
import com.manicero.usuarios.model.Usuario;
import com.manicero.usuarios.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder encoder) {
        this.repositorio = repositorio;
        this.encoder = encoder;
    }

    public List<UsuarioResponse> listar() {
        return repositorio.findAll().stream().map(UsuarioResponse::desde).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    public UsuarioResponse crear(UsuarioRequest datos) {
        if (datos.clave() == null || datos.clave().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave es obligatoria");
        }
        if (repositorio.existsByAlias(datos.alias())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El alias ya está registrado");
        }
        Usuario usuario = new Usuario();
        copiarDatos(usuario, datos);
        usuario.setClaveHash(encoder.encode(datos.clave()));
        usuario.setRol(datos.rol() == null || datos.rol().isBlank() ? "CLIENTE" : datos.rol());
        return UsuarioResponse.desde(repositorio.save(usuario));
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest datos) {
        Usuario usuario = buscar(id);
        if (!usuario.getAlias().equals(datos.alias()) && repositorio.existsByAlias(datos.alias())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El alias ya está registrado");
        }
        copiarDatos(usuario, datos);
        if (datos.clave() != null && !datos.clave().isBlank()) {
            usuario.setClaveHash(encoder.encode(datos.clave()));
        }
        if (datos.rol() != null && !datos.rol().isBlank()) {
            usuario.setRol(datos.rol());
        }
        return UsuarioResponse.desde(repositorio.save(usuario));
    }

    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    public UsuarioResponse login(LoginRequest datos) {
        Usuario usuario = repositorio.findByAlias(datos.alias())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Alias o clave incorrectos"));
        if (!encoder.matches(datos.clave(), usuario.getClaveHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Alias o clave incorrectos");
        }
        return UsuarioResponse.desde(usuario);
    }

    private Usuario buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void copiarDatos(Usuario usuario, UsuarioRequest datos) {
        usuario.setNombre(datos.nombre());
        usuario.setAlias(datos.alias());
        usuario.setCorreo(datos.correo());
        usuario.setTelefono(datos.telefono());
        usuario.setDireccion(datos.direccion());
    }
}