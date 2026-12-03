package com.manicero.pedidos.service;

import com.manicero.pedidos.client.ProductosClient;
import com.manicero.pedidos.client.ProductosClient.ProductoDto;
import com.manicero.pedidos.dto.PedidoRequest;
import com.manicero.pedidos.dto.PedidoRequest.ItemRequest;
import com.manicero.pedidos.model.EstadoPedido;
import com.manicero.pedidos.model.Pedido;
import com.manicero.pedidos.model.PedidoItem;
import com.manicero.pedidos.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository repositorio;
    private final ProductosClient productos;

    public PedidoService(PedidoRepository repositorio, ProductosClient productos) {
        this.repositorio = repositorio;
        this.productos = productos;
    }

    public List<Pedido> listar(Long usuarioId) {
        if (usuarioId == null) {
            return repositorio.findAllByOrderByFechaDesc();
        }
        return repositorio.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public Pedido obtener(Long id) {
        return buscar(id);
    }

    public Pedido crear(PedidoRequest datos) {
        List<PedidoItem> items = new ArrayList<>();
        int total = 0;
        for (ItemRequest pedido : datos.items()) {
            ProductoDto producto = productos.obtener(pedido.productoId());
            if (!Boolean.TRUE.equals(producto.activo())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El producto " + producto.nombre() + " no está disponible");
            }
            PedidoItem item = new PedidoItem();
            item.setProductoId(producto.id());
            item.setNombre(producto.nombre());
            item.setPrecio(producto.precio());
            item.setCantidad(pedido.cantidad());
            items.add(item);
            total += producto.precio() * pedido.cantidad();
        }

        List<PedidoItem> descontados = new ArrayList<>();
        try {
            for (PedidoItem item : items) {
                productos.ajustarStock(item.getProductoId(), -item.getCantidad());
                descontados.add(item);
            }
            Pedido nuevo = new Pedido();
            nuevo.setUsuarioId(datos.usuarioId());
            nuevo.setEntrega(datos.entrega());
            nuevo.setFecha(System.currentTimeMillis());
            nuevo.setEstado(EstadoPedido.PENDIENTE);
            nuevo.setTotal(total);
            nuevo.setItems(items);
            return repositorio.save(nuevo);
        } catch (RuntimeException e) {
            devolverStock(descontados);
            throw e;
        }
    }

    public Pedido cambiarEstado(Long id, String estado) {
        if (!EstadoPedido.TODOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido");
        }
        Pedido pedido = buscar(id);
        pedido.setEstado(estado);
        return repositorio.save(pedido);
    }

    public void cancelar(Long id) {
        Pedido pedido = buscar(id);
        if (!EstadoPedido.PENDIENTE.equals(pedido.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden cancelar pedidos pendientes");
        }
        devolverStock(pedido.getItems());
        repositorio.delete(pedido);
    }

    private void devolverStock(List<PedidoItem> items) {
        for (PedidoItem item : items) {
            productos.ajustarStock(item.getProductoId(), item.getCantidad());
        }
    }

    private Pedido buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
    }
}