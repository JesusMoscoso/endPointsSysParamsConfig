package com.transport.config_service.dto;

import lombok.Data;

@Data
public class UpdateParameterRequest {
    private String value;          
    private String jsonpath;       
    private Boolean allowDuplicates = false; // Por defecto no permitir duplicados
    private String operation = "replace"; // "replace", "append", "prepend", "remove" 
    private String type; // "json" o "text" - Override del tipo del parámetro
}