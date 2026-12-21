package io.garusitell.limitbuycommercebackend.product.controller;

import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import io.garusitell.limitbuycommercebackend.product.dto.request.CategoryCreateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.response.CategorySummaryResponse;
import io.garusitell.limitbuycommercebackend.product.service.CategoryApplicationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CategoryController {

  private final CategoryApplicationService categoryService;

  @GetMapping("/api/categories")
  public ApiResponse<List<CategorySummaryResponse>> getCategories() {
    return ApiResponse.ok(categoryService.getCategories().stream()
        .map(CategorySummaryResponse::from)
        .toList());
  }

  @PostMapping("/api/admin/categories")
  public ResponseEntity<ApiResponse<CategorySummaryResponse>> create(
      @RequestBody CategoryCreateRequest request
  ) {
    CategorySummaryResponse response =
        CategorySummaryResponse.from(categoryService.create(request.toCommand()));
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
  }
}
