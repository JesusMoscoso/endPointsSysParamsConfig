package com.transport.config_service.models;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "sys_parameter", schema = "transport_logistics")
@Data
public class SysParameter {

    //atributos
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "param_key", unique = true, nullable = false)
    private String param_key;

    @Column(name = "value_raw", nullable = false)
    private byte[] value_raw;

    @Column(name = "is_public", nullable = false)
    private Boolean is_public = false;

    @Column(name = "format", nullable = false)
    private String format;


    private String processor;

    private String comment;

    @CreationTimestamp
    private LocalDateTime created_at;
    
    @UpdateTimestamp
    private LocalDateTime updated_at;

    private String audit_user;

    
}
