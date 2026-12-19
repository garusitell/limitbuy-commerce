package io.garusitell.limitbuycommercebackend.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductImageTest {

  private final Product product = Product.create(
      "상품", "설명", Money.of(10_000L), Category.create("전자기기"));

  @ParameterizedTest
  @ValueSource(strings = {
      "http://example.com/a.jpg",
      "https://example.com/a.jpg",
      "HTTPS://example.com:8443/path/to/image.png?size=lg#top"
  })
  void 유효한_HTTP_HTTPS_URL과_0이상_순서로_생성한다(String url) {
    ProductImage image = new ProductImage(product, url, 0);

    assertThat(image.getProduct()).isSameAs(product);
    assertThat(image.getImageUrl()).isEqualTo(url);
    assertThat(image.getDisplayOrder()).isZero();
  }

  @Test
  void URL_길이_2048은_허용하고_2049는_거부한다() {
    String prefix = "https://example.com/";
    String maxLengthUrl = prefix + "a".repeat(2048 - prefix.length());
    String tooLongUrl = maxLengthUrl + "a";

    ProductImage image = new ProductImage(product, maxLengthUrl, 1);
    assertThat(image.getImageUrl()).hasSize(2048);

    assertThatThrownBy(() -> new ProductImage(product, tooLongUrl, 1))
        .isInstanceOf(BusinessException.class)
        .extracting(ex -> ((BusinessException) ex).getErrorCode())
        .isEqualTo(ProductErrorCode.INVALID_PRODUCT_IMAGE_URL);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {
      "   ",
      "ftp://example.com/a.jpg",
      "javascript:alert(1)",
      "file:///etc/passwd",
      "/relative/path.jpg",
      "https:///missing-host.jpg",
      "https://user:pass@example.com/a.jpg",
      "https://exa mple.com/a.jpg"
  })
  void 잘못된_URL은_INVALID_PRODUCT_IMAGE_URL이다(String invalidUrl) {
    assertThatThrownBy(() -> new ProductImage(product, invalidUrl, 0))
        .isInstanceOf(BusinessException.class)
        .extracting(ex -> ((BusinessException) ex).getErrorCode())
        .isEqualTo(ProductErrorCode.INVALID_PRODUCT_IMAGE_URL);
  }

  @Test
  void 음수_표시_순서_생성과_변경은_거부하고_기존_순서를_유지한다() {
    assertThatThrownBy(() -> new ProductImage(product, "https://example.com/a.jpg", -1))
        .isInstanceOf(BusinessException.class)
        .extracting(ex -> ((BusinessException) ex).getErrorCode())
        .isEqualTo(ProductErrorCode.INVALID_IMAGE_DISPLAY_ORDER);

    ProductImage image = new ProductImage(product, "https://example.com/a.jpg", 2);
    assertThatThrownBy(() -> image.changeDisplayOrder(-1))
        .isInstanceOf(BusinessException.class)
        .extracting(ex -> ((BusinessException) ex).getErrorCode())
        .isEqualTo(ProductErrorCode.INVALID_IMAGE_DISPLAY_ORDER);
    assertThat(image.getDisplayOrder()).isEqualTo(2);
  }
}
