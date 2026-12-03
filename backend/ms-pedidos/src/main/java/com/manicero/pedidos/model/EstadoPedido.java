package com.manicero.pedidos.model;

import java.util.List;

public final class EstadoPedido {

    public static final String PENDIENTE = "Pendiente de Validación";
    public static final String CONFIRMADO = "Confirmado";
    public static final String PREPARADO = "Preparado";
    public static final String ENTREGADO = "Entregado";

    public static final List<String> TODOS = List.of(PENDIENTE, CONFIRMADO, PREPARADO, ENTREGADO);

    private EstadoPedido() {
    }
}