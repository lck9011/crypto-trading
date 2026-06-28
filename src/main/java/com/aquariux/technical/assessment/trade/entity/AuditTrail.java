package com.aquariux.technical.assessment.trade.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditTrail {
    private String module;
    private String actionType;
    private Long userId;
    private String details;
    private LocalDateTime timestamp;
}
