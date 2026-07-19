package io.garusitell.limitbuycommercebackend.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import org.junit.jupiter.api.Test;

class CategoryTest {

  @Test
  void 정상_이름으로_Category를_생성한다() {
    // given
    String name = "전자기기";

    // when
    Category category = Category.create(name);

    // then
    assertThat(category.getName()).isEqualTo(name);
  }

  @Test
  void Category를_생성하면_이름의_앞뒤_공백을_제거한다() {
    // given
    String name = "  전자기기  ";

    // when
    Category category = Category.create(name);

    // then
    assertThat(category.getName()).isEqualTo("전자기기");
  }

  @Test
  void null_이름으로_Category를_생성할_수_없다() {
    // when & then
    assertInvalidCategoryName(() -> Category.create(null));
  }

  @Test
  void 빈_이름으로_Category를_생성할_수_없다() {
    // when & then
    assertInvalidCategoryName(() -> Category.create(""));
  }

  @Test
  void 공백만_있는_이름으로_Category를_생성할_수_없다() {
    // when & then
    assertInvalidCategoryName(() -> Category.create("   "));
  }

  @Test
  void 길이가_100자인_이름으로_Category를_생성한다() {
    // given
    String name = "가".repeat(100);

    // when
    Category category = Category.create(name);

    // then
    assertThat(category.getName()).hasSize(100);
  }

  @Test
  void 길이가_101자인_이름으로_Category를_생성할_수_없다() {
    // given
    String name = "가".repeat(101);

    // when & then
    assertInvalidCategoryName(() -> Category.create(name));
  }

  @Test
  void Category_이름을_변경한다() {
    // given
    Category category = Category.create("전자기기");

    // when
    category.rename("생활가전");

    // then
    assertThat(category.getName()).isEqualTo("생활가전");
  }

  @Test
  void Category_이름을_변경하면_앞뒤_공백을_제거한다() {
    // given
    Category category = Category.create("전자기기");

    // when
    category.rename("  생활가전  ");

    // then
    assertThat(category.getName()).isEqualTo("생활가전");
  }

  @Test
  void 유효하지_않은_이름으로_Category_이름을_변경할_수_없다() {
    // given
    Category category = Category.create("전자기기");

    // when & then
    assertInvalidCategoryName(() -> category.rename("   "));
  }

  @Test
  void Category_이름_변경에_실패하면_기존_이름을_유지한다() {
    // given
    Category category = Category.create("전자기기");

    // when
    assertInvalidCategoryName(() -> category.rename("가".repeat(101)));

    // then
    assertThat(category.getName()).isEqualTo("전자기기");
  }

  private void assertInvalidCategoryName(Runnable action) {
    assertThatThrownBy(action::run)
        .isInstanceOf(BusinessException.class)
        .extracting(exception -> ((BusinessException) exception).getErrorCode())
        .isEqualTo(CategoryErrorCode.INVALID_CATEGORY_NAME);
  }
}
