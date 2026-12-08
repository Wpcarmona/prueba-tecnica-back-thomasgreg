package com.tienda.infrastructure.persistence.adapter;

import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import com.tienda.domain.port.ProductRepository;
import com.tienda.infrastructure.persistence.entity.ProductEntity;
import com.tienda.infrastructure.persistence.repository.ProductJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class ProductPersistenceAdapter implements ProductRepository {

    private final ProductJpaRepository jpa;

    public ProductPersistenceAdapter(ProductJpaRepository jpa) {
        this.jpa = jpa;
    }

    // Cada filtro que viene con valor agrega una condición; los vacíos se ignoran
    @Override
    public List<Product> search(ProductFilter filter) {
        Specification<ProductEntity> spec = (root, query, cb) -> cb.conjunction();

        if (StringUtils.hasText(filter.name())) {
            String pattern = "%" + filter.name().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern));
        }
        if (StringUtils.hasText(filter.category())) {
            String pattern = "%" + filter.category().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("category")), pattern));
        }
        if (filter.minPrice() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), filter.minPrice()));
        }
        if (filter.maxPrice() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), filter.maxPrice()));
        }
        if (filter.onlyActive()) {
            spec = spec.and((root, query, cb) -> cb.isTrue(root.get("active")));
        }

        return jpa.findAll(spec, Sort.by("name")).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Product> findAllActive() {
        return jpa.findByActiveTrueOrderByName().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Product> findById(Long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity = new ProductEntity();
        entity.setId(product.id());
        entity.setName(product.name());
        entity.setDescription(product.description());
        entity.setCategory(product.category());
        entity.setPrice(product.price());
        entity.setActive(product.active());
        return toDomain(jpa.save(entity));
    }

    @Override
    public void deleteById(Long id) {
        jpa.deleteById(id);
        jpa.flush();
    }

    private Product toDomain(ProductEntity entity) {
        return new Product(entity.getId(), entity.getName(), entity.getDescription(), entity.getCategory(),
                entity.getPrice(), entity.isActive());
    }
}
