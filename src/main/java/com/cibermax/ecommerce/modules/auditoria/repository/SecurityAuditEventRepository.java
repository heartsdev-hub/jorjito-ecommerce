package com.cibermax.ecommerce.modules.auditoria.repository;

import com.cibermax.ecommerce.modules.auditoria.entity.SecurityAuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SecurityAuditEventRepository extends JpaRepository<SecurityAuditEvent, UUID> {
}
