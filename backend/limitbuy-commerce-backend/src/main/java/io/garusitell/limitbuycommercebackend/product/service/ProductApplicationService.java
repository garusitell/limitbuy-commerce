package io.garusitell.limitbuycommercebackend.product.service;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductChangeCategoryCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductChangePriceCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductCreateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateBasicInfoCommand;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductApplicationService {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;

  @Transactional
  public ProductCreateResult createProduct(ProductCreateCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Category category = getCategory(command.categoryId());
    Money price = Money.of(command.price());
    Product product = Product.create(command.name(), command.description(), price, category);
    Product savedProduct = productRepository.save(product);

    return ProductCreateResult.from(savedProduct);
  }

  @Transactional
  public void updateBasicInfo(Long productId, ProductUpdateBasicInfoCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Product product = getProduct(productId);
    product.updateBasicInfo(command.name(), command.description());
  }

  @Transactional
  public void changePrice(Long productId, ProductChangePriceCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Product product = getProduct(productId);
    Money price = Money.of(command.price());
    product.changePrice(price);
  }

  @Transactional
  public void changeCategory(Long productId, ProductChangeCategoryCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Product product = getProduct(productId);
    Category category = getCategory(command.categoryId());
    product.changeCategory(category);
  }

  @Transactional
  public void updateProduct(Long productId, ProductUpdateCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Product product = getProduct(productId);
    Category category = getCategory(command.categoryId());
    Money price = Money.of(command.price());
    product.update(command.name(), command.description(), price, category);
  }

  @Transactional
  public void changeSales(Long productId, ProductSalesCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    Objects.requireNonNull(command.action(), "command action must not be null");
    Product product = getProduct(productId);

    switch (command.action()) {
      case START -> product.startSale();
      case STOP -> product.stopSale();
    }
  }

  @Transactional
  public void startSale(Long productId) {
    Product product = getProduct(productId);
    product.startSale();
  }

  @Transactional
  public void stopSale(Long productId) {
    Product product = getProduct(productId);
    product.stopSale();
  }

  private Product getProduct(Long productId) {
    if (productId == null) {
      throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
    }
    return productRepository.findById(productId)
        .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
  }

  private Category getCategory(Long categoryId) {
    if (categoryId == null) {
      throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
    }
    return categoryRepository.findById(categoryId)
        .orElseThrow(() -> new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND));
  }
}
