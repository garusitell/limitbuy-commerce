package io.garusitell.limitbuycommercebackend.product.exception;

import io.garusitell.limitbuycommercebackend.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum ProductErrorCode implements ErrorCode {
  PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
  INVALID_PRODUCT_NAME(HttpStatus.BAD_REQUEST, "상품 이름이 올바르지 않습니다."),
  INVALID_PRODUCT_DESCRIPTION(HttpStatus.BAD_REQUEST, "상품 설명이 올바르지 않습니다."),
  INVALID_PRODUCT_PRICE(HttpStatus.BAD_REQUEST, "상품 가격이 올바르지 않습니다."),
  INVALID_PRODUCT_CATEGORY(HttpStatus.BAD_REQUEST, "상품 카테고리가 올바르지 않습니다."),
  INVALID_PRODUCT_SEARCH_KEYWORD(HttpStatus.BAD_REQUEST, "상품 검색어가 올바르지 않습니다."),
  PRODUCT_IMAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "상품 이미지를 찾을 수 없습니다."),
  INVALID_PRODUCT_IMAGE_URL(HttpStatus.BAD_REQUEST, "상품 이미지 URL이 올바르지 않습니다."),
  INVALID_IMAGE_DISPLAY_ORDER(HttpStatus.BAD_REQUEST, "이미지 표시 순서가 올바르지 않습니다."),
  DUPLICATE_IMAGE_DISPLAY_ORDER(HttpStatus.CONFLICT, "이미지 표시 순서가 중복되었습니다."),
  INVALID_IMAGE_ORDER_REQUEST(HttpStatus.BAD_REQUEST, "상품의 전체 이미지 순서를 전달해야 합니다."),
  IMAGE_NOT_BELONG_TO_PRODUCT(HttpStatus.BAD_REQUEST, "해당 상품의 이미지가 아닙니다.");

  private final HttpStatus status;
  private final String message;

  ProductErrorCode(HttpStatus status, String message) {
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
