package io.garusitell.limitbuycommercebackend.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import org.junit.jupiter.api.Test;

class MoneyTest {

  @Test
  void 영원을_생성할_수_있다() {
    // given
    long amount = 0L;

    // when
    Money money = Money.of(amount);

    // then
    assertThat(money.amount()).isZero();
  }

  @Test
  void 양수_금액을_생성할_수_있다() {
    // given
    long amount = 10_000L;

    // when
    Money money = Money.of(amount);

    // then
    assertThat(money.amount()).isEqualTo(amount);
  }

  @Test
  void 음수_금액은_생성할_수_없다() {
    // given
    long amount = -1L;

    // when & then
    assertThatThrownBy(() -> Money.of(amount))
        .isInstanceOf(BusinessException.class)
        .hasMessage(CommonErrorCode.INVALID_INPUT_VALUE.getMessage());
  }

  @Test
  void 금액이_같으면_동등하다() {
    // given
    Money first = Money.of(10_000L);
    Money second = Money.of(10_000L);

    // when & then
    assertThat(first).isEqualTo(second);
    assertThat(first).hasSameHashCodeAs(second);
  }

  @Test
  void 금액이_다르면_동등하지_않다() {
    // given
    Money first = Money.of(10_000L);
    Money second = Money.of(20_000L);

    // when & then
    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void long_금액을_반환한다() {
    // given
    Money money = Money.of(10_000L);

    // when
    long amount = money.amount();

    // then
    assertThat(amount).isEqualTo(10_000L);
  }
}
