package com.kemaless.core.audit.repository;

import io.kemalthes.core.audit.domain.AuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID> {

}