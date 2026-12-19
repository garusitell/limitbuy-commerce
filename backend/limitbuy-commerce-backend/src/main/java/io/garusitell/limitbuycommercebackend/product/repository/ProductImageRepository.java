package io.garusitell.limitbuycommercebackend.product.repository;

import io.garusitell.limitbuycommercebackend.product.domain.ProductImage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

  List<ProductImage> findAllByProductIdOrderByDisplayOrder(Long productId);

  Optional<ProductImage> findByProductIdAndId(Long productId, Long id);

  boolean existsByProductIdAndDisplayOrder(Long productId, int displayOrder);

}
