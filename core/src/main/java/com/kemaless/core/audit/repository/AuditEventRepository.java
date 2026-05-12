package com.kemaless.core.audit.repository;

import com.kemaless.core.audit.domain.AuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID> {

    @Query("""
            SELECT event
            FROM AuditEventEntity event
            WHERE (:realmCode IS NULL OR event.realmCode = :realmCode)
              AND (:fromTime IS NULL OR event.timestamp >= :fromTime)
              AND (:action IS NULL OR event.action = :action)
              AND (:status IS NULL OR event.status = :status)
            ORDER BY event.timestamp DESC
            """)
    List<AuditEventEntity> findRecentEvents(
            @Param("realmCode") String realmCode,
            @Param("fromTime") Instant fromTime,
            @Param("action") String action,
            @Param("status") String status,
            Pageable pageable
    );
}