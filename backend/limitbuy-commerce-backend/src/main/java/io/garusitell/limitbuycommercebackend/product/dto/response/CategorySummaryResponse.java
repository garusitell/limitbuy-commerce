package io.garusitell.limitbuycommercebackend.product.dto.response;

import io.garusitell.limitbuycommercebackend.product.application.result.CategorySummaryResult;

public record CategorySummaryResponse(
    Long id,
    String name
) {

  public static CategorySummaryResponse from(CategorySummaryResult result) {
    return new CategorySummaryResponse(result.id(), result.name());
  }
}
