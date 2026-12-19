package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Product;

public record ProductListItemResult(
    Long id,
    String productNumber,
    String name,
    long price,
    CategorySummaryResult category,
    String representativeImageUrl
) {

  public static ProductListItemResult of(Product product, CategorySummaryResult category) {
    return of(product, category, null);
  }

  public static ProductListItemResult of(
      Product product, CategorySummaryResult category, String representativeImageUrl
  ) {
    return new ProductListItemResult(
        product.getId(),
        product.getProductNumber(),
        product.getName(),
        product.getPrice().amount(),
        category,
        representativeImageUrl
    );
  }
}
