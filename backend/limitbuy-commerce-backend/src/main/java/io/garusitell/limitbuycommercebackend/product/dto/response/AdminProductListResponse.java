package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import java.util.List;

public record AdminProductListResponse(
    List<AdminProductListItemResponse> items,
    int page,
    int size,
    long totalElements,
    int totalPages
) {

  public static AdminProductListResponse from(AdminProductPageResult result) {
    return new AdminProductListResponse(
        result.items().stream().map(AdminProductListItemResponse::from).toList(),
        result.page(),
        result.size(),
        result.totalElements(),
        result.totalPages()
    );
  }
}
