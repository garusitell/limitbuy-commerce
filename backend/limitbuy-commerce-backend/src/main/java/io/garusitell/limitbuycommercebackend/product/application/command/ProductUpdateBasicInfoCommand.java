package io.garusitell.limitbuycommercebackend.product.application.command;

public record ProductUpdateBasicInfoCommand(
    String name,
    String description
) {
}
