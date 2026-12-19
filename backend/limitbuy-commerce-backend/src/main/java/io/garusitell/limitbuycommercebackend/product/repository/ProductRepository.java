package io.garusitell.limitbuycommercebackend.product.repository;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductImageResult;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select product from Product product where product.id = :id")
  Optional<Product> findByIdForImageUpdate(@Param("id") Long id);

  interface RepresentativeImage {
    Long getProductId();

    String getImageUrl();
  }

  @Query("""
      select image.product.id as productId, image.imageUrl as imageUrl
      from ProductImage image
      where image.product.id in :productIds
        and image.displayOrder = (
          select min(candidate.displayOrder)
          from ProductImage candidate
          where candidate.product.id = image.product.id
        )
      """)
  List<RepresentativeImage> findRepresentativeImages(@Param("productIds") Collection<Long> productIds);

  @Query("""
      select new io.garusitell.limitbuycommercebackend.product.application.result.ProductImageResult(
        image.id, image.imageUrl, image.displayOrder
      )
      from ProductImage image
      where image.product.id = :productId
      order by image.displayOrder
      """)
  List<ProductImageResult> findOrderedImages(@Param("productId") Long productId);

  Page<Product> findAllByStatus(ProductStatus status, Pageable pageable);
}
