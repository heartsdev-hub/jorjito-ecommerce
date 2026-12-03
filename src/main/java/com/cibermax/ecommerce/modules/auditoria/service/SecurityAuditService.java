package com.cibermax.ecommerce.modules.auditoria.service;

import com.cibermax.ecommerce.modules.auditoria.entity.SecurityAuditEvent;
import com.cibermax.ecommerce.modules.auditoria.enums.SecurityAuditEventType;
import com.cibermax.ecommerce.modules.auditoria.repository.SecurityAuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SecurityAuditService {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);
    private final SecurityAuditEventRepository repository;

    public SecurityAuditService(SecurityAuditEventRepository repository) {
        this.repository = repository;
    }

    public void record(
            SecurityAuditEventType type,
            UUID userId,
            String ipAddress,
            String userAgent,
            boolean successful,
            String reason,
            String correlationId
    ) {
        try {
            SecurityAuditEvent event = new SecurityAuditEvent();
            event.setType(type);
            event.setUsuarioId(userId);
            event.setIpAddress(ipAddress);
            event.setUserAgent(userAgent);
            event.setSuccessful(successful);
            event.setReason(reason);
            event.setCorrelationId(correlationId);
            repository.save(event);
        } catch (RuntimeException exception) {
            log.error("No se pudo registrar el evento de auditoría de seguridad {}", type, exception);
        }
    }
}
