package io.garusitell.limitbuycommercebackend.product.application.command;

public record PublicProductListQuery(
    Long categoryId,
    String keyword,
    int page,
    int size
) {
}
