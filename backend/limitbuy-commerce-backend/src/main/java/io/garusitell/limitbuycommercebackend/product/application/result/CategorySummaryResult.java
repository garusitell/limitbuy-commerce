package io.garusitell.limitbuycommercebackend.product.application.result;

import io.garusitell.limitbuycommercebackend.product.domain.Category;

public record CategorySummaryResult(
    Long id,
    String name
) {

  public static CategorySummaryResult from(Category category) {
    return new CategorySummaryResult(category.getId(), category.getName());
  }
}
