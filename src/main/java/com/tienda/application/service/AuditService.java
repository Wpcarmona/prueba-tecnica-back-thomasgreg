package com.tienda.application.service;

import com.tienda.domain.model.AuditEntry;
import com.tienda.domain.port.AuditRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditRepository auditRepository;
    private final Clock clock;

    public AuditService(AuditRepository auditRepository, Clock clock) {
        this.auditRepository = auditRepository;
        this.clock = clock;
    }

    public void record(String actor, String action, String entity, Long entityId) {
        auditRepository.save(new AuditEntry(null, actor, action, entity, entityId, LocalDateTime.now(clock)));
    }

    public List<AuditEntry> findAll() {
        return auditRepository.findAll();
    }
}
