package io.garusitell.limitbuycommercebackend.product.repository;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

  Slice<Product> findByStatus(ProductStatus status, Pageable pageable);

  Slice<Product> findByStatusAndCategoryId(
      ProductStatus status,
      Long categoryId,
      Pageable pageable
  );

  Slice<Product> findByStatusAndNameContainingIgnoreCase(
      ProductStatus status,
      String keyword,
      Pageable pageable
  );

  Slice<Product> findByStatusAndCategoryIdAndNameContainingIgnoreCase(
      ProductStatus status,
      Long categoryId,
      String keyword,
      Pageable pageable
  );

  Optional<Product> findByIdAndStatus(Long id, ProductStatus status);

  Page<Product> findAllByStatus(ProductStatus status, Pageable pageable);
}
