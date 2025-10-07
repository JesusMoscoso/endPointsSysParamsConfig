package com.transport.config_service.dto;

import lombok.Data;

/* Clase que representa una solicitud para crear o actualizar una ruta */
@Data
public class RouteRequest {
    private String origen;
    private String destino;
    private Double precio;
}