package io.garusitell.limitbuycommercebackend.product.application.command;

import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;

public record AdminProductListQuery(
    ProductStatus status,
    int page,
    int size
) {
}
