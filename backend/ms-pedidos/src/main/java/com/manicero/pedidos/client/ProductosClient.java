package com.manicero.pedidos.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductosClient {

    private final RestClient cliente;

    public ProductosClient(@Value("${productos.url}") String url) {
        this.cliente = RestClient.builder().baseUrl(url).build();
    }

    public ProductoDto obtener(Long id) {
        try {
            return cliente.get()
                    .uri("/api/productos/{id}", id)
                    .retrieve()
                    .body(ProductoDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto " + id + " no existe");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ms-productos no está disponible");
        }
    }

    public void ajustarStock(Long id, int delta) {
        try {
            cliente.patch()
                    .uri("/api/productos/{id}/stock?delta={delta}", id, delta)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente para el producto " + id);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ms-productos no está disponible");
        }
    }

    public record ProductoDto(Long id, String nombre, Integer precio, Integer stock, Boolean activo) {
    }
}