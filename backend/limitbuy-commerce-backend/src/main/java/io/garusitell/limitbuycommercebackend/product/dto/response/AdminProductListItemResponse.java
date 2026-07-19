package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductListItemResult;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import java.time.LocalDateTime;

public record AdminProductListItemResponse(
    Long id,
    String productNumber,
    String name,
    long price,
    ProductStatus status,
    CategorySummaryResponse category,
    String representativeImageUrl,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static AdminProductListItemResponse from(AdminProductListItemResult result) {
    return new AdminProductListItemResponse(
        result.id(),
        result.productNumber(),
        result.name(),
        result.price(),
        result.status(),
        CategorySummaryResponse.from(result.category()),
        result.representativeImageUrl(),
        result.createdAt(),
        result.updatedAt()
    );
  }
}
