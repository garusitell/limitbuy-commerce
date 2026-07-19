package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;

public record ProductCreateResponse(
    Long id,
    String productNumber,
    ProductStatus status
) {

  public static ProductCreateResponse from(ProductCreateResult result) {
    return new ProductCreateResponse(result.id(), result.productNumber(), result.status());
  }
}
