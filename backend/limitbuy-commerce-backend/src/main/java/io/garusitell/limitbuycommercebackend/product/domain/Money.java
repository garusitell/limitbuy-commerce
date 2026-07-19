package io.garusitell.limitbuycommercebackend.product.domain;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import jakarta.persistence.Embeddable;
import java.util.Objects;

@Embeddable
public class Money {

  private long amount;

  protected Money() {
  }

  private Money(long amount) {
    validateAmount(amount);
    this.amount = amount;
  }

  public static Money of(long amount) {
    return new Money(amount);
  }

  public long amount() {
    return amount;
  }

  private static void validateAmount(long amount) {
    if (amount < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT_VALUE);
    }
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (!(object instanceof Money money)) {
      return false;
    }
    return amount == money.amount;
  }

  @Override
  public int hashCode() {
    return Objects.hash(amount);
  }
}
