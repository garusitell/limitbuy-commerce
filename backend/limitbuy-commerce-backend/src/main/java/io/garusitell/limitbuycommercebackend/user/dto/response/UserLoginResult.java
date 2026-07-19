package io.garusitell.limitbuycommercebackend.user.dto.response;

public record UserLoginResult(
    String name,
    String accessToken,
    String refreshToken
) {


}
