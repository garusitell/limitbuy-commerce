package io.garusitell.limitbuycommercebackend.product.controller;

import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductImageCreateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductImageOrderUpdateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.response.ProductImageResponse;
import io.garusitell.limitbuycommercebackend.product.service.ProductImageApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products/{productId}/images")
public class AdminProductImageController {

  private final ProductImageApplicationService imageService;

  @PostMapping
  public ResponseEntity<ApiResponse<ProductImageResponse>> create(
      @PathVariable Long productId, @Valid @RequestBody ProductImageCreateRequest request
  ) {
    ProductImageResponse response = ProductImageResponse.from(
        imageService.create(productId, request.toCommand()));
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
  }

  @DeleteMapping("/{imageId}")
  public ApiResponse<Void> delete(@PathVariable Long productId, @PathVariable Long imageId) {
    imageService.delete(productId, imageId);
    return ApiResponse.ok();
  }

  @PutMapping("/order")
  public ApiResponse<Void> changeOrder(
      @PathVariable Long productId, @Valid @RequestBody ProductImageOrderUpdateRequest request
  ) {
    imageService.changeOrder(productId, request.toCommand());
    return ApiResponse.ok();
  }
}
