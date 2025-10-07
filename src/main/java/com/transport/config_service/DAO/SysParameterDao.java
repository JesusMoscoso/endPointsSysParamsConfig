package com.transport.config_service.DAO;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.transport.config_service.models.SysParameter;

public interface SysParameterDao extends JpaRepository<SysParameter, Long> {
    
    //obtener por param_key
    @Query("SELECT s FROM SysParameter s WHERE s.param_key = :paramKey")
    SysParameter findByParamKey(@Param("paramKey") String paramKey);


}
