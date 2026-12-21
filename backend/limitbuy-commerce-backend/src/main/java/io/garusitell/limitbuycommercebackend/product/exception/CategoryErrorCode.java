package io.garusitell.limitbuycommercebackend.product.exception;

import io.garusitell.limitbuycommercebackend.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CategoryErrorCode implements ErrorCode {
  INVALID_CATEGORY_NAME(HttpStatus.BAD_REQUEST, "카테고리 이름이 올바르지 않습니다."),
  DUPLICATE_CATEGORY_NAME(HttpStatus.CONFLICT, "이미 사용 중인 카테고리 이름입니다."),
  CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없습니다.");

  private final HttpStatus status;
  private final String message;

  CategoryErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  @Override
  public HttpStatus getStatus() {
    return status;
  }

  @Override
  public String getMessage() {
    return message;
  }
}
