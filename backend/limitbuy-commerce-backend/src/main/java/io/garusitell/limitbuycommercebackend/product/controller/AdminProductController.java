package io.garusitell.limitbuycommercebackend.product.controller;

import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductCreateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductSalesRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductUpdateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.response.AdminProductDetailResponse;
import io.garusitell.limitbuycommercebackend.product.dto.response.AdminProductListResponse;
import io.garusitell.limitbuycommercebackend.product.dto.response.ProductCreateResponse;
import io.garusitell.limitbuycommercebackend.product.service.ProductApplicationService;
import io.garusitell.limitbuycommercebackend.product.service.ProductQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products")
public class AdminProductController {

  private final ProductApplicationService productApplicationService;
  private final ProductQueryService productQueryService;

  @PostMapping
  public ResponseEntity<ApiResponse<ProductCreateResponse>> createProduct(
      @Valid @RequestBody ProductCreateRequest request
  ) {
    ProductCreateResult result = productApplicationService.createProduct(request.toCommand());
    return ResponseEntity
        .status(HttpStatus.CREATED)
        .body(ApiResponse.ok(ProductCreateResponse.from(result)));
  }

  @PutMapping("/{productId}")
  public ApiResponse<Void> updateProduct(
      @PathVariable Long productId,
      @Valid @RequestBody ProductUpdateRequest request
  ) {
    productApplicationService.updateProduct(productId, request.toCommand());
    return ApiResponse.ok();
  }

  @PostMapping("/{productId}/sales")
  public ApiResponse<Void> changeSales(
      @PathVariable Long productId,
      @Valid @RequestBody ProductSalesRequest request
  ) {
    productApplicationService.changeSales(productId, request.toCommand());
    return ApiResponse.ok();
  }

  @GetMapping
  public ApiResponse<AdminProductListResponse> getProducts(
      @RequestParam(required = false) ProductStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size
  ) {
    AdminProductListQuery query = new AdminProductListQuery(status, page, size);
    return ApiResponse.ok(AdminProductListResponse.from(
        productQueryService.getAdminProducts(query)
    ));
  }

  @GetMapping("/{productId}")
  public ApiResponse<AdminProductDetailResponse> getProduct(@PathVariable Long productId) {
    return ApiResponse.ok(AdminProductDetailResponse.from(
        productQueryService.getAdminProduct(productId)
    ));
  }
}
