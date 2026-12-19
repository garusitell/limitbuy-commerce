package io.garusitell.limitbuycommercebackend.product.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductImageOrderItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ProductImageOrderUpdateRequest(@NotNull List<@NotNull @Valid Item> images) {

  public record Item(
      @NotNull @JsonDeserialize(using = ProductImageIntegerDeserializers.ImageId.class)
      Long imageId,
      @NotNull @JsonDeserialize(using = ProductImageIntegerDeserializers.DisplayOrder.class)
      Integer displayOrder
  ) {
  }

  public List<ProductImageOrderItem> toCommand() {
    return images.stream()
        .map(item -> new ProductImageOrderItem(item.imageId(), item.displayOrder()))
        .toList();
  }
}
