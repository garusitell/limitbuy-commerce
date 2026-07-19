package io.garusitell.limitbuycommercebackend.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ProductTest {

  private static final String PRODUCT_NAME = "한정 상품";
  private static final String DESCRIPTION = "상품 설명";

  @Test
  void 정상_Product를_생성한다() {
    // given
    Category category = createCategory();
    Money price = Money.of(10_000L);

    // when
    Product product = Product.create(PRODUCT_NAME, DESCRIPTION, price, category);

    // then
    assertThat(product.getName()).isEqualTo(PRODUCT_NAME);
    assertThat(product.getDescription()).isEqualTo(DESCRIPTION);
    assertThat(product.getPrice()).isEqualTo(price);
    assertThat(product.getCategory()).isSameAs(category);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.DRAFT);
  }

  @Test
  void Product에_수동_productCode_계약을_제공하지_않는다() throws NoSuchMethodException {
    // when
    Method createMethod = Product.class.getDeclaredMethod(
        "create", String.class, String.class, Money.class, Category.class);
    boolean hasProductCodeField = Arrays.stream(Product.class.getDeclaredFields())
        .anyMatch(field -> field.getName().equals("productCode"));
    boolean hasProductCodeMethod = Arrays.stream(Product.class.getDeclaredMethods())
        .filter(method -> Modifier.isPublic(method.getModifiers()))
        .map(Method::getName)
        .anyMatch(name -> name.toLowerCase().contains("productcode"));

    // then
    assertThat(createMethod.getParameterTypes())
        .containsExactly(String.class, String.class, Money.class, Category.class);
    assertThat(hasProductCodeField).isFalse();
    assertThat(hasProductCodeMethod).isFalse();
  }

  @Test
  void 상품명의_앞뒤_공백을_제거한다() {
    // when
    Product product = Product.create(
        "  한정 상품  ", DESCRIPTION, Money.of(10_000L), createCategory());

    // then
    assertThat(product.getName()).isEqualTo(PRODUCT_NAME);
  }

  @Test
  void null_상품명으로_Product를_생성할_수_없다() {
    // when & then
    assertInvalidProductName(
        () -> Product.create(null, DESCRIPTION, Money.of(10_000L), createCategory()));
  }

  @Test
  void 빈_상품명으로_Product를_생성할_수_없다() {
    // when & then
    assertInvalidProductName(
        () -> Product.create("   ", DESCRIPTION, Money.of(10_000L), createCategory()));
  }

  @Test
  void 길이가_200자인_상품명으로_Product를_생성한다() {
    // given
    String name = "가".repeat(200);

    // when
    Product product = Product.create(name, DESCRIPTION, Money.of(10_000L), createCategory());

    // then
    assertThat(product.getName()).hasSize(200);
  }

  @Test
  void 길이가_201자인_상품명으로_Product를_생성할_수_없다() {
    // given
    String name = "가".repeat(201);

    // when & then
    assertInvalidProductName(
        () -> Product.create(name, DESCRIPTION, Money.of(10_000L), createCategory()));
  }

  @Test
  void null_description은_null로_유지한다() {
    // when
    Product product = Product.create(
        PRODUCT_NAME, null, Money.of(10_000L), createCategory());

    // then
    assertThat(product.getDescription()).isNull();
  }

  @Test
  void 공백_description은_null로_변환한다() {
    // when
    Product product = Product.create(
        PRODUCT_NAME, "   ", Money.of(10_000L), createCategory());

    // then
    assertThat(product.getDescription()).isNull();
  }

  @Test
  void description의_앞뒤_공백을_제거한다() {
    // when
    Product product = Product.create(
        PRODUCT_NAME, "  상품 설명  ", Money.of(10_000L), createCategory());

    // then
    assertThat(product.getDescription()).isEqualTo(DESCRIPTION);
  }

  @Test
  void 가격이_1원이면_Product를_생성한다() {
    // when
    Product product = Product.create(PRODUCT_NAME, DESCRIPTION, Money.of(1L), createCategory());

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(1L));
  }

  @Test
  void 가격이_0원이면_Product를_생성할_수_없다() {
    // when & then
    assertInvalidProductPrice(
        () -> Product.create(PRODUCT_NAME, DESCRIPTION, Money.of(0L), createCategory()));
  }

  @Test
  void null_가격으로_Product를_생성할_수_없다() {
    // when & then
    assertInvalidProductPrice(
        () -> Product.create(PRODUCT_NAME, DESCRIPTION, null, createCategory()));
  }

  @Test
  void null_Category로_Product를_생성할_수_없다() {
    // when & then
    assertInvalidProductCategory(
        () -> Product.create(PRODUCT_NAME, DESCRIPTION, Money.of(10_000L), null));
  }

  @Test
  void 기본_정보를_변경하고_정규화한다() {
    // given
    Product product = createProduct();

    // when
    product.updateBasicInfo("  변경 상품  ", "  변경 설명  ");

    // then
    assertThat(product.getName()).isEqualTo("변경 상품");
    assertThat(product.getDescription()).isEqualTo("변경 설명");
  }

  @Test
  void 기본_정보_변경에_실패하면_기존_상태를_유지한다() {
    // given
    Product product = createProduct();

    // when
    assertInvalidProductName(() -> product.updateBasicInfo("   ", "변경 설명"));

    // then
    assertThat(product.getName()).isEqualTo(PRODUCT_NAME);
    assertThat(product.getDescription()).isEqualTo(DESCRIPTION);
  }

  @Test
  void 가격을_변경한다() {
    // given
    Product product = createProduct();

    // when
    product.changePrice(Money.of(20_000L));

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(20_000L));
  }

  @Test
  void 가격을_0원으로_변경할_수_없고_기존_가격을_유지한다() {
    // given
    Product product = createProduct();

    // when
    assertInvalidProductPrice(() -> product.changePrice(Money.of(0L)));

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
  }

  @Test
  void null_가격으로_변경할_수_없고_기존_가격을_유지한다() {
    // given
    Product product = createProduct();

    // when
    assertInvalidProductPrice(() -> product.changePrice(null));

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
  }

  @Test
  void 판매_상태와_관계없이_Category를_변경한다() {
    // given
    Product product = createProduct();
    product.startSale();
    Category changedCategory = Category.create("생활가전");

    // when
    product.changeCategory(changedCategory);

    // then
    assertThat(product.getCategory()).isSameAs(changedCategory);
  }

  @Test
  void Category를_null로_변경할_수_없고_기존_Category를_유지한다() {
    // given
    Product product = createProduct();
    Category originalCategory = product.getCategory();

    // when
    assertInvalidProductCategory(() -> product.changeCategory(null));

    // then
    assertThat(product.getCategory()).isSameAs(originalCategory);
  }

  @Test
  void DRAFT에서_ON_SALE로_전환한다() {
    Product product = createProduct();

    product.startSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
  }

  @Test
  void DRAFT에서_STOPPED로_전환한다() {
    Product product = createProduct();

    product.stopSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
  }

  @Test
  void ON_SALE에서_STOPPED로_전환한다() {
    Product product = createProduct();
    product.startSale();

    product.stopSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
  }

  @Test
  void STOPPED에서_ON_SALE로_전환한다() {
    Product product = createProduct();
    product.stopSale();

    product.startSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
  }

  @Test
  void ON_SALE에서_startSale을_재호출하면_멱등_성공한다() {
    Product product = createProduct();
    product.startSale();

    product.startSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
  }

  @Test
  void STOPPED에서_stopSale을_재호출하면_멱등_성공한다() {
    Product product = createProduct();
    product.stopSale();

    product.stopSale();

    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
  }

  @Test
  void DRAFT로_복귀시키는_공개_동작을_제공하지_않는다() {
    boolean hasDraftTransitionMethod = Arrays.stream(Product.class.getDeclaredMethods())
        .filter(method -> Modifier.isPublic(method.getModifiers()))
        .map(Method::getName)
        .anyMatch(name -> name.toLowerCase().contains("draft"));

    assertThat(hasDraftTransitionMethod).isFalse();
  }

  @Test
  void ProductStatus에_SOLD_OUT이_없다() {
    assertThat(ProductStatus.values())
        .extracting(Enum::name)
        .doesNotContain("SOLD_OUT");
  }

  private Product createProduct() {
    return Product.create(PRODUCT_NAME, DESCRIPTION, Money.of(10_000L), createCategory());
  }

  private Category createCategory() {
    return Category.create("전자기기");
  }

  private void assertInvalidProductName(Runnable action) {
    assertBusinessException(action, ProductErrorCode.INVALID_PRODUCT_NAME);
  }

  private void assertInvalidProductPrice(Runnable action) {
    assertBusinessException(action, ProductErrorCode.INVALID_PRODUCT_PRICE);
  }

  private void assertInvalidProductCategory(Runnable action) {
    assertBusinessException(action, ProductErrorCode.INVALID_PRODUCT_CATEGORY);
  }

  private void assertBusinessException(Runnable action, ProductErrorCode errorCode) {
    assertThatThrownBy(action::run)
        .isInstanceOf(BusinessException.class)
        .extracting(exception -> ((BusinessException) exception).getErrorCode())
        .isEqualTo(errorCode);
  }
}
