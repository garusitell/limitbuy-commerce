package io.garusitell.limitbuycommercebackend.global.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.garusitell.limitbuycommercebackend.global.config.SecurityConfig;
import io.garusitell.limitbuycommercebackend.global.health.HealthCheckController;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAccessDeniedHandler;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationEntryPoint;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationFilter;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtCookieProvider;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.CategorySummaryResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import io.garusitell.limitbuycommercebackend.product.controller.AdminProductController;
import io.garusitell.limitbuycommercebackend.product.controller.ProductController;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.service.ProductApplicationService;
import io.garusitell.limitbuycommercebackend.product.service.ProductQueryService;
import io.garusitell.limitbuycommercebackend.user.controller.UserController;
import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserLoginRequest;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResult;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserSignUpResponse;
import io.garusitell.limitbuycommercebackend.user.service.UserService;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest({
    ProductController.class,
    AdminProductController.class,
    UserController.class,
    HealthCheckController.class
})
@Import({
    SecurityConfig.class,
    JwtTokenProvider.class,
    JwtAuthenticationFilter.class,
    JwtAuthenticationEntryPoint.class,
    JwtAccessDeniedHandler.class
})
@TestPropertySource(properties = {
    "jwt.secret=test-only-security-integration-secret-at-least-32-bytes",
    "jwt.access-token-expiration-millis=1800000",
    "jwt.refresh-token-expiration-millis=1209600000"
})
class SecurityAuthorizationIntegrationTest {

  private static final String SECRET =
      "test-only-security-integration-secret-at-least-32-bytes";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JwtTokenProvider jwtTokenProvider;

  @MockitoBean
  private ProductApplicationService productApplicationService;

  @MockitoBean
  private ProductQueryService productQueryService;

  @MockitoBean
  private UserService userService;

  @MockitoBean
  private JwtCookieProvider jwtCookieProvider;

  @BeforeEach
  void setUpProductResponses() {
    when(productQueryService.getProducts(any(PublicProductListQuery.class)))
        .thenReturn(new ProductSliceResult(List.of(), 0, 20, false));
    when(productQueryService.getAdminProducts(any(AdminProductListQuery.class)))
        .thenReturn(new AdminProductPageResult(List.of(), 0, 20, 0L, 0));
  }

  @Test
  void 공개_Product_GET은_쿠키_없이_기존_ApiResponse를_반환한다() throws Exception {
    mockMvc.perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.items").isEmpty())
        .andExpect(jsonPath("$.data.page").value(0))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.hasNext").value(false));

    verify(productQueryService).getProducts(any(PublicProductListQuery.class));
  }

  @Test
  void 공개_Product_상세_GET도_쿠키_없이_허용한다() throws Exception {
    when(productQueryService.getProduct(10L)).thenReturn(new ProductDetailResult(
        10L,
        "PRD-10",
        "상품",
        null,
        10_000L,
        new CategorySummaryResult(1L, "전자기기"),
        null,
        List.of()
    ));

    mockMvc.perform(get("/api/products/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.productNumber").value("PRD-10"));

    verify(productQueryService).getProduct(10L);
  }

  @Test
  void 공개_Product_GET도_잘못된_accessToken_쿠키가_있으면_401이고_서비스를_호출하지_않는다()
      throws Exception {
    MvcResult result = mockMvc.perform(get("/api/products")
            .cookie(new Cookie("accessToken", "signature.secret.payload")))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().encoding(StandardCharsets.UTF_8))
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."))
        .andExpect(jsonPath("$.data").doesNotExist())
        .andReturn();

    assertThat(result.getResponse().getContentAsString())
        .doesNotContain("signature.secret.payload", "Jwt", "Exception");
    verifyNoInteractions(productQueryService);
  }

  @Test
  void 동일한_accessToken_쿠키가_둘이면_401이고_서비스를_호출하지_않는다() throws Exception {
    mockMvc.perform(get("/api/products")
            .cookie(
                new Cookie("accessToken", validToken(UserRole.USER)),
                new Cookie("accessToken", validToken(UserRole.ADMIN))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));

    verifyNoInteractions(productQueryService);
  }

  @Test
  void 빈_accessToken_쿠키는_401이다() throws Exception {
    mockMvc.perform(get("/api/products").cookie(new Cookie("accessToken", "")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
  }

  @Test
  void 서명_만료_refresh_exp누락_잘못된_claim_token은_모두_401이다() throws Exception {
    Date future = new Date(System.currentTimeMillis() + 60_000L);
    List<String> rejectedTokens = List.of(
        tamperSignature(validToken(UserRole.USER)),
        signedToken("user@example.com", "access", "USER",
            new Date(System.currentTimeMillis() - 1_000L), true),
        signedToken("user@example.com", "refresh", null, future, true),
        signedToken("user@example.com", "access", "USER", null, false),
        signedToken(null, "access", "USER", future, true),
        signedToken("   ", "access", "USER", future, true),
        signedToken("user@example.com", "ACCESS", "USER", future, true),
        signedToken("user@example.com", "access", "user", future, true),
        signedToken("user@example.com", "access", "ROLE_USER", future, true),
        signedToken("user@example.com", "access", "MANAGER", future, true),
        signedToken("user@example.com", 1, "USER", future, true),
        signedToken("user@example.com", "access", 1, future, true)
    );

    List<Executable> requests = rejectedTokens.stream()
        .<Executable>map(token -> () -> mockMvc.perform(get("/api/products")
                .cookie(new Cookie("accessToken", token)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.message").value("인증이 필요합니다.")))
        .toList();

    assertAll(requests);
  }

  @Test
  void Authorization_Bearer는_지원하지_않고_관리자_API에서_401이다() throws Exception {
    mockMvc.perform(get("/api/admin/products")
            .header("Authorization", "Bearer " + validToken(UserRole.ADMIN)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));

    verifyNoInteractions(productQueryService);
  }

  @Test
  void 관리자_Product_API는_익명_요청을_401로_거절한다() throws Exception {
    mockMvc.perform(get("/api/admin/products"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));

    verifyNoInteractions(productQueryService);
  }

  @Test
  void 관리자_Product_API는_USER를_UTF8_403으로_거절한다() throws Exception {
    MvcResult result = mockMvc.perform(get("/api/admin/products")
            .cookie(new Cookie("accessToken", validToken(UserRole.USER))))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().encoding(StandardCharsets.UTF_8))
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."))
        .andExpect(jsonPath("$.data").doesNotExist())
        .andReturn();

    assertThat(result.getResponse().getContentAsString())
        .doesNotContain("user@example.com", "Jwt", "Exception");
    verifyNoInteractions(productQueryService);
  }

  @Test
  void 관리자_Product_API는_ADMIN에게_허용하고_기존_ApiResponse를_반환한다() throws Exception {
    MvcResult result = mockMvc.perform(get("/api/admin/products")
            .cookie(new Cookie("accessToken", validToken(UserRole.ADMIN))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.items").isEmpty())
        .andExpect(jsonPath("$.data.totalElements").value(0))
        .andExpect(jsonPath("$.data.totalPages").value(0))
        .andReturn();

    assertThat(result.getRequest().getSession(false)).isNull();
    verify(productQueryService).getAdminProducts(any(AdminProductListQuery.class));
  }

  @Test
  void 관리자_Product_변경_API도_USER는_403이고_ADMIN은_통과한다() throws Exception {
    String body = "{\"name\":\"상품\",\"description\":null,\"price\":10000,\"categoryId\":1}";

    mockMvc.perform(post("/api/admin/products")
            .cookie(new Cookie("accessToken", validToken(UserRole.USER)))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."));
    verifyNoInteractions(productApplicationService);

    when(productApplicationService.createProduct(any()))
        .thenReturn(new ProductCreateResult(10L, "PRD-10", ProductStatus.DRAFT));
    mockMvc.perform(post("/api/admin/products")
            .cookie(new Cookie("accessToken", validToken(UserRole.ADMIN)))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.productNumber").value("PRD-10"));
  }

  @Test
  void GET이_아닌_api_products_요청은_익명에게_공개하지_않는다() throws Exception {
    mockMvc.perform(post("/api/products"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
  }

  @Test
  void signup_login_custom_health는_익명에게_공개된다() throws Exception {
    when(userService.signUp(any()))
        .thenReturn(new UserSignUpResponse("테스트유저"));
    when(userService.login(any(UserLoginRequest.class)))
        .thenReturn(new UserLoginResult("테스트유저", "access", "refresh"));
    when(jwtCookieProvider.createAccessTokenCookie("access"))
        .thenReturn(ResponseCookie.from("accessToken", "access").path("/").build());
    when(jwtCookieProvider.createRefreshTokenCookie("refresh"))
        .thenReturn(ResponseCookie.from("refreshToken", "refresh")
            .path("/api/users/reissue").build());

    mockMvc.perform(post("/api/users/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"test@example.com\",\"password\":\"password1234\","
                + "\"name\":\"테스트유저\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    mockMvc.perform(post("/api/users/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"test@example.com\",\"password\":\"password1234\"}"))
        .andExpect(status().isOk())
        .andExpect(cookie().value("accessToken", "access"))
        .andExpect(cookie().value("refreshToken", "refresh"));
    mockMvc.perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").value("ok"));
    mockMvc.perform(get("/api/health/error"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("요청한 리소스를 찾을 수 없습니다."));
  }

  @Test
  void 정확한_공개_경로는_만료_변조_빈_중복_accessToken_쿠키가_있어도_Controller로_진행한다()
      throws Exception {
    when(userService.signUp(any()))
        .thenReturn(new UserSignUpResponse("테스트유저"));
    when(userService.login(any(UserLoginRequest.class)))
        .thenReturn(new UserLoginResult("테스트유저", "access", "refresh"));
    when(jwtCookieProvider.createAccessTokenCookie("access"))
        .thenReturn(ResponseCookie.from("accessToken", "access").path("/").build());
    when(jwtCookieProvider.createRefreshTokenCookie("refresh"))
        .thenReturn(ResponseCookie.from("refreshToken", "refresh")
            .path("/api/users/reissue").build());

    List<CookieScenario> scenarios = invalidCookieScenarios();
    List<Executable> requests = scenarios.stream()
        .flatMap(scenario -> java.util.stream.Stream.of(
            (Executable) () -> mockMvc.perform(post("/api/users/signup")
                    .cookie(scenario.cookies())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"test@example.com\","
                        + "\"password\":\"password1234\",\"name\":\"테스트유저\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("회원가입이 완료되었습니다.")),
            (Executable) () -> mockMvc.perform(post("/api/users/login")
                    .cookie(scenario.cookies())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"test@example.com\","
                        + "\"password\":\"password1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("로그인되었습니다.")),
            (Executable) () -> mockMvc.perform(get("/api/health")
                    .cookie(scenario.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("ok")),
            (Executable) () -> mockMvc.perform(get("/api/health/error")
                    .cookie(scenario.cookies()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                    .value("요청한 리소스를 찾을 수 없습니다."))
        ))
        .toList();

    assertAll(requests);
    verify(userService, times(scenarios.size())).signUp(any());
    verify(userService, times(scenarios.size())).login(any(UserLoginRequest.class));
  }

  @Test
  void 공개_제외는_정확한_HTTP_method와_path에만_적용된다() throws Exception {
    Cookie invalid = new Cookie("accessToken", "invalid-token");
    List<Executable> requests = List.of(
        () -> mockMvc.perform(get("/api/users/login").cookie(invalid))
            .andExpect(status().isUnauthorized()),
        () -> mockMvc.perform(get("/api/users/signup").cookie(invalid))
            .andExpect(status().isUnauthorized()),
        () -> mockMvc.perform(post("/api/health").cookie(invalid))
            .andExpect(status().isUnauthorized()),
        () -> mockMvc.perform(post("/api/health/error").cookie(invalid))
            .andExpect(status().isUnauthorized()),
        () -> mockMvc.perform(post("/api/users/login/extra").cookie(invalid))
            .andExpect(status().isUnauthorized()),
        () -> mockMvc.perform(get("/api/health/extra").cookie(invalid))
            .andExpect(status().isUnauthorized())
    );

    assertAll(requests);
    verifyNoInteractions(userService);
  }

  @Test
  void 요청이_끝난_뒤_SecurityContext가_다음_요청으로_누출되지_않는다() throws Exception {
    mockMvc.perform(get("/api/admin/products")
            .cookie(new Cookie("accessToken", validToken(UserRole.ADMIN))))
        .andExpect(status().isOk());

    mockMvc.perform(get("/api/admin/products"))
        .andExpect(status().isUnauthorized());
  }

  private String validToken(UserRole role) {
    return jwtTokenProvider.createAccessToken(role.name().toLowerCase() + "@example.com", role);
  }

  private String signedToken(
      String subject,
      Object type,
      Object role,
      Date expiration,
      boolean includeExpiration
  ) {
    SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    JwtBuilder builder = Jwts.builder().issuedAt(new Date());
    if (subject != null) {
      builder.subject(subject);
    }
    if (type != null) {
      builder.claim("type", type);
    }
    if (role != null) {
      builder.claim("role", role);
    }
    if (includeExpiration) {
      builder.expiration(expiration);
    }
    return builder.signWith(key).compact();
  }

  private String tamperSignature(String token) {
    int signatureStart = token.lastIndexOf('.') + 1;
    char signatureFirstCharacter = token.charAt(signatureStart);
    char replacement = signatureFirstCharacter == 'A' ? 'B' : 'A';
    return token.substring(0, signatureStart)
        + replacement
        + token.substring(signatureStart + 1);
  }

  private List<CookieScenario> invalidCookieScenarios() {
    Date expired = new Date(System.currentTimeMillis() - 1_000L);
    return List.of(
        new CookieScenario(
            "expired",
            new Cookie[]{new Cookie("accessToken",
                signedToken("user@example.com", "access", "USER", expired, true))}),
        new CookieScenario(
            "tampered",
            new Cookie[]{new Cookie("accessToken", tamperSignature(validToken(UserRole.USER)))}),
        new CookieScenario(
            "blank",
            new Cookie[]{new Cookie("accessToken", "")}),
        new CookieScenario(
            "duplicate",
            new Cookie[]{
                new Cookie("accessToken", "first-invalid-token"),
                new Cookie("accessToken", "second-invalid-token")
            })
    );
  }

  private record CookieScenario(String name, Cookie[] cookies) {
  }
}
