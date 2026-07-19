package io.garusitell.limitbuycommercebackend.product.dto.request;

import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesAction;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesCommand;
import jakarta.validation.constraints.NotNull;

public record ProductSalesRequest(
    @NotNull(message = "판매 동작은 필수입니다.")
    ProductSalesActionRequest action
) {

  public ProductSalesCommand toCommand() {
    ProductSalesAction commandAction = switch (action) {
      case START -> ProductSalesAction.START;
      case STOP -> ProductSalesAction.STOP;
    };
    return new ProductSalesCommand(commandAction);
  }
}
