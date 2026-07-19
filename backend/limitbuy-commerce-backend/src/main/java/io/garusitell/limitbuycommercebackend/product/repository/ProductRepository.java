package io.garusitell.limitbuycommercebackend.product.repository;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
