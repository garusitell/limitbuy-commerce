package io.garusitell.limitbuycommercebackend.product.controller;

import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.dto.response.ProductDetailResponse;
import io.garusitell.limitbuycommercebackend.product.dto.response.ProductListResponse;
import io.garusitell.limitbuycommercebackend.product.service.ProductQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

  private final ProductQueryService productQueryService;

  @GetMapping
  public ApiResponse<ProductListResponse> getProducts(
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size
  ) {
    PublicProductListQuery query = new PublicProductListQuery(categoryId, keyword, page, size);
    return ApiResponse.ok(ProductListResponse.from(productQueryService.getProducts(query)));
  }

  @GetMapping("/{productId}")
  public ApiResponse<ProductDetailResponse> getProduct(@PathVariable Long productId) {
    return ApiResponse.ok(ProductDetailResponse.from(productQueryService.getProduct(productId)));
  }
}
