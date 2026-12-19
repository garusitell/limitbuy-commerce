package io.garusitell.limitbuycommercebackend.product.service;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductImageCreateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductImageOrderItem;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductImageResult;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductImage;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.ProductImageRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductImageApplicationService {

  private final ProductRepository productRepository;
  private final ProductImageRepository imageRepository;

  public ProductImageResult create(Long productId, ProductImageCreateCommand command) {
    Product product = lockProduct(productId);
    ProductImage image = new ProductImage(product, command.imageUrl(), command.displayOrder());
    if (imageRepository.existsByProductIdAndDisplayOrder(productId, image.getDisplayOrder())) {
      throw new BusinessException(ProductErrorCode.DUPLICATE_IMAGE_DISPLAY_ORDER);
    }
    return ProductImageResult.from(imageRepository.save(image));
  }

  public void delete(Long productId, Long imageId) {
    lockProduct(productId);
    ProductImage image = imageRepository.findByProductIdAndId(productId, imageId)
        .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_IMAGE_NOT_FOUND));
    imageRepository.delete(image);
  }

  public void changeOrder(Long productId, List<ProductImageOrderItem> items) {
    lockProduct(productId);
    List<ProductImage> images = imageRepository.findAllByProductIdOrderByDisplayOrder(productId);
    Map<Long, Integer> targetOrders = validateOrder(images, items);
    List<ProductImage> changedImages = images.stream()
        .filter(image -> image.getDisplayOrder() != targetOrders.get(image.getId()))
        .toList();
    if (changedImages.isEmpty()) {
      return;
    }

    // Move changed rows out of both order sets before flushing the final permutation.
    Set<Integer> reserved = new HashSet<>(targetOrders.values());
    images.forEach(image -> reserved.add(image.getDisplayOrder()));
    long temporaryOrder = 0;
    for (ProductImage image : changedImages) {
      while (temporaryOrder <= Integer.MAX_VALUE && reserved.contains((int) temporaryOrder)) {
        temporaryOrder++;
      }
      if (temporaryOrder > Integer.MAX_VALUE) {
        throw new BusinessException(ProductErrorCode.INVALID_IMAGE_ORDER_REQUEST);
      }
      image.changeDisplayOrder((int) temporaryOrder++);
    }
    imageRepository.flush();
    changedImages.forEach(image -> image.changeDisplayOrder(targetOrders.get(image.getId())));
  }

  private Map<Long, Integer> validateOrder(
      List<ProductImage> images, List<ProductImageOrderItem> items
  ) {
    Set<Long> ownedIds = new HashSet<>();
    images.forEach(image -> ownedIds.add(image.getId()));
    Map<Long, Integer> orders = new HashMap<>();
    Set<Integer> usedOrders = new HashSet<>();
    for (ProductImageOrderItem item : items) {
      if (!ownedIds.contains(item.imageId())) {
        throw new BusinessException(ProductErrorCode.IMAGE_NOT_BELONG_TO_PRODUCT);
      }
      if (orders.putIfAbsent(item.imageId(), item.displayOrder()) != null) {
        throw new BusinessException(ProductErrorCode.INVALID_IMAGE_ORDER_REQUEST);
      }
      if (item.displayOrder() < 0) {
        throw new BusinessException(ProductErrorCode.INVALID_IMAGE_DISPLAY_ORDER);
      }
      if (!usedOrders.add(item.displayOrder())) {
        throw new BusinessException(ProductErrorCode.DUPLICATE_IMAGE_DISPLAY_ORDER);
      }
    }
    if (orders.size() != images.size()) {
      throw new BusinessException(ProductErrorCode.INVALID_IMAGE_ORDER_REQUEST);
    }
    return orders;
  }

  private Product lockProduct(Long productId) {
    return productRepository.findByIdForImageUpdate(productId)
        .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
  }
}
