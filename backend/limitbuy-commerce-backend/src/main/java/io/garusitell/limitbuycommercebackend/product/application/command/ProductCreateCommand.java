package io.garusitell.limitbuycommercebackend.product.application.command;

public record ProductCreateCommand(
    String name,
    String description,
    long price,
    Long categoryId
) {
}
