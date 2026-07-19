package io.garusitell.limitbuycommercebackend.product.domain;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "products")
@EntityListeners(AuditingEntityListener.class)
public class Product {

  private static final int MAX_NAME_LENGTH = 200;
  private static final int MAX_DESCRIPTION_LENGTH = 10_000;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = MAX_NAME_LENGTH)
  private String name;

  @Column(columnDefinition = "TEXT")
  private String description;

  @Embedded
  @AttributeOverride(name = "amount", column = @Column(name = "price", nullable = false))
  private Money price;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ProductStatus status;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private Category category;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @LastModifiedDate
  @Column(nullable = false)
  private LocalDateTime updatedAt;

  protected Product() {
  }

  private Product(
      String name,
      String description,
      Money price,
      Category category
  ) {
    this.name = normalizeName(name);
    this.description = normalizeDescription(description);
    this.price = validatePrice(price);
    this.category = validateCategory(category);
    this.status = ProductStatus.DRAFT;
  }

  public static Product create(
      String name,
      String description,
      Money price,
      Category category
  ) {
    return new Product(name, description, price, category);
  }

  public void updateBasicInfo(String name, String description) {
    String normalizedName = normalizeName(name);
    String normalizedDescription = normalizeDescription(description);

    this.name = normalizedName;
    this.description = normalizedDescription;
  }

  public void update(String name, String description, Money price, Category category) {
    String normalizedName = normalizeName(name);
    String normalizedDescription = normalizeDescription(description);
    Money validatedPrice = validatePrice(price);
    Category validatedCategory = validateCategory(category);

    this.name = normalizedName;
    this.description = normalizedDescription;
    this.price = validatedPrice;
    this.category = validatedCategory;
  }

  public void changePrice(Money price) {
    Money validatedPrice = validatePrice(price);
    this.price = validatedPrice;
  }

  public void changeCategory(Category category) {
    Category validatedCategory = validateCategory(category);
    this.category = validatedCategory;
  }

  public void startSale() {
    this.status = ProductStatus.ON_SALE;
  }

  public void stopSale() {
    this.status = ProductStatus.STOPPED;
  }

  public Long getId() {
    return id;
  }

  public String getProductNumber() {
    if (id == null) {
      throw new IllegalStateException("Product id must be assigned before creating product number");
    }
    return "PRD-" + id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Money getPrice() {
    return price;
  }

  public ProductStatus getStatus() {
    return status;
  }

  public Category getCategory() {
    return category;
  }

  public Long getCategoryId() {
    return category.getId();
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  private static String normalizeName(String name) {
    if (name == null) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_NAME);
    }

    String normalizedName = name.strip();
    if (normalizedName.isEmpty() || normalizedName.length() > MAX_NAME_LENGTH) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_NAME);
    }

    return normalizedName;
  }

  private static String normalizeDescription(String description) {
    if (description == null) {
      return null;
    }

    String normalizedDescription = description.strip();
    if (normalizedDescription.isEmpty()) {
      return null;
    }
    if (normalizedDescription.length() > MAX_DESCRIPTION_LENGTH) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_DESCRIPTION);
    }
    return normalizedDescription;
  }

  private static Money validatePrice(Money price) {
    if (price == null || price.amount() < 1) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_PRICE);
    }
    return price;
  }

  private static Category validateCategory(Category category) {
    if (category == null) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_CATEGORY);
    }
    return category;
  }
}
