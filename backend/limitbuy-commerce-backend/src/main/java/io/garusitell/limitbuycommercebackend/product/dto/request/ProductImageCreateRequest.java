package io.garusitell.limitbuycommercebackend.product.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductImageCreateCommand;
import jakarta.validation.constraints.NotNull;

public record ProductImageCreateRequest(
    String imageUrl,
    @NotNull @JsonDeserialize(using = ProductImageIntegerDeserializers.DisplayOrder.class)
    Integer displayOrder
) {

  public ProductImageCreateCommand toCommand() {
    return new ProductImageCreateCommand(imageUrl, displayOrder);
  }
}
