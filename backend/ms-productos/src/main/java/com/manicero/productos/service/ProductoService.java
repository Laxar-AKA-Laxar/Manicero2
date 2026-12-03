package com.manicero.productos.service;

import com.manicero.productos.model.Producto;
import com.manicero.productos.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repositorio;

    public ProductoService(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Producto> listar(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return repositorio.findAll();
        }
        return repositorio.findByCategoria(categoria);
    }

    public Producto obtener(Long id) {
        return buscar(id);
    }

    public Producto obtenerPorQr(String codigo) {
        return repositorio.findByCodigoQr(codigo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    public Producto crear(Producto producto) {
        if (repositorio.existsByCodigoQr(producto.getCodigoQr())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El código QR ya está registrado");
        }
        producto.setId(null);
        return repositorio.save(producto);
    }

    public Producto actualizar(Long id, Producto datos) {
        Producto actual = buscar(id);
        if (!actual.getCodigoQr().equals(datos.getCodigoQr()) && repositorio.existsByCodigoQr(datos.getCodigoQr())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El código QR ya está registrado");
        }
        datos.setId(id);
        return repositorio.save(datos);
    }

    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    public Producto ajustarStock(Long id, int delta) {
        Producto producto = buscar(id);
        int nuevoStock = producto.getStock() + delta;
        if (nuevoStock < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente");
        }
        producto.setStock(nuevoStock);
        return repositorio.save(producto);
    }

    private Producto buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }
}