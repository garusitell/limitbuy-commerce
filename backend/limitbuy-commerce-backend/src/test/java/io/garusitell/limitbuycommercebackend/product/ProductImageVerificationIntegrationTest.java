package io.garusitell.limitbuycommercebackend.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductImageRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * PI-01 ~ PI-08 독립 검증 통합 테스트.
 *
 * <p>클래스·메서드에 {@code @Transactional}을 두지 않아 각 MockMvc 요청과 재조회가
 * 실제 MySQL 커밋/롤백 경계에서 별도 트랜잭션으로 실행된다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProductImageVerificationIntegrationTest {

  @Container
  @ServiceConnection
  static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private JwtTokenProvider jwtTokenProvider;

  @Autowired
  private CategoryRepository categoryRepository;

  @Autowired
  private ProductRepository productRepository;

  @Autowired
  private ProductImageRepository productImageRepository;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  private Category category;

  @BeforeEach
  void setUp() {
    productImageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    category = categoryRepository.save(Category.create("전자기기"));
  }

  @Test
  void PI01_이미지_없는_상품은_공개_관리자_목록과_상세에서_null과_빈배열이다() throws Exception {
    Product product = createOnSaleProduct("이미지 없는 상품");

    JsonNode publicList = getJson("/api/products", null);
    JsonNode publicItem = findItemById(publicList.path("data").path("items"), product.getId());
    assertThat(publicItem.has("representativeImageUrl")).isTrue();
    assertThat(publicItem.get("representativeImageUrl").isNull()).isTrue();

    JsonNode publicDetail = getJson("/api/products/" + product.getId(), null);
    assertThat(publicDetail.path("data").has("representativeImageUrl")).isTrue();
    assertThat(publicDetail.path("data").get("representativeImageUrl").isNull()).isTrue();
    assertThat(publicDetail.path("data").path("images").isArray()).isTrue();
    assertThat(publicDetail.path("data").path("images")).isEmpty();

    JsonNode adminList = getJson("/api/admin/products", adminCookie());
    JsonNode adminItem = findItemById(adminList.path("data").path("items"), product.getId());
    assertThat(adminItem.has("representativeImageUrl")).isTrue();
    assertThat(adminItem.get("representativeImageUrl").isNull()).isTrue();

    JsonNode adminDetail = getJson("/api/admin/products/" + product.getId(), adminCookie());
    assertThat(adminDetail.path("data").has("representativeImageUrl")).isTrue();
    assertThat(adminDetail.path("data").get("representativeImageUrl").isNull()).isTrue();
    assertThat(adminDetail.path("data").path("images").isArray()).isTrue();
    assertThat(adminDetail.path("data").path("images")).isEmpty();
  }

  @Test
  void PI02_유효한_URL_두개를_다른_순서로_등록하면_최저_순서가_대표다() throws Exception {
    Product product = createOnSaleProduct("다중 이미지 상품");

    long secondId = registerImage(product.getId(), "https://example.com/second.jpg", 1);
    long firstId = registerImage(product.getId(), "http://example.com/first.jpg", 0);

    assertThat(firstId).isPositive();
    assertThat(secondId).isPositive();
    assertThat(firstId).isNotEqualTo(secondId);

    // 공개 목록·상세
    JsonNode publicList = getJson("/api/products", null);
    JsonNode publicItem = findItemById(publicList.path("data").path("items"), product.getId());
    assertThat(publicItem.path("representativeImageUrl").asText())
        .isEqualTo("http://example.com/first.jpg");

    JsonNode publicDetail = getJson("/api/products/" + product.getId(), null);
    assertThat(publicDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("http://example.com/first.jpg");
    assertOrderedImages(
        publicDetail.path("data").path("images"),
        List.of(firstId, secondId),
        List.of("http://example.com/first.jpg", "https://example.com/second.jpg"),
        List.of(0, 1));

    // 관리자 목록·상세
    JsonNode adminList = getJson("/api/admin/products", adminCookie());
    JsonNode adminItem = findItemById(adminList.path("data").path("items"), product.getId());
    assertThat(adminItem.path("representativeImageUrl").asText())
        .isEqualTo("http://example.com/first.jpg");

    JsonNode adminDetail = getJson("/api/admin/products/" + product.getId(), adminCookie());
    assertThat(adminDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("http://example.com/first.jpg");
    assertOrderedImages(
        adminDetail.path("data").path("images"),
        List.of(firstId, secondId),
        List.of("http://example.com/first.jpg", "https://example.com/second.jpg"),
        List.of(0, 1));
  }

  @Test
  void PI03_기존_0과_1의_순서를_한번에_교환하면_커밋후_재조회에서_새_순서와_대표를_반환한다()
      throws Exception {
    Product product = createOnSaleProduct("순서 교환 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 0);
    long idB = registerImage(product.getId(), "https://example.com/b.jpg", 1);

    String swapBody = objectMapper.writeValueAsString(Map.of(
        "images", List.of(
            Map.of("imageId", idA, "displayOrder", 1),
            Map.of("imageId", idB, "displayOrder", 0))));

    mockMvc.perform(put("/api/admin/products/" + product.getId() + "/images/order")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content(swapBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    // 새 요청으로 재조회 (공개·관리자)
    JsonNode publicList = getJson("/api/products", null);
    assertThat(findItemById(publicList.path("data").path("items"), product.getId())
        .path("representativeImageUrl").asText()).isEqualTo("https://example.com/b.jpg");

    JsonNode publicDetail = getJson("/api/products/" + product.getId(), null);
    assertThat(publicDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/b.jpg");
    assertOrderedImages(
        publicDetail.path("data").path("images"),
        List.of(idB, idA),
        List.of("https://example.com/b.jpg", "https://example.com/a.jpg"),
        List.of(0, 1));

    JsonNode adminDetail = getJson("/api/admin/products/" + product.getId(), adminCookie());
    assertThat(adminDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/b.jpg");

    // 실제 MySQL 커밋 상태 직접 확인
    assertDbImages(
        product.getId(),
        List.of(idB, idA),
        List.of("https://example.com/b.jpg", "https://example.com/a.jpg"),
        List.of(0, 1));
  }

  @Test
  void PI04_잘못된_순서_변경_요청은_거부하고_대상과_다른_상품의_상태를_보존한다()
      throws Exception {
    Product target = createOnSaleProduct("대상 상품");
    Product other = createOnSaleProduct("다른 상품");
    long idA = registerImage(target.getId(), "https://example.com/a.jpg", 0);
    long idB = registerImage(target.getId(), "https://example.com/b.jpg", 1);
    long otherId = registerImage(other.getId(), "https://example.com/other.jpg", 0);
    long missingId = 999_999L;

    List<OrderFailureCase> cases = List.of(
        new OrderFailureCase("누락",
            Map.of("images", List.of(Map.of("imageId", idA, "displayOrder", 0))),
            400),
        new OrderFailureCase("빈 목록",
            Map.of("images", List.of()),
            400),
        new OrderFailureCase("중복 imageId",
            Map.of("images", List.of(
                Map.of("imageId", idA, "displayOrder", 0),
                Map.of("imageId", idA, "displayOrder", 1))),
            400),
        new OrderFailureCase("없는 imageId",
            Map.of("images", List.of(
                Map.of("imageId", idA, "displayOrder", 0),
                Map.of("imageId", missingId, "displayOrder", 1))),
            400),
        new OrderFailureCase("다른 상품 imageId",
            Map.of("images", List.of(
                Map.of("imageId", idA, "displayOrder", 0),
                Map.of("imageId", otherId, "displayOrder", 1))),
            400),
        new OrderFailureCase("중복 displayOrder",
            Map.of("images", List.of(
                Map.of("imageId", idA, "displayOrder", 0),
                Map.of("imageId", idB, "displayOrder", 0))),
            409),
        new OrderFailureCase("음수 displayOrder",
            Map.of("images", List.of(
                Map.of("imageId", idA, "displayOrder", -1),
                Map.of("imageId", idB, "displayOrder", 1))),
            400)
    );

    for (OrderFailureCase failureCase : cases) {
      mockMvc.perform(put("/api/admin/products/" + target.getId() + "/images/order")
              .cookie(adminCookie())
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(failureCase.payload())))
          .andExpect(status().is(failureCase.expectedStatus()))
          .andExpect(jsonPath("$.success").value(false));

      assertDbImages(
          target.getId(),
          List.of(idA, idB),
          List.of("https://example.com/a.jpg", "https://example.com/b.jpg"),
          List.of(0, 1));
      assertDbImages(
          other.getId(),
          List.of(otherId),
          List.of("https://example.com/other.jpg"),
          List.of(0));
    }

    // API 재조회로 대표 URL·순서 보존 확인
    JsonNode targetDetail = getJson("/api/products/" + target.getId(), null);
    assertThat(targetDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/a.jpg");
    JsonNode otherDetail = getJson("/api/products/" + other.getId(), null);
    assertThat(otherDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/other.jpg");
  }

  @Test
  void PI05_익명과_일반_사용자의_이미지_변경_요청은_401_403이고_상태를_유지한다()
      throws Exception {
    Product product = createOnSaleProduct("권한 검증 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 0);
    String createBody = "{\"imageUrl\":\"https://example.com/new.jpg\",\"displayOrder\":1}";
    String orderBody = "{\"images\":[{\"imageId\":" + idA + ",\"displayOrder\":5}]}";

    // 익명: 401
    mockMvc.perform(post("/api/admin/products/" + product.getId() + "/images")
            .contentType(MediaType.APPLICATION_JSON).content(createBody))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(put("/api/admin/products/" + product.getId() + "/images/order")
            .contentType(MediaType.APPLICATION_JSON).content(orderBody))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idA))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false));

    // 일반 사용자: 403
    mockMvc.perform(post("/api/admin/products/" + product.getId() + "/images")
            .cookie(userCookie())
            .contentType(MediaType.APPLICATION_JSON).content(createBody))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(put("/api/admin/products/" + product.getId() + "/images/order")
            .cookie(userCookie())
            .contentType(MediaType.APPLICATION_JSON).content(orderBody))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idA)
            .cookie(userCookie()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false));

    // 저장 상태 유지
    assertDbImages(
        product.getId(),
        List.of(idA),
        List.of("https://example.com/a.jpg"),
        List.of(0));
    JsonNode detail = getJson("/api/products/" + product.getId(), null);
    assertThat(detail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/a.jpg");
  }

  @Test
  void PI06_대표_이미지_삭제후_다음_이미지가_대표가되고_마지막_삭제후_null과_빈배열이다()
      throws Exception {
    Product product = createOnSaleProduct("삭제 검증 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 0);
    long idB = registerImage(product.getId(), "https://example.com/b.jpg", 1);

    // 대표 삭제
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idA)
            .cookie(adminCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    JsonNode afterFirstDeletePublic = getJson("/api/products/" + product.getId(), null);
    assertThat(afterFirstDeletePublic.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/b.jpg");
    assertOrderedImages(
        afterFirstDeletePublic.path("data").path("images"),
        List.of(idB),
        List.of("https://example.com/b.jpg"),
        List.of(1));

    JsonNode afterFirstDeleteList = getJson("/api/products", null);
    assertThat(findItemById(afterFirstDeleteList.path("data").path("items"), product.getId())
        .path("representativeImageUrl").asText()).isEqualTo("https://example.com/b.jpg");

    // 마지막 삭제
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idB)
            .cookie(adminCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    JsonNode afterLastDeletePublic = getJson("/api/products/" + product.getId(), null);
    assertThat(afterLastDeletePublic.path("data").has("representativeImageUrl")).isTrue();
    assertThat(afterLastDeletePublic.path("data").get("representativeImageUrl").isNull()).isTrue();
    assertThat(afterLastDeletePublic.path("data").path("images")).isEmpty();

    JsonNode afterLastDeleteAdmin = getJson("/api/admin/products/" + product.getId(), adminCookie());
    assertThat(afterLastDeleteAdmin.path("data").has("representativeImageUrl")).isTrue();
    assertThat(afterLastDeleteAdmin.path("data").get("representativeImageUrl").isNull()).isTrue();
    assertThat(afterLastDeleteAdmin.path("data").path("images")).isEmpty();

    JsonNode afterLastDeleteList = getJson("/api/products", null);
    JsonNode listItem = findItemById(afterLastDeleteList.path("data").path("items"), product.getId());
    assertThat(listItem.has("representativeImageUrl")).isTrue();
    assertThat(listItem.get("representativeImageUrl").isNull()).isTrue();

    assertThat(dbImageCount(product.getId())).isZero();
  }

  @Test
  void PI07_잘못된URL_중복순서_없는상품_다른상품이미지삭제는_400_409_404_404이고_상태를_유지한다()
      throws Exception {
    Product product = createOnSaleProduct("오류 검증 상품");
    Product other = createOnSaleProduct("다른 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 0);
    long otherImageId = registerImage(other.getId(), "https://example.com/other.jpg", 0);

    // 잘못된 URL -> 400
    for (String badUrl : List.of(
        "ftp://example.com/a.jpg",
        "javascript:alert(1)",
        "   ",
        "https://user:pass@example.com/a.jpg",
        "https:///no-host.jpg")) {
      mockMvc.perform(post("/api/admin/products/" + product.getId() + "/images")
              .cookie(adminCookie())
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(
                  Map.of("imageUrl", badUrl, "displayOrder", 1))))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.success").value(false));
    }

    // 중복 순서 등록 -> 409
    mockMvc.perform(post("/api/admin/products/" + product.getId() + "/images")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(
                Map.of("imageUrl", "https://example.com/dup.jpg", "displayOrder", 0))))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.success").value(false));

    // 존재하지 않는 상품 -> 404 (등록/삭제/순서 변경)
    mockMvc.perform(post("/api/admin/products/999999/images")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"imageUrl\":\"https://example.com/x.jpg\",\"displayOrder\":0}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(delete("/api/admin/products/999999/images/" + idA)
            .cookie(adminCookie()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(put("/api/admin/products/999999/images/order")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"images\":[]}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));

    // 다른 상품의 이미지 삭제 -> 404
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + otherImageId)
            .cookie(adminCookie()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));

    // 기존 이미지 유지 확인
    assertDbImages(
        product.getId(),
        List.of(idA),
        List.of("https://example.com/a.jpg"),
        List.of(0));
    assertDbImages(
        other.getId(),
        List.of(otherImageId),
        List.of("https://example.com/other.jpg"),
        List.of(0));
  }

  @Test
  void PI08_판매중이_아닌_상품은_공개에서_숨기고_관리자에서는_이미지를_확인한다() throws Exception {
    Product draft = productRepository.save(
        Product.create("초안 상품", null, Money.of(10_000L), category));
    Product stopped = Product.create("중지 상품", null, Money.of(20_000L), category);
    stopped.stopSale();
    stopped = productRepository.save(stopped);

    long draftImg = registerImage(draft.getId(), "https://example.com/draft.jpg", 0);
    long stoppedImg = registerImage(stopped.getId(), "https://example.com/stopped.jpg", 0);

    // 공개 목록 미노출
    JsonNode publicList = getJson("/api/products", null);
    assertThat(publicList.path("data").path("items")).isEmpty();

    // 공개 상세 404
    mockMvc.perform(get("/api/products/" + draft.getId()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));
    mockMvc.perform(get("/api/products/" + stopped.getId()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));

    // 관리자 목록·상세에서 이미지 확인
    JsonNode adminList = getJson("/api/admin/products", adminCookie());
    assertThat(findItemById(adminList.path("data").path("items"), draft.getId())
        .path("representativeImageUrl").asText()).isEqualTo("https://example.com/draft.jpg");
    assertThat(findItemById(adminList.path("data").path("items"), stopped.getId())
        .path("representativeImageUrl").asText()).isEqualTo("https://example.com/stopped.jpg");

    JsonNode draftDetail = getJson("/api/admin/products/" + draft.getId(), adminCookie());
    assertThat(draftDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/draft.jpg");
    assertOrderedImages(
        draftDetail.path("data").path("images"),
        List.of(draftImg),
        List.of("https://example.com/draft.jpg"),
        List.of(0));

    JsonNode stoppedDetail = getJson("/api/admin/products/" + stopped.getId(), adminCookie());
    assertThat(stoppedDetail.path("data").path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/stopped.jpg");
    assertOrderedImages(
        stoppedDetail.path("data").path("images"),
        List.of(stoppedImg),
        List.of("https://example.com/stopped.jpg"),
        List.of(0));
  }

  @Test
  void product_images_테이블의_FK_순서유일성_음수금지_DB제약을_확인한다() throws Exception {
    Product product = createOnSaleProduct("DB 제약 검증 상품");
    registerImage(product.getId(), "https://example.com/a.jpg", 0);

    // FK 제약: 존재하지 않는 product_id
    assertThatThrownBy(() -> jdbcTemplate.update(
        "INSERT INTO product_images (product_id, image_url, display_order, created_at) "
            + "VALUES (?, ?, ?, NOW(6))",
        999_999L, "https://example.com/orphan.jpg", 0))
        .isInstanceOf(DataIntegrityViolationException.class);

    // 순서 유일성 제약: 같은 product_id + display_order
    assertThatThrownBy(() -> jdbcTemplate.update(
        "INSERT INTO product_images (product_id, image_url, display_order, created_at) "
            + "VALUES (?, ?, ?, NOW(6))",
        product.getId(), "https://example.com/dup.jpg", 0))
        .isInstanceOf(DataIntegrityViolationException.class);

    // 음수 금지 CHECK 제약: display_order < 0 (MySQL 8.4 error code 3819 / SQLState HY000)
    assertThatThrownBy(() -> jdbcTemplate.update(
        "INSERT INTO product_images (product_id, image_url, display_order, created_at) "
            + "VALUES (?, ?, ?, NOW(6))",
        product.getId(), "https://example.com/neg.jpg", -1))
        .isInstanceOf(UncategorizedSQLException.class)
        .satisfies(ex -> {
          UncategorizedSQLException sqlEx = (UncategorizedSQLException) ex;
          assertThat(sqlEx.getSQLException().getErrorCode()).isEqualTo(3819);
          assertThat(sqlEx.getMessage()).contains("product_images_chk_1");
        });
  }

  @Test
  void 보조검증_상세조회와_분리해_순서교환_삭제_DB와_목록_재조회를_확인한다() throws Exception {
    Product product = createOnSaleProduct("보조 검증 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 0);
    long idB = registerImage(product.getId(), "https://example.com/b.jpg", 1);

    // 0번과 1번 순서 교환
    String swapBody = objectMapper.writeValueAsString(Map.of(
        "images", List.of(
            Map.of("imageId", idA, "displayOrder", 1),
            Map.of("imageId", idB, "displayOrder", 0))));
    mockMvc.perform(put("/api/admin/products/" + product.getId() + "/images/order")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content(swapBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    // MySQL 커밋 상태 및 공개/관리자 목록 재조회
    assertDbImages(
        product.getId(),
        List.of(idB, idA),
        List.of("https://example.com/b.jpg", "https://example.com/a.jpg"),
        List.of(0, 1));
    assertThat(findItemById(getJson("/api/products", null).path("data").path("items"),
        product.getId()).path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/b.jpg");
    assertThat(findItemById(getJson("/api/admin/products", adminCookie()).path("data").path("items"),
        product.getId()).path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/b.jpg");

    // 대표 이미지(idB) 삭제 -> idA가 대표로 승격
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idB)
            .cookie(adminCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    assertDbImages(
        product.getId(),
        List.of(idA),
        List.of("https://example.com/a.jpg"),
        List.of(1));
    assertThat(findItemById(getJson("/api/products", null).path("data").path("items"),
        product.getId()).path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/a.jpg");
    assertThat(findItemById(getJson("/api/admin/products", adminCookie()).path("data").path("items"),
        product.getId()).path("representativeImageUrl").asText())
        .isEqualTo("https://example.com/a.jpg");

    // 마지막 이미지(idA) 삭제 -> DB 0건, 공개/관리자 목록 representativeImageUrl null
    mockMvc.perform(delete("/api/admin/products/" + product.getId() + "/images/" + idA)
            .cookie(adminCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    assertThat(dbImageCount(product.getId())).isZero();
    JsonNode publicItem = findItemById(getJson("/api/products", null).path("data").path("items"),
        product.getId());
    assertThat(publicItem.has("representativeImageUrl")).isTrue();
    assertThat(publicItem.get("representativeImageUrl").isNull()).isTrue();
    JsonNode adminItem = findItemById(
        getJson("/api/admin/products", adminCookie()).path("data").path("items"),
        product.getId());
    assertThat(adminItem.has("representativeImageUrl")).isTrue();
    assertThat(adminItem.get("representativeImageUrl").isNull()).isTrue();
  }

  @Test
  void PI10_등록과_순서변경의_소수_입력은_모두_400이고_DB와_공개_관리자_조회_상태를_유지한다()
      throws Exception {
    Product product = createOnSaleProduct("소수 입력 검증 상품");
    long idA = registerImage(product.getId(), "https://example.com/a.jpg", 1);
    long idB = registerImage(product.getId(), "https://example.com/b.jpg", 3);

    List<Long> expectedIds = List.of(idA, idB);
    List<String> expectedUrls = List.of("https://example.com/a.jpg", "https://example.com/b.jpg");
    List<Integer> expectedOrders = List.of(1, 3);

    String createUrl = "/api/admin/products/" + product.getId() + "/images";
    String orderUrl = "/api/admin/products/" + product.getId() + "/images/order";

    List<RawRequestCase> cases = List.of(
        // -0.5가 0으로 절삭되면 미사용 순서 0으로 등록되어 대표 이미지가 변경됨
        new RawRequestCase("등록 음수 소수 displayOrder (-0.5)", "POST", createUrl,
            "{\"imageUrl\":\"https://example.com/frac-neg.jpg\",\"displayOrder\":-0.5}"),
        // 2.9가 2로 절삭되면 미사용 순서 2로 3번째 이미지가 등록됨
        new RawRequestCase("등록 양수 소수 displayOrder (2.9)", "POST", createUrl,
            "{\"imageUrl\":\"https://example.com/frac-pos.jpg\",\"displayOrder\":2.9}"),
        // 0.9가 0으로 절삭되면 idB가 0번, idA가 3번으로 교환되어 대표 이미지가 b.jpg로 변경됨
        new RawRequestCase("순서 변경 소수 displayOrder (0.9)", "PUT", orderUrl,
            "{\"images\":[{\"imageId\":" + idA + ",\"displayOrder\":3},"
                + "{\"imageId\":" + idB + ",\"displayOrder\":0.9}]}"),
        // idA.9가 idA로 절삭되면 idB가 0번, idA가 3번으로 교환되어 대표 이미지가 b.jpg로 변경됨
        new RawRequestCase("순서 변경 소수 imageId (.9)", "PUT", orderUrl,
            "{\"images\":[{\"imageId\":" + idA + ".9,\"displayOrder\":3},"
                + "{\"imageId\":" + idB + ",\"displayOrder\":0}]}"),
        // idA.1은 절삭·반올림 모두 idA가 되어 순서가 교환되고 대표 이미지가 b.jpg로 변경됨
        new RawRequestCase("순서 변경 소수 imageId (.1)", "PUT", orderUrl,
            "{\"images\":[{\"imageId\":" + idA + ".1,\"displayOrder\":3},"
                + "{\"imageId\":" + idB + ",\"displayOrder\":0}]}")
    );

    for (RawRequestCase requestCase : cases) {
      var requestBuilder = "POST".equals(requestCase.method())
          ? post(requestCase.url())
          : put(requestCase.url());

      mockMvc.perform(requestBuilder
              .cookie(adminCookie())
              .contentType(MediaType.APPLICATION_JSON)
              .content(requestCase.rawJson()))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.success").value(false));

      assertThat(dbImageCount(product.getId()))
          .as(requestCase.name() + " 이후 DB 이미지 개수")
          .isEqualTo(2);
      assertDbImages(product.getId(), expectedIds, expectedUrls, expectedOrders);

      JsonNode publicList = getJson("/api/products", null);
      assertThat(findItemById(publicList.path("data").path("items"), product.getId())
          .path("representativeImageUrl").asText())
          .as(requestCase.name() + " 이후 공개 목록 대표 URL")
          .isEqualTo("https://example.com/a.jpg");

      JsonNode publicDetail = getJson("/api/products/" + product.getId(), null);
      assertThat(publicDetail.path("data").path("representativeImageUrl").asText())
          .as(requestCase.name() + " 이후 공개 상세 대표 URL")
          .isEqualTo("https://example.com/a.jpg");
      assertOrderedImages(
          publicDetail.path("data").path("images"),
          expectedIds, expectedUrls, expectedOrders);

      JsonNode adminList = getJson("/api/admin/products", adminCookie());
      assertThat(findItemById(adminList.path("data").path("items"), product.getId())
          .path("representativeImageUrl").asText())
          .as(requestCase.name() + " 이후 관리자 목록 대표 URL")
          .isEqualTo("https://example.com/a.jpg");

      JsonNode adminDetail = getJson("/api/admin/products/" + product.getId(), adminCookie());
      assertThat(adminDetail.path("data").path("representativeImageUrl").asText())
          .as(requestCase.name() + " 이후 관리자 상세 대표 URL")
          .isEqualTo("https://example.com/a.jpg");
      assertOrderedImages(
          adminDetail.path("data").path("images"),
          expectedIds, expectedUrls, expectedOrders);
    }
  }

  private Product createOnSaleProduct(String name) {
    Product product = Product.create(name, "설명", Money.of(10_000L), category);
    product.startSale();
    return productRepository.save(product);
  }

  private long registerImage(Long productId, String imageUrl, int displayOrder) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/admin/products/" + productId + "/images")
            .cookie(adminCookie())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(
                Map.of("imageUrl", imageUrl, "displayOrder", displayOrder))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.id").isNumber())
        .andExpect(jsonPath("$.data.imageUrl").value(imageUrl))
        .andExpect(jsonPath("$.data.displayOrder").value(displayOrder))
        .andReturn();

    JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
    return root.path("data").path("id").asLong();
  }

  private JsonNode getJson(String path, Cookie cookie) throws Exception {
    var request = get(path);
    if (cookie != null) {
      request.cookie(cookie);
    }
    MvcResult result = mockMvc.perform(request)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andReturn();
    return objectMapper.readTree(result.getResponse().getContentAsString());
  }

  private Cookie adminCookie() {
    return new Cookie("accessToken",
        jwtTokenProvider.createAccessToken("admin@example.com", UserRole.ADMIN));
  }

  private Cookie userCookie() {
    return new Cookie("accessToken",
        jwtTokenProvider.createAccessToken("user@example.com", UserRole.USER));
  }

  private JsonNode findItemById(JsonNode items, Long productId) {
    for (JsonNode item : items) {
      if (item.path("id").asLong() == productId) {
        return item;
      }
    }
    throw new AssertionError("상품을 목록에서 찾을 수 없습니다. productId=" + productId);
  }

  private void assertOrderedImages(
      JsonNode images, List<Long> ids, List<String> urls, List<Integer> orders
  ) {
    assertThat(images).hasSize(ids.size());
    for (int i = 0; i < ids.size(); i++) {
      assertThat(images.get(i).path("id").asLong()).isEqualTo(ids.get(i));
      assertThat(images.get(i).path("imageUrl").asText()).isEqualTo(urls.get(i));
      assertThat(images.get(i).path("displayOrder").asInt()).isEqualTo(orders.get(i));
    }
  }

  private void assertDbImages(
      Long productId, List<Long> ids, List<String> urls, List<Integer> orders
  ) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
        "SELECT id, image_url, display_order FROM product_images "
            + "WHERE product_id = ? ORDER BY display_order ASC",
        productId);
    assertThat(rows).hasSize(ids.size());
    for (int i = 0; i < ids.size(); i++) {
      assertThat(((Number) rows.get(i).get("id")).longValue()).isEqualTo(ids.get(i));
      assertThat(rows.get(i).get("image_url")).isEqualTo(urls.get(i));
      assertThat(((Number) rows.get(i).get("display_order")).intValue()).isEqualTo(orders.get(i));
    }
  }

  private int dbImageCount(Long productId) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM product_images WHERE product_id = ?",
        Integer.class,
        productId);
    return count == null ? 0 : count;
  }

  private record OrderFailureCase(String name, Map<String, Object> payload, int expectedStatus) {
  }

  private record RawRequestCase(String name, String method, String url, String rawJson) {
  }
}
