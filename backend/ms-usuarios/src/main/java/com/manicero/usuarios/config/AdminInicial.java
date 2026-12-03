package com.manicero.usuarios.config;

import com.manicero.usuarios.model.Usuario;
import com.manicero.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class AdminInicial implements CommandLineRunner {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder encoder;

    public AdminInicial(UsuarioRepository repositorio, PasswordEncoder encoder) {
        this.repositorio = repositorio;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) throws Exception {
        if (repositorio.existsByAlias("admin")) {
            return;
        }
        byte[] resumen = MessageDigest.getInstance("SHA-256")
                .digest("admin123".getBytes(StandardCharsets.UTF_8));
        Usuario admin = new Usuario();
        admin.setNombre("Administrador");
        admin.setAlias("admin");
        admin.setCorreo("admin@admin.cl");
        admin.setTelefono("+56 9 1234 1234");
        admin.setDireccion("Santiago");
        admin.setClaveHash(encoder.encode(HexFormat.of().formatHex(resumen)));
        admin.setRol("ADMIN");
        repositorio.save(admin);
    }
}