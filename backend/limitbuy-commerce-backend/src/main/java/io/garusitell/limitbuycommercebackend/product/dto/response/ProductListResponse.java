package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import java.util.List;

public record ProductListResponse(
    List<ProductListItemResponse> items,
    int page,
    int size,
    boolean hasNext
) {

  public static ProductListResponse from(ProductSliceResult result) {
    return new ProductListResponse(
        result.items().stream().map(ProductListItemResponse::from).toList(),
        result.page(),
        result.size(),
        result.hasNext()
    );
  }
}
