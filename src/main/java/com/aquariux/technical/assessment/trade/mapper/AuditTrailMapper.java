package com.aquariux.technical.assessment.trade.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;

@Mapper
public interface AuditTrailMapper {
    @Insert("""
            INSERT INTO audit_trails (module, action_type, user_id, details, timestamp) 
            VALUES (#{module}, #{actionType}, #{userId}, #{details}, #{timestamp})
            """)
    void insertAuditTrail(String module, String actionType, Long userId, String details, LocalDateTime timestamp);
}
