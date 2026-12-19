package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Product;
import java.util.List;

public record ProductDetailResult(
    Long id,
    String productNumber,
    String name,
    String description,
    long price,
    CategorySummaryResult category,
    String representativeImageUrl,
    List<ProductImageResult> images
) {

  public static ProductDetailResult of(Product product, CategorySummaryResult category) {
    return of(product, category, List.of());
  }

  public static ProductDetailResult of(
      Product product, CategorySummaryResult category, List<ProductImageResult> images
  ) {
    return new ProductDetailResult(
        product.getId(),
        product.getProductNumber(),
        product.getName(),
        product.getDescription(),
        product.getPrice().amount(),
        category,
        ProductImageResult.representativeUrl(images),
        List.copyOf(images)
    );
  }
}
