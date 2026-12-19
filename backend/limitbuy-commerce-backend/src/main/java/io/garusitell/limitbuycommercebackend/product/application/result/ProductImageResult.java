package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.ProductImage;
import java.util.List;

public record ProductImageResult(
    Long id,
    String imageUrl,
    int displayOrder
) {

  public static ProductImageResult from(ProductImage image) {
    return new ProductImageResult(image.getId(), image.getImageUrl(), image.getDisplayOrder());
  }

  static String representativeUrl(List<ProductImageResult> orderedImages) {
    return orderedImages.isEmpty() ? null : orderedImages.getFirst().imageUrl();
  }
}
