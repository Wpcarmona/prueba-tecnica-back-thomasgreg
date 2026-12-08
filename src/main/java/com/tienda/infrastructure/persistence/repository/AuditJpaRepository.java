package com.tienda.infrastructure.persistence.repository;

import com.tienda.infrastructure.persistence.entity.AuditEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditJpaRepository extends JpaRepository<AuditEntity, Long> {

    List<AuditEntity> findAllByOrderByCreatedAtDescIdDesc();
}
