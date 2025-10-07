package com.transport.config_service.interfaces;

import java.util.List;
import com.transport.config_service.models.SysParameter;
import com.transport.config_service.dto.UpdateParameterRequest;

public interface ISysParameter {
    //obtener por param_key
   public SysParameter findByParamKey(String paramKey);
   
   //obtener todos
   public List<SysParameter> findAll();
   
   //actualizar parámetro
   public SysParameter updateParameter(String paramKey, UpdateParameterRequest updateRequest);

}
