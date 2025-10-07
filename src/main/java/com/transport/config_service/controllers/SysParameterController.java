package com.transport.config_service.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.transport.config_service.models.SysParameter;
import com.transport.config_service.dto.UpdateParameterRequest;
import com.transport.config_service.dto.RouteRequest;
import com.transport.config_service.services.SysParameterService;
import org.springframework.web.bind.annotation.PostMapping;
import java.util.List;


@RestController
@RequestMapping("/config/sys_parameters")
public class SysParameterController  {
    
    @Autowired
    private SysParameterService sysParameterService;


    @GetMapping("/all")
    public ResponseEntity<?> getAllParameters() {
        try {
            List<SysParameter> allParams = sysParameterService.findAll();
            return ResponseEntity.ok(allParams);
        } catch (Exception e) {
            return ResponseEntity.ok("Error: " + e.getMessage());
        }
    }

    @GetMapping("/{param_key}")
    public ResponseEntity<SysParameter> getSysParameter(@PathVariable("param_key") String paramKey) {
        SysParameter sysParameter = sysParameterService.findByParamKey(paramKey);
        if (sysParameter != null) {
            return ResponseEntity.ok(sysParameter);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{param_key}")
    public ResponseEntity<?> updateParameter(@PathVariable("param_key") String paramKey, 
                                           @RequestBody UpdateParameterRequest updateRequest) {
        try {
            // Validar solo que el valor no sea null
            if (updateRequest.getValue() == null || updateRequest.getValue().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El campo 'value' es obligatorio");
            }

            SysParameter updatedParam = sysParameterService.updateParameter(paramKey, updateRequest);
            
            return ResponseEntity.ok(updatedParam);
            
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error interno: " + e.getMessage());
        }
    }

    /* Agrega una nueva ruta a un parámetro existente */
    @PostMapping("/{param_key}/routes")
    public ResponseEntity<?> addRoute(@PathVariable("param_key") String paramKey, 
                                     @RequestBody RouteRequest routeRequest) {
        try {
            // Validar campos obligatorios
            if (routeRequest.getOrigen() == null || routeRequest.getOrigen().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El campo 'origen' es obligatorio");
            }
            if (routeRequest.getDestino() == null || routeRequest.getDestino().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El campo 'destino' es obligatorio");
            }
            if (routeRequest.getPrecio() == null) {
                return ResponseEntity.badRequest().body("El campo 'precio' es obligatorio");
            }

            
            SysParameter updatedParam = sysParameterService.addRoute(paramKey, routeRequest);
            
            return ResponseEntity.ok(updatedParam);
            
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error interno: " + e.getMessage());
        }
    }

}
