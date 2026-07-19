package io.garusitell.limitbuycommercebackend.product.dto.request;

import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProductUpdateRequest(
    @NotBlank(message = "상품 이름은 필수입니다.")
    String name,
    String description,
    @NotNull(message = "상품 가격은 필수입니다.")
    @Positive(message = "상품 가격은 1원 이상이어야 합니다.")
    Long price,
    @NotNull(message = "카테고리는 필수입니다.")
    @Positive(message = "카테고리 식별자는 양수여야 합니다.")
    Long categoryId
) {

  public ProductUpdateCommand toCommand() {
    return new ProductUpdateCommand(name, description, price, categoryId);
  }
}
