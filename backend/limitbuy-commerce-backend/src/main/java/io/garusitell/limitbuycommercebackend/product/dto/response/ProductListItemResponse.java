package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductListItemResult;

public record ProductListItemResponse(
    Long id,
    String productNumber,
    String name,
    long price,
    CategorySummaryResponse category,
    String representativeImageUrl
) {

  public static ProductListItemResponse from(ProductListItemResult result) {
    return new ProductListItemResponse(
        result.id(),
        result.productNumber(),
        result.name(),
        result.price(),
        CategorySummaryResponse.from(result.category()),
        result.representativeImageUrl()
    );
  }
}
