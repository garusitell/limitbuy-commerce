package io.garusitell.limitbuycommercebackend.product.domain;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.net.URI;
import java.time.LocalDateTime;
import lombok.Getter;
import org.hibernate.annotations.Check;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Getter
@Table(name = "product_images", uniqueConstraints =
    @UniqueConstraint(name = "uk_product_images_display_order",
        columnNames = {"product_id", "display_order"}))
@Check(constraints = "display_order >= 0")
@EntityListeners(AuditingEntityListener.class)
public class ProductImage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false, updatable = false)
  private Product product;

  @Column(nullable = false, length = 2048, updatable = false)
  private String imageUrl;

  @Column(nullable = false)
  private int displayOrder;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  protected ProductImage() {
  }

  public ProductImage(Product product, String imageUrl, int displayOrder) {
    this.product = product;
    this.imageUrl = validateUrl(imageUrl);
    changeDisplayOrder(displayOrder);
  }

  public void changeDisplayOrder(int displayOrder) {
    if (displayOrder < 0) {
      throw new BusinessException(ProductErrorCode.INVALID_IMAGE_DISPLAY_ORDER);
    }
    this.displayOrder = displayOrder;
  }

  private static String validateUrl(String value) {
    if (value != null && value.length() <= 2048) {
      try {
        URI uri = URI.create(value);
        if (("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
            && uri.getHost() != null && uri.getRawUserInfo() == null) {
          return value;
        }
      } catch (IllegalArgumentException ignored) {
        // Invalid URI syntax is reported as a product image validation error.
      }
    }
    throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_IMAGE_URL);
  }
}
