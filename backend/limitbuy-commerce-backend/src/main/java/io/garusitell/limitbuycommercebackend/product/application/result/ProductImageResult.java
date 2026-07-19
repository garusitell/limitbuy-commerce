package io.garusitell.limitbuycommercebackend.product.application.result;

public record ProductImageResult(
    Long id,
    String imageUrl,
    int displayOrder
) {
}
