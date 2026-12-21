package io.garusitell.limitbuycommercebackend.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CategoryVerificationIntegrationTest {

  private static final String PUBLIC_CATEGORIES = "/api/categories";
  private static final String ADMIN_CATEGORIES = "/api/admin/categories";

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
  private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void clearCategories() {
    jdbcTemplate.update("DELETE FROM categories");
  }

  @Test
  void CA01_익명_목록은_빈_배열_또는_이름순으로_정렬된_ID와_이름을_반환한다() throws Exception {
    mockMvc.perform(get(PUBLIC_CATEGORIES))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty());

    long zebraId = insertCategory("Zebra");
    long alphaId = insertCategory("Alpha");

    mockMvc.perform(get(PUBLIC_CATEGORIES))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].id").value(is(alphaId), Long.class))
        .andExpect(jsonPath("$.data[0].name").value("Alpha"))
        .andExpect(jsonPath("$.data[1].id").value(is(zebraId), Long.class))
        .andExpect(jsonPath("$.data[1].name").value("Zebra"));
  }

  @Test
  void CA02_관리자_등록은_이름을_정규화하고_잘못된_이름과_중복은_저장하지_않는다() throws Exception {
    var response = register("  신발  ", UserRole.ADMIN)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.id").isNumber())
        .andExpect(jsonPath("$.data.name").value("신발"))
        .andReturn()
        .getResponse();
    long createdId = objectMapper.readTree(response.getContentAsString()).at("/data/id").asLong();
    List<CategoryRow> expected = List.of(new CategoryRow(createdId, "신발"));
    assertThat(categories()).isEqualTo(expected);

    register("   ", UserRole.ADMIN)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false));
    assertThat(categories()).isEqualTo(expected);

    register("a".repeat(101), UserRole.ADMIN)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false));
    assertThat(categories()).isEqualTo(expected);

    register("신발 ", UserRole.ADMIN)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.success").value(false));
    assertThat(categories()).isEqualTo(expected);
  }

  @Test
  void CA03_익명과_일반_사용자는_등록할_수_없고_저장된_상태는_그대로다() throws Exception {
    long existingId = insertCategory("기존");
    List<CategoryRow> expected = List.of(new CategoryRow(existingId, "기존"));

    register("익명 등록", null)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false));
    assertThat(categories()).isEqualTo(expected);

    register("일반 사용자 등록", UserRole.USER)
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false));
    assertThat(categories()).isEqualTo(expected);
  }

  @Test
  void CA04_동시_중복_등록은_201과_409를_각각_한번_반환하고_한건만_저장한다() throws Exception {
    String name = "동시 등록";
    CyclicBarrier start = new CyclicBarrier(2);
    Callable<Integer> request = () -> {
      start.await(10, TimeUnit.SECONDS);
      return register(name, UserRole.ADMIN).andReturn().getResponse().getStatus();
    };

    var executor = Executors.newFixedThreadPool(2);
    try {
      var first = executor.submit(request);
      var second = executor.submit(request);
      assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(HttpStatus.CREATED.value(), HttpStatus.CONFLICT.value());
    } finally {
      executor.shutdownNow();
    }

    assertThat(categories()).extracting(CategoryRow::name).containsExactly(name);
  }

  private ResultActions register(String name, UserRole role) throws Exception {
    var request = post(ADMIN_CATEGORIES)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(Map.of("name", name)));
    if (role != null) {
      request.cookie(new Cookie("accessToken",
          jwtTokenProvider.createAccessToken("category-tester@example.com", role)));
    }
    return mockMvc.perform(request);
  }

  private long insertCategory(String name) {
    jdbcTemplate.update(
        "INSERT INTO categories (name, created_at, updated_at) VALUES (?, NOW(), NOW())", name);
    return jdbcTemplate.queryForObject("SELECT id FROM categories WHERE name = ?", Long.class, name);
  }

  private List<CategoryRow> categories() {
    return jdbcTemplate.query("SELECT id, name FROM categories ORDER BY id",
        (result, rowNumber) -> new CategoryRow(result.getLong("id"), result.getString("name")));
  }

  private record CategoryRow(long id, String name) {
  }
}
