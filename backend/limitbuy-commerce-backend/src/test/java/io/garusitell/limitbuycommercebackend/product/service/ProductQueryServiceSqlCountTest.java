package io.garusitell.limitbuycommercebackend.product.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductImage;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductImageRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ActiveProfiles("test")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class ProductQueryServiceSqlCountTest {

  @Container
  @ServiceConnection
  static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

  @Autowired
  private ProductQueryService productQueryService;

  @Autowired
  private ProductRepository productRepository;

  @Autowired
  private CategoryRepository categoryRepository;

  @Autowired
  private ProductImageRepository productImageRepository;

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private EntityManagerFactory entityManagerFactory;

  @Test
  void 공개_Slice는_Product와_Category와_대표이미지를_정확히_3개_SQL로_조회한다() {
    Category electronics = saveCategory("전자기기");
    Category food = saveCategory("식품");
    saveOnSaleProducts(electronics, electronics, food);
    flushClearAndResetStatistics();

    ProductSliceResult result = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 100));

    assertThat(result.items()).hasSize(3);
    assertThat(result.items()).extracting(item -> item.category().name())
        .containsExactlyInAnyOrder("전자기기", "전자기기", "식품");
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(3L);
  }

  @Test
  void Product와_중복_Category가_늘어도_공개_Slice_SQL은_3개를_유지한다() {
    Category category = saveCategory("전자기기");
    saveOnSaleProducts(category, category, category, category, category);
    flushClearAndResetStatistics();

    ProductSliceResult result = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 100));

    assertThat(result.items()).hasSize(5);
    assertThat(result.items()).allSatisfy(
        item -> assertThat(item.category().name()).isEqualTo("전자기기"));
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(3L);
  }

  @Test
  void 관리자_Page는_Product_count_Category_대표이미지를_정확히_4개_SQL로_조회한다() {
    Category electronics = saveCategory("전자기기");
    Category food = saveCategory("식품");
    saveOnSaleProducts(electronics, electronics, food);
    flushClearAndResetStatistics();

    AdminProductPageResult result = productQueryService.getAdminProducts(
        new AdminProductListQuery(null, 0, 2));

    assertThat(result.items()).hasSize(2);
    assertThat(result.totalElements()).isEqualTo(3L);
    assertThat(result.totalPages()).isEqualTo(2);
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(4L);
  }

  @Test
  void PI09_이미지가_여러장인_상품수가_늘어도_공개_Slice는_3개_관리자_Page는_4개_SQL을_유지한다() {
    Category electronics = saveCategory("전자기기");
    Category food = saveCategory("식품");
    saveOnSaleProductsWithImages(electronics, electronics, food);
    flushClearAndResetStatistics();

    ProductSliceResult threeItems = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 100));
    assertThat(threeItems.items()).hasSize(3);
    assertThat(threeItems.items()).allSatisfy(
        item -> assertThat(item.representativeImageUrl()).endsWith("/0.jpg"));
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(3L);

    flushClearAndResetStatistics();
    AdminProductPageResult adminThreeItems = productQueryService.getAdminProducts(
        new AdminProductListQuery(null, 0, 2));
    assertThat(adminThreeItems.items()).hasSize(2);
    assertThat(adminThreeItems.totalElements()).isEqualTo(3L);
    assertThat(adminThreeItems.items()).allSatisfy(
        item -> assertThat(item.representativeImageUrl()).endsWith("/0.jpg"));
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(4L);

    // 상품 추가 (총 6개) 후에도 SQL 수는 동일하게 고정된다
    saveOnSaleProductsWithImages(electronics, food, electronics);
    flushClearAndResetStatistics();

    ProductSliceResult sixItems = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 100));
    assertThat(sixItems.items()).hasSize(6);
    assertThat(sixItems.items()).allSatisfy(
        item -> assertThat(item.representativeImageUrl()).endsWith("/0.jpg"));
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(3L);

    flushClearAndResetStatistics();
    AdminProductPageResult adminSixItems = productQueryService.getAdminProducts(
        new AdminProductListQuery(null, 0, 5));
    assertThat(adminSixItems.items()).hasSize(5);
    assertThat(adminSixItems.totalElements()).isEqualTo(6L);
    assertThat(adminSixItems.items()).allSatisfy(
        item -> assertThat(item.representativeImageUrl()).endsWith("/0.jpg"));
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(4L);
  }

  @Test
  void PI09_빈_페이지_조회는_이미지_SQL을_실행하지_않는다() {
    flushClearAndResetStatistics();

    ProductSliceResult emptyPublic = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 20));
    assertThat(emptyPublic.items()).isEmpty();
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(1L);

    flushClearAndResetStatistics();

    AdminProductPageResult emptyAdmin = productQueryService.getAdminProducts(
        new AdminProductListQuery(null, 0, 20));
    assertThat(emptyAdmin.items()).isEmpty();
    assertThat(emptyAdmin.totalElements()).isZero();
    assertThat(statistics().getPrepareStatementCount()).isEqualTo(1L);
  }

  private void saveOnSaleProductsWithImages(Category... categories) {
    for (int index = 0; index < categories.length; index++) {
      Product product = Product.create(
          "이미지상품 " + index,
          null,
          Money.of(10_000L + index),
          categories[index]
      );
      product.startSale();
      Product savedProduct = productRepository.save(product);
      productImageRepository.save(new ProductImage(
          savedProduct, "https://example.com/" + savedProduct.getId() + "/1.jpg", 1));
      productImageRepository.save(new ProductImage(
          savedProduct, "https://example.com/" + savedProduct.getId() + "/0.jpg", 0));
    }
  }

  private void saveOnSaleProducts(Category... categories) {
    for (int index = 0; index < categories.length; index++) {
      Product product = Product.create(
          "상품 " + index,
          null,
          Money.of(10_000L + index),
          categories[index]
      );
      product.startSale();
      Product savedProduct = productRepository.save(product);
      assertAuditFields(savedProduct);
    }
  }

  private Category saveCategory(String name) {
    Category category = Category.create(name);
    Category savedCategory = categoryRepository.save(category);
    assertAuditFields(savedCategory);
    return savedCategory;
  }

  private void assertAuditFields(Product product) {
    assertThat(product.getCreatedAt()).isNotNull();
    assertThat(product.getUpdatedAt()).isNotNull();
  }

  private void assertAuditFields(Category category) {
    assertThat(category.getCreatedAt()).isNotNull();
    assertThat(category.getUpdatedAt()).isNotNull();
  }

  private void flushClearAndResetStatistics() {
    entityManager.flush();
    entityManager.clear();
    statistics().clear();
  }

  private Statistics statistics() {
    return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
  }
}
