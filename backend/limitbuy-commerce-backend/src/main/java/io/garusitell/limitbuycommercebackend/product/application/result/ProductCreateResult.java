package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;

public record ProductCreateResult(
    Long id,
    String productNumber,
    ProductStatus status
) {

  public static ProductCreateResult from(Product product) {
    return new ProductCreateResult(
        product.getId(),
        product.getProductNumber(),
        product.getStatus()
    );
  }
}
