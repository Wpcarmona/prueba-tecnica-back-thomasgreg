package com.tienda.domain.model;

import java.time.LocalDateTime;

public record AuditEntry(Long id, String actor, String action, String entity, Long entityId, LocalDateTime createdAt) {
}
