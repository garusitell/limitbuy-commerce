package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import java.time.LocalDateTime;
import java.util.List;

public record AdminProductDetailResponse(
    Long id,
    String productNumber,
    String name,
    String description,
    long price,
    ProductStatus status,
    CategorySummaryResponse category,
    String representativeImageUrl,
    List<ProductImageResponse> images,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static AdminProductDetailResponse from(AdminProductDetailResult result) {
    return new AdminProductDetailResponse(
        result.id(),
        result.productNumber(),
        result.name(),
        result.description(),
        result.price(),
        result.status(),
        CategorySummaryResponse.from(result.category()),
        result.representativeImageUrl(),
        result.images().stream().map(ProductImageResponse::from).toList(),
        result.createdAt(),
        result.updatedAt()
    );
  }
}
