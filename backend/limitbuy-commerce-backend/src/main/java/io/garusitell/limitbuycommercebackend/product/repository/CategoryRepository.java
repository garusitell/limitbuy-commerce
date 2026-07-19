package io.garusitell.limitbuycommercebackend.product.repository;

import io.garusitell.limitbuycommercebackend.product.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
