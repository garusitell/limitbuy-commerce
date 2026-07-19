package io.garusitell.limitbuycommercebackend.user.exception;

import io.garusitell.limitbuycommercebackend.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum UserErrorCode implements ErrorCode {
  DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용중인 이메일입니다."),
  USER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),
  INVALID_LOGIN(HttpStatus.UNAUTHORIZED, "로그인이 실패하였습니다.");

  private final HttpStatus status;
  private final String message;

  UserErrorCode(HttpStatus status , String message){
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
