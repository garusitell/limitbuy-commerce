package io.garusitell.limitbuycommercebackend.product.domain;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "categories")
@EntityListeners(AuditingEntityListener.class)
public class Category {

  private static final int MAX_NAME_LENGTH = 100;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = MAX_NAME_LENGTH)
  private String name;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @LastModifiedDate
  @Column(nullable = false)
  private LocalDateTime updatedAt;

  protected Category() {
  }

  private Category(String name) {
    this.name = normalizeName(name);
  }

  public static Category create(String name) {
    return new Category(name);
  }

  public void rename(String name) {
    this.name = normalizeName(name);
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  private static String normalizeName(String name) {
    if (name == null) {
      throw new BusinessException(CategoryErrorCode.INVALID_CATEGORY_NAME);
    }

    String normalizedName = name.strip();
    if (normalizedName.isEmpty() || normalizedName.length() > MAX_NAME_LENGTH) {
      throw new BusinessException(CategoryErrorCode.INVALID_CATEGORY_NAME);
    }

    return normalizedName;
  }
}
