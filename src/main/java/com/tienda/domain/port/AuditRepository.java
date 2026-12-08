package com.tienda.domain.port;

import com.tienda.domain.model.AuditEntry;
import java.util.List;

public interface AuditRepository {
    AuditEntry save(AuditEntry entry);

    // Más recientes primero
    List<AuditEntry> findAll();
}
