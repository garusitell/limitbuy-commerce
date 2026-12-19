package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import java.time.LocalDateTime;
import java.util.List;

public record AdminProductDetailResult(
    Long id,
    String productNumber,
    String name,
    String description,
    long price,
    ProductStatus status,
    CategorySummaryResult category,
    String representativeImageUrl,
    List<ProductImageResult> images,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static AdminProductDetailResult of(
      Product product,
      CategorySummaryResult category
  ) {
    return of(product, category, List.of());
  }

  public static AdminProductDetailResult of(
      Product product, CategorySummaryResult category, List<ProductImageResult> images
  ) {
    return new AdminProductDetailResult(
        product.getId(),
        product.getProductNumber(),
        product.getName(),
        product.getDescription(),
        product.getPrice().amount(),
        product.getStatus(),
        category,
        ProductImageResult.representativeUrl(images),
        List.copyOf(images),
        product.getCreatedAt(),
        product.getUpdatedAt()
    );
  }
}
