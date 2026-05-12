package io.kemalthes.core.audit.service;

import io.kemalthes.core.audit.domain.AuditEventEntity;
import io.kemalthes.core.audit.domain.event.AuditEvent;
import io.kemalthes.core.audit.repository.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    @Async
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleAuditEvent(AuditEvent event) {
        log.debug("Processing audit event async: {}", event.action());

        AuditEventEntity entity = AuditEventEntity.builder()
                .timestamp(Instant.now())
                .actorType(event.actorType())
                .actorId(event.actorId())
                .realmCode(event.realmCode())
                .action(event.action())
                .resourceType(event.resourceType())
                .resourceId(event.resourceId())
                .status(event.status())
                .ip(event.ip())
                .userAgent(event.userAgent())
                .metadata(event.metadata())
                .build();
        try {
            auditEventRepository.save(entity);
        } catch (Exception e) {
            log.error("Failed to save audit event to database", e);
        }
    }
}

