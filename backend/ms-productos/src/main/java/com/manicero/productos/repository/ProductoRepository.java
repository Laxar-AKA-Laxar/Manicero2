package com.manicero.productos.repository;

import com.manicero.productos.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findByCategoria(String categoria);

    Optional<Producto> findByCodigoQr(String codigoQr);

    boolean existsByCodigoQr(String codigoQr);

    @Modifying
    @Transactional
    @Query("update Producto p set p.stock = p.stock + :delta where p.id = :id and p.stock + :delta >= 0")
    int ajustarStock(@Param("id") Long id, @Param("delta") int delta);
}