package io.garusitell.limitbuycommercebackend.product.application.result;

import java.util.List;

public record AdminProductPageResult(
    List<AdminProductListItemResult> items,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
}
