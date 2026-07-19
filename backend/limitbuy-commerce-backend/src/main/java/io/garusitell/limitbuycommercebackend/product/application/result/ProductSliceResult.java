package io.garusitell.limitbuycommercebackend.product.application.result;

import java.util.List;

public record ProductSliceResult(
    List<ProductListItemResult> items,
    int page,
    int size,
    boolean hasNext
) {
}
