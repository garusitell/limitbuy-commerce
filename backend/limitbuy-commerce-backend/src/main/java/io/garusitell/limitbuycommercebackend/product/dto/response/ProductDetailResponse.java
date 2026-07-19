package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductDetailResult;
import java.util.List;

public record ProductDetailResponse(
    Long id,
    String productNumber,
    String name,
    String description,
    long price,
    CategorySummaryResponse category,
    String representativeImageUrl,
    List<ProductImageResponse> images
) {

  public static ProductDetailResponse from(ProductDetailResult result) {
    return new ProductDetailResponse(
        result.id(),
        result.productNumber(),
        result.name(),
        result.description(),
        result.price(),
        CategorySummaryResponse.from(result.category()),
        result.representativeImageUrl(),
        result.images().stream().map(ProductImageResponse::from).toList()
    );
  }
}
