package com.tienda.domain.port;

import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    List<Product> search(ProductFilter filter);

    List<Product> findAllActive();

    Optional<Product> findById(Long id);

    Product save(Product product);

    void deleteById(Long id);
}
