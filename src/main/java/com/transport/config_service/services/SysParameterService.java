package com.transport.config_service.services;

import java.util.Base64;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.transport.config_service.DAO.SysParameterDao;
import com.transport.config_service.interfaces.ISysParameter;
import com.transport.config_service.models.SysParameter;
import com.transport.config_service.dto.UpdateParameterRequest;
import com.transport.config_service.exceptions.DuplicateValueException;

@Service
public class SysParameterService implements ISysParameter {

    // Inyección del DAO que maneja la entidad SysParameter (acceso a BD)
    @Autowired 
    private SysParameterDao sysParameterDao;

    // Buscar un parámetro por su clave (paramKey)
    @Override
    public SysParameter findByParamKey(String paramKey) {
        return sysParameterDao.findByParamKey(paramKey);
    }

    // Obtener todos los parámetros del sistema
    @Override
    public java.util.List<SysParameter> findAll() {
        return sysParameterDao.findAll();
    }

    /**
     * Actualiza un parámetro existente (texto o JSON).
     * Si es JSON, puede hacerlo completo o parcialmente (con JSONPath).
     */
    @Override
    public SysParameter updateParameter(String paramKey, UpdateParameterRequest updateRequest) {
        // Buscar parámetro en la base de datos
        SysParameter existingParam = sysParameterDao.findByParamKey(paramKey);
        if (existingParam == null) {
            throw new RuntimeException("Parámetro no encontrado: " + paramKey);
        }

        byte[] newValueRaw;

        // Determinar el tipo a usar: si viene en el request, se usa ese; si no, el de la BD
        String effectiveType;
        if (updateRequest.getType() != null && !updateRequest.getType().trim().isEmpty()) {
            effectiveType = updateRequest.getType().trim();
        } else {
            effectiveType = existingParam.getFormat();
        }
        
        // Si es JSON, lo maneja un método especializado
        if ("json".equalsIgnoreCase(effectiveType)) {
            newValueRaw = updateJsonParameter(existingParam, updateRequest);
        } else {
            // Si no, se trata como texto (plain)
            newValueRaw = updateTextParameter(updateRequest);
        }

        // Actualizar el valor en la entidad y guardar en BD
        existingParam.setValue_raw(newValueRaw);
        
        return sysParameterDao.save(existingParam);
    }

    /**
     * Agregar una nueva ruta al tarifario
     */
    public SysParameter addRoute(String paramKey, com.transport.config_service.dto.RouteRequest routeRequest) {
        // Buscar el parámetro existente
        SysParameter existingParam = sysParameterDao.findByParamKey(paramKey);
        if (existingParam == null) {
            throw new RuntimeException("Parámetro no encontrado: " + paramKey);
        }

        // Crear el objeto de la nueva ruta como JSON string
        String newRouteJson = String.format(
            "{\"origen\":\"%s\",\"destino\":\"%s\",\"precio\":%s}",
            routeRequest.getOrigen(),
            routeRequest.getDestino(),
            routeRequest.getPrecio()
        );


        

        // Usar el sistema existente con append
        UpdateParameterRequest updateRequest = new UpdateParameterRequest();
        updateRequest.setType("json");
        updateRequest.setJsonpath("$.tarifarioAPagarPorTonelada");
        updateRequest.setValue(newRouteJson);
        updateRequest.setOperation("append");
        updateRequest.setAllowDuplicates(false);

        // Delegar al método existente
        return updateParameter(paramKey, updateRequest);
    }

    /**
     * Para parámetros simples (texto, número, boolean, etc.)
     */
    private byte[] updateTextParameter(UpdateParameterRequest updateRequest) {
        String textValue = updateRequest.getValue();
        return textValue.getBytes(StandardCharsets.UTF_8);
    }
    
    /**
     * Maneja parámetros JSON (completos o parciales)
     */
    private byte[] updateJsonParameter(SysParameter existingParam, UpdateParameterRequest updateRequest) {
        if (updateRequest.getJsonpath() != null && !updateRequest.getJsonpath().trim().isEmpty()) {
            // Si viene un JSONPath, actualiza solo una parte del JSON
            return updateJsonWithPath(
                existingParam.getValue_raw(),
                updateRequest.getJsonpath(),
                updateRequest.getValue(),
                updateRequest.getAllowDuplicates(),
                updateRequest.getOperation()
            );
        } else {
            // Si no hay JSONPath, reemplaza todo el JSON
            String jsonValue = updateRequest.getValue();
            try {
                // Detecta si el valor anterior estaba en Base64
                Base64.getDecoder().decode(existingParam.getValue_raw());
                // Si sí, guardar también como Base64
                return Base64.getEncoder().encode(jsonValue.getBytes(StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                // Si no, guardar en texto plano
                return jsonValue.getBytes(StandardCharsets.UTF_8);
            }
        }
    }

    /**
     * Actualiza parte de un JSON usando un path (ej: $.usuarios[0].nombre)
     * Puede agregar, eliminar o reemplazar valores dentro de arrays u objetos.
     */
    private byte[] updateJsonWithPath(byte[] currentValueRaw, String jsonPath, String newValue, Boolean allowDuplicates, String operation) {
        try {
            String currentJson;
            
            // Intenta decodificar Base64, si no lo logra, lo trata como texto normal
            try {
                currentJson = new String(Base64.getDecoder().decode(currentValueRaw), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                currentJson = new String(currentValueRaw, StandardCharsets.UTF_8);
            }
            
            // Parsear el JSON actual
            Configuration conf = Configuration.defaultConfiguration();
            Object document = conf.jsonProvider().parse(currentJson);
            
            // Intentar parsear el nuevo valor (puede ser JSON o string)
            Object parsedNewValue;
            try {
                parsedNewValue = conf.jsonProvider().parse(newValue);
            } catch (Exception e) {
                parsedNewValue = newValue;
            }
            
            // Determinar qué tipo de operación se hará (append, prepend, remove, replace)
            if ("append".equals(operation)) {
                document = handleAppendOperation(document, jsonPath, parsedNewValue, allowDuplicates, conf);
            } else if ("prepend".equals(operation)) {
                document = handlePrependOperation(document, jsonPath, parsedNewValue, allowDuplicates, conf);
            } else if ("remove".equals(operation)) {
                document = handleRemoveOperation(document, jsonPath, parsedNewValue, conf);
            } else {
                // Reemplazo total del valor en el path
                document = JsonPath.using(conf).parse(document).set(jsonPath, parsedNewValue).json();
            }
            
            // Convertir de nuevo a texto
            String updatedJson = conf.jsonProvider().toJson(document);
            
            // Devolver con el mismo formato original (Base64 o texto plano)
            try {
                Base64.getDecoder().decode(currentValueRaw);
                return Base64.getEncoder().encode(updatedJson.getBytes(StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                return updatedJson.getBytes(StandardCharsets.UTF_8);
            }
            
        } catch (Exception e) {
            throw new RuntimeException("Error actualizando JSON con path '" + jsonPath + "': " + e.getMessage(), e);
        }
    }

    /**
     * Agrega un nuevo elemento al final del array indicado por el JSONPath.
     * Si allowDuplicates es false, lanza excepción si ya existe.
     */
    @SuppressWarnings("unchecked")
    private Object handleAppendOperation(Object document, String jsonPath, Object newValue, Boolean allowDuplicates, Configuration conf) {
        try {
            Object currentValue;
            try {
                currentValue = JsonPath.using(conf).parse(document).read(jsonPath);
            } catch (Exception e) {
                // Si no existe el path, crea un array nuevo
                java.util.List<Object> newArray = new java.util.ArrayList<>();
                newArray.add(newValue);
                return JsonPath.using(conf).parse(document).set(jsonPath, newArray).json();
            }

            // Asegura que no queden arrays anidados (problema típico de JSONPath)
            java.util.List<Object> currentArray = flattenToActualArray(currentValue);

            // Evita duplicados si no se permiten
            if (!allowDuplicates && currentArray.contains(newValue)) {
                throw new DuplicateValueException("El valor '" + newValue + "' ya existe en el array en el path: " + jsonPath);
            }

            // Agrega al final
            currentArray.add(newValue);
            
            // Actualiza el documento con el nuevo array
            return JsonPath.using(conf).parse(document).set(jsonPath, currentArray).json();
        } catch (DuplicateValueException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error en operación append: " + e.getMessage(), e);
        }
    }
    
    /**
     * Desenreda arrays anidados que aparecen al usar filtros JSONPath.
     */
    private java.util.List<Object> flattenToActualArray(Object value) {
        if (!(value instanceof java.util.List)) {
            return new java.util.ArrayList<>();
        }
        
        java.util.List<?> list = (java.util.List<?>) value;
        
        // Si el array tiene un solo elemento que es otro array, seguir desenredando
        while (list.size() == 1 && list.get(0) instanceof java.util.List) {
            list = (java.util.List<?>) list.get(0);
        }
        
        // Retorna una copia modificable del array "real"
        return new java.util.ArrayList<>(list);
    }

    /**
     * Agrega un nuevo elemento al inicio del array 
     */
    private Object handlePrependOperation(Object document, String jsonPath, Object newValue, Boolean allowDuplicates, Configuration conf) {
        try {
            Object currentValue;
            try {
                currentValue = JsonPath.using(conf).parse(document).read(jsonPath);
            } catch (Exception e) {
                java.util.List<Object> newArray = new java.util.ArrayList<>();
                newArray.add(newValue);
                return JsonPath.using(conf).parse(document).set(jsonPath, newArray).json();
            }

            java.util.List<Object> currentArray = flattenToActualArray(currentValue);

            if (!allowDuplicates && currentArray.contains(newValue)) {
                throw new DuplicateValueException("El valor '" + newValue + "' ya existe en el array en el path: " + jsonPath);
            }

            // Agrega al inicio
            currentArray.add(0, newValue);
            
            return JsonPath.using(conf).parse(document).set(jsonPath, currentArray).json();
        } catch (DuplicateValueException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error en operación prepend: " + e.getMessage(), e);
        }
    }

    /**
     * Elimina un elemento del array en la posición indicada.
     */
    private Object handleRemoveOperation(Object document, String jsonPath, Object valueToRemove, Configuration conf) {
        try {
            Object currentValue;
            try {
                currentValue = JsonPath.using(conf).parse(document).read(jsonPath);
            } catch (Exception e) {
                return document; // Si no existe el path, no hace nada
            }

            java.util.List<Object> currentArray = flattenToActualArray(currentValue);
            
            if (currentArray.isEmpty()) {
                return document; // Nada que eliminar
            }

            // Quita el elemento
            currentArray.remove(valueToRemove);
            
            return JsonPath.using(conf).parse(document).set(jsonPath, currentArray).json();
        } catch (Exception e) {
            throw new RuntimeException("Error en operación remove: " + e.getMessage(), e);
        }
    }

}
