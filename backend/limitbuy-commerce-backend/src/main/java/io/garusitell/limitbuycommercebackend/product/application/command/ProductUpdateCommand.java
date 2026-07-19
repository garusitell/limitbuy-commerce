package io.garusitell.limitbuycommercebackend.product.application.command;

public record ProductUpdateCommand(
    String name,
    String description,
    long price,
    Long categoryId
) {
}
