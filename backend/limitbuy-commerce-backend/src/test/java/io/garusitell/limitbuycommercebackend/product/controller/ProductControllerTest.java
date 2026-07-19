package io.garusitell.limitbuycommercebackend.product.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.garusitell.limitbuycommercebackend.global.config.SecurityConfig;
import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAccessDeniedHandler;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationEntryPoint;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationFilter;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductCreateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesAction;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductListItemResult;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.CategorySummaryResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductListItemResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductCreateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductSalesRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductSalesActionRequest;
import io.garusitell.limitbuycommercebackend.product.dto.request.ProductUpdateRequest;
import io.garusitell.limitbuycommercebackend.product.dto.response.ProductCreateResponse;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.service.ProductApplicationService;
import io.garusitell.limitbuycommercebackend.product.service.ProductQueryService;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ProductController.class, AdminProductController.class})
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
    JwtAuthenticationEntryPoint.class,
    JwtAccessDeniedHandler.class
})
@WithMockUser(username = "tester", roles = "ADMIN")
class ProductControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private ProductApplicationService productApplicationService;

  @MockitoBean
  private ProductQueryService productQueryService;

  @MockitoBean
  private JwtTokenProvider jwtTokenProvider;

  @Test
  void 등록은_201과_ApiResponse로_PRD_ID를_반환한다() throws Exception {
    when(productApplicationService.createProduct(any(ProductCreateCommand.class)))
        .thenReturn(new ProductCreateResult(10L, "PRD-10", ProductStatus.DRAFT));
    ProductCreateRequest request = new ProductCreateRequest("상품", null, 10_000L, 1L);

    mockMvc.perform(post("/api/admin/products")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.id").value(10))
        .andExpect(jsonPath("$.data.productNumber").value("PRD-10"))
        .andExpect(jsonPath("$.data.status").value("DRAFT"));
  }

  @Test
  void 전체_수정은_Request를_Command로_변환하고_200을_반환한다() throws Exception {
    ProductUpdateRequest request = new ProductUpdateRequest(
        "  변경 상품  ", "변경 설명", 20_000L, 2L);

    mockMvc.perform(put("/api/admin/products/10")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data").doesNotExist());

    ArgumentCaptor<ProductUpdateCommand> captor = ArgumentCaptor.forClass(
        ProductUpdateCommand.class);
    verify(productApplicationService).updateProduct(org.mockito.ArgumentMatchers.eq(10L),
        captor.capture());
    assertThat(captor.getValue()).isEqualTo(
        new ProductUpdateCommand("  변경 상품  ", "변경 설명", 20_000L, 2L));
  }

  @Test
  void 단일_판매_경로가_START와_STOP을_각각_200으로_처리한다() throws Exception {
    mockMvc.perform(post("/api/admin/products/10/sales")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"action\":\"START\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    verify(productApplicationService).changeSales(
        10L, new ProductSalesCommand(ProductSalesAction.START));

    mockMvc.perform(post("/api/admin/products/10/sales")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"action\":\"STOP\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    verify(productApplicationService).changeSales(
        10L, new ProductSalesCommand(ProductSalesAction.STOP));
  }

  @Test
  void 등록과_수정_Request의_잘못된_필드는_400이다() throws Exception {
    List<String> invalidBodies = List.of(
        "{\"name\":null,\"price\":1000,\"categoryId\":1}",
        "{\"name\":\"   \",\"price\":1000,\"categoryId\":1}",
        "{\"name\":\"상품\",\"price\":null,\"categoryId\":1}",
        "{\"name\":\"상품\",\"price\":0,\"categoryId\":1}",
        "{\"name\":\"상품\",\"price\":-1,\"categoryId\":1}",
        "{\"name\":\"상품\",\"price\":1000,\"categoryId\":null}",
        "{\"name\":\"상품\",\"price\":1000,\"categoryId\":0}"
    );

    for (String body : invalidBodies) {
      mockMvc.perform(post("/api/admin/products")
              .contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.success").value(false));
      mockMvc.perform(put("/api/admin/products/10")
              .contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.success").value(false));
    }

    verifyNoInteractions(productApplicationService);
  }

  @Test
  void 길이_200인_상품명은_등록과_수정_Request에서_허용한다() throws Exception {
    String name = "가".repeat(200);
    when(productApplicationService.createProduct(any(ProductCreateCommand.class)))
        .thenReturn(new ProductCreateResult(10L, "PRD-10", ProductStatus.DRAFT));
    String body = objectMapper.writeValueAsString(
        new ProductCreateRequest(name, null, 1L, 1L));

    mockMvc.perform(post("/api/admin/products")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated());
    mockMvc.perform(put("/api/admin/products/10")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk());
  }

  @Test
  void 원문은_200자를_넘어도_strip_후_정확히_200자면_Command로_전달한다() throws Exception {
    String name = "가".repeat(200);
    String rawName = "  " + name + "  ";
    when(productApplicationService.createProduct(any(ProductCreateCommand.class)))
        .thenReturn(new ProductCreateResult(10L, "PRD-10", ProductStatus.DRAFT));
    String body = objectMapper.writeValueAsString(
        new ProductCreateRequest(rawName, null, 1L, 1L));

    mockMvc.perform(post("/api/admin/products")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated());
    mockMvc.perform(put("/api/admin/products/10")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk());

    ArgumentCaptor<ProductCreateCommand> createCaptor = ArgumentCaptor.forClass(
        ProductCreateCommand.class);
    ArgumentCaptor<ProductUpdateCommand> updateCaptor = ArgumentCaptor.forClass(
        ProductUpdateCommand.class);
    verify(productApplicationService).createProduct(createCaptor.capture());
    verify(productApplicationService).updateProduct(
        org.mockito.ArgumentMatchers.eq(10L), updateCaptor.capture());
    assertThat(createCaptor.getValue().name()).isEqualTo(rawName);
    assertThat(updateCaptor.getValue().name()).isEqualTo(rawName);
  }

  @Test
  void strip_후_201자인_상품명은_도메인_오류가_HTTP_400으로_변환된다() throws Exception {
    String name = "  " + "가".repeat(201) + "  ";
    BusinessException exception = new BusinessException(ProductErrorCode.INVALID_PRODUCT_NAME);
    when(productApplicationService.createProduct(any(ProductCreateCommand.class)))
        .thenThrow(exception);
    doThrow(exception).when(productApplicationService)
        .updateProduct(org.mockito.ArgumentMatchers.eq(10L), any(ProductUpdateCommand.class));
    String body = objectMapper.writeValueAsString(
        new ProductCreateRequest(name, null, 1L, 1L));

    mockMvc.perform(post("/api/admin/products")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("상품 이름이 올바르지 않습니다."));
    mockMvc.perform(put("/api/admin/products/10")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("상품 이름이 올바르지 않습니다."));
  }

  @Test
  void 판매_action_null과_알수없는_문자열은_400이다() throws Exception {
    mockMvc.perform(post("/api/admin/products/10/sales")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"action\":null}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false));

    mockMvc.perform(post("/api/admin/products/10/sales")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"action\":\"UNKNOWN\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false));
  }

  @Test
  void 판매_Request는_START와_STOP을_명시적으로_Command로_변환한다() {
    assertThat(new ProductSalesRequest(ProductSalesActionRequest.START).toCommand())
        .isEqualTo(new ProductSalesCommand(ProductSalesAction.START));
    assertThat(new ProductSalesRequest(ProductSalesActionRequest.STOP).toCommand())
        .isEqualTo(new ProductSalesCommand(ProductSalesAction.STOP));
  }

  @Test
  void 잘못된_관리자_status_query_enum은_400이다() throws Exception {
    mockMvc.perform(get("/api/admin/products").param("status", "UNKNOWN"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false));
  }

  @Test
  void 공개_목록은_Slice_필드와_null_대표이미지를_반환한다() throws Exception {
    CategorySummaryResult category = new CategorySummaryResult(1L, "전자기기");
    ProductListItemResult item = new ProductListItemResult(
        10L, "PRD-10", "상품", 10_000L, category, null);
    when(productQueryService.getProducts(any(PublicProductListQuery.class)))
        .thenReturn(new ProductSliceResult(List.of(item), 0, 20, true));

    mockMvc.perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].productNumber").value("PRD-10"))
        .andExpect(jsonPath("$.data.items[0].representativeImageUrl").doesNotExist())
        .andExpect(jsonPath("$.data.page").value(0))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.hasNext").value(true))
        .andExpect(jsonPath("$.data.totalElements").doesNotExist());
  }

  @Test
  void 공개_상세는_이미지_null과_빈_목록을_반환한다() throws Exception {
    when(productQueryService.getProduct(10L)).thenReturn(new ProductDetailResult(
        10L, "PRD-10", "상품", null, 10_000L,
        new CategorySummaryResult(1L, "전자기기"), null, List.of()));

    mockMvc.perform(get("/api/products/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.representativeImageUrl").doesNotExist())
        .andExpect(jsonPath("$.data.images").isEmpty());
  }

  @Test
  void 관리자_목록은_Page_필드와_status를_반환한다() throws Exception {
    LocalDateTime now = LocalDateTime.of(2026, 7, 19, 12, 0);
    AdminProductListItemResult item = new AdminProductListItemResult(
        10L, "PRD-10", "상품", 10_000L, ProductStatus.DRAFT,
        new CategorySummaryResult(1L, "전자기기"), null, now, now);
    when(productQueryService.getAdminProducts(any(AdminProductListQuery.class)))
        .thenReturn(new AdminProductPageResult(List.of(item), 0, 20, 1L, 1));

    mockMvc.perform(get("/api/admin/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].status").value("DRAFT"))
        .andExpect(jsonPath("$.data.totalElements").value(1))
        .andExpect(jsonPath("$.data.totalPages").value(1));
  }

  @Test
  void 관리자_상세_조회는_200을_반환한다() throws Exception {
    LocalDateTime now = LocalDateTime.of(2026, 7, 19, 12, 0);
    when(productQueryService.getAdminProduct(10L)).thenReturn(new AdminProductDetailResult(
        10L, "PRD-10", "상품", null, 10_000L, ProductStatus.STOPPED,
        new CategorySummaryResult(1L, "전자기기"), null, List.of(), now, now));

    mockMvc.perform(get("/api/admin/products/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("STOPPED"))
        .andExpect(jsonPath("$.data.images").isEmpty());
  }

  @Test
  void HTTP_Request_Response와_Application_Command는_서로_다른_타입이다()
      throws NoSuchMethodException {
    Method createCommand = ProductCreateRequest.class.getMethod("toCommand");
    Method updateCommand = ProductUpdateRequest.class.getMethod("toCommand");
    Method salesCommand = ProductSalesRequest.class.getMethod("toCommand");

    assertThat(createCommand.getReturnType()).isEqualTo(ProductCreateCommand.class);
    assertThat(updateCommand.getReturnType()).isEqualTo(ProductUpdateCommand.class);
    assertThat(salesCommand.getReturnType()).isEqualTo(ProductSalesCommand.class);
    assertThat(ProductCreateResponse.class).isNotEqualTo(ProductCreateResult.class);
  }
}
