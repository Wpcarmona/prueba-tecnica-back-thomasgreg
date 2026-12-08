package com.tienda.infrastructure.persistence.adapter;

import com.tienda.domain.model.AuditEntry;
import com.tienda.domain.port.AuditRepository;
import com.tienda.infrastructure.persistence.entity.AuditEntity;
import com.tienda.infrastructure.persistence.repository.AuditJpaRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class AuditPersistenceAdapter implements AuditRepository {

    private final AuditJpaRepository jpa;

    public AuditPersistenceAdapter(AuditJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public AuditEntry save(AuditEntry entry) {
        AuditEntity entity = new AuditEntity();
        entity.setActor(entry.actor());
        entity.setAction(entry.action());
        entity.setEntity(entry.entity());
        entity.setEntityId(entry.entityId());
        entity.setCreatedAt(entry.createdAt());
        return toDomain(jpa.save(entity));
    }

    @Override
    public List<AuditEntry> findAll() {
        return jpa.findAllByOrderByCreatedAtDescIdDesc().stream().map(this::toDomain).toList();
    }

    private AuditEntry toDomain(AuditEntity entity) {
        return new AuditEntry(entity.getId(), entity.getActor(), entity.getAction(), entity.getEntity(),
                entity.getEntityId(), entity.getCreatedAt());
    }
}
