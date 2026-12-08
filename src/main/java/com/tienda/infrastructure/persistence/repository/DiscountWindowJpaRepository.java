package com.tienda.infrastructure.persistence.repository;

import com.tienda.infrastructure.persistence.entity.DiscountWindowEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountWindowJpaRepository extends JpaRepository<DiscountWindowEntity, Integer> {
}
