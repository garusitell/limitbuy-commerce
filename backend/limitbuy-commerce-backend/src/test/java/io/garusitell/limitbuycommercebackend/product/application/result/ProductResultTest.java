package io.garusitell.limitbuycommercebackend.product.application.result;

import static org.assertj.core.api.Assertions.assertThat;

import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class ProductResultTest {

  @Test
  void 모든_Product_Result는_도메인의_동일한_상품번호를_사용한다() {
    Category category = Category.create("전자기기");
    setField(category, "id", 1L);
    Product product = Product.create("상품", "설명", Money.of(10_000L), category);
    setField(product, "id", 10L);
    CategorySummaryResult categorySummary = CategorySummaryResult.from(category);

    assertThat(ProductCreateResult.from(product).productNumber())
        .isEqualTo(product.getProductNumber());
    assertThat(ProductListItemResult.of(product, categorySummary).productNumber())
        .isEqualTo(product.getProductNumber());
    assertThat(ProductDetailResult.of(product, categorySummary).productNumber())
        .isEqualTo(product.getProductNumber());
    assertThat(AdminProductListItemResult.of(product, categorySummary).productNumber())
        .isEqualTo(product.getProductNumber());
    assertThat(AdminProductDetailResult.of(product, categorySummary).productNumber())
        .isEqualTo(product.getProductNumber());
  }

  private void setField(Object target, String fieldName, Object value) {
    try {
      Field field = target.getClass().getDeclaredField(fieldName);
      field.setAccessible(true);
      field.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError("테스트 fixture 설정 실패", exception);
    }
  }
}
