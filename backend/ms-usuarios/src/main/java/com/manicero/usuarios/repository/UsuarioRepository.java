package com.manicero.usuarios.repository;

import com.manicero.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByAlias(String alias);

    boolean existsByAlias(String alias);
}