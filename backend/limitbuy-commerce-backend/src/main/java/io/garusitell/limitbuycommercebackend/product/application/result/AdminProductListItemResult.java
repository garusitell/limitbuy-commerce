package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import java.time.LocalDateTime;

public record AdminProductListItemResult(
    Long id,
    String productNumber,
    String name,
    long price,
    ProductStatus status,
    CategorySummaryResult category,
    String representativeImageUrl,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static AdminProductListItemResult of(
      Product product,
      CategorySummaryResult category
  ) {
    return of(product, category, null);
  }

  public static AdminProductListItemResult of(
      Product product, CategorySummaryResult category, String representativeImageUrl
  ) {
    return new AdminProductListItemResult(
        product.getId(),
        product.getProductNumber(),
        product.getName(),
        product.getPrice().amount(),
        product.getStatus(),
        category,
        representativeImageUrl,
        product.getCreatedAt(),
        product.getUpdatedAt()
    );
  }
}
