package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductImageResult;

public record ProductImageResponse(
    Long id,
    String imageUrl,
    int displayOrder
) {

  public static ProductImageResponse from(ProductImageResult result) {
    return new ProductImageResponse(result.id(), result.imageUrl(), result.displayOrder());
  }
}
