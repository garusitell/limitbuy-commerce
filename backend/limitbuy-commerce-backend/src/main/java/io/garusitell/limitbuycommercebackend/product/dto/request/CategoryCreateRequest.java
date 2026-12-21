package io.garusitell.limitbuycommercebackend.product.dto.request;

import io.garusitell.limitbuycommercebackend.product.application.command.CategoryCreateCommand;

public record CategoryCreateRequest(String name) {

  public CategoryCreateCommand toCommand() {
    return new CategoryCreateCommand(name);
  }
}
