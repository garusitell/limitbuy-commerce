package io.garusitell.limitbuycommercebackend.product.service;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductListItemResult;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.CategorySummaryResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductImageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductListItemResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductQueryService {

  private static final int MAX_PAGE_SIZE = 100;
  private static final int MAX_SEARCH_KEYWORD_LENGTH = 200;
  private static final Sort DEFAULT_SORT = Sort.by(
      Sort.Order.desc("createdAt"),
      Sort.Order.desc("id")
  );

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;

  public ProductSliceResult getProducts(PublicProductListQuery query) {
    Objects.requireNonNull(query, "query must not be null");
    validatePage(query.page(), query.size());
    validateCategoryId(query.categoryId());

    String keyword = normalizeKeyword(query.keyword());
    Pageable pageable = PageRequest.of(query.page(), query.size(), DEFAULT_SORT);
    Slice<Product> products = findPublicProducts(query.categoryId(), keyword, pageable);
    Map<Long, CategorySummaryResult> categoryMap = loadCategoryMap(products.getContent());
    Map<Long, String> imageUrls = loadRepresentativeImageUrls(products.getContent());
    List<ProductListItemResult> items = products.getContent().stream()
        .map(product -> ProductListItemResult.of(
            product, getCategory(categoryMap, product), imageUrls.get(product.getId())))
        .toList();

    return new ProductSliceResult(
        items,
        products.getNumber(),
        products.getSize(),
        products.hasNext()
    );
  }

  public ProductDetailResult getProduct(Long productId) {
    Product product = getPublicProduct(productId);
    CategorySummaryResult category = getCategory(loadCategoryMap(List.of(product)), product);
    return ProductDetailResult.of(product, category, loadImages(productId));
  }

  public AdminProductPageResult getAdminProducts(AdminProductListQuery query) {
    Objects.requireNonNull(query, "query must not be null");
    validatePage(query.page(), query.size());

    Pageable pageable = PageRequest.of(query.page(), query.size(), DEFAULT_SORT);
    Page<Product> products = query.status() == null
        ? productRepository.findAll(pageable)
        : productRepository.findAllByStatus(query.status(), pageable);
    Map<Long, CategorySummaryResult> categoryMap = loadCategoryMap(products.getContent());
    Map<Long, String> imageUrls = loadRepresentativeImageUrls(products.getContent());
    List<AdminProductListItemResult> items = products.getContent().stream()
        .map(product -> AdminProductListItemResult.of(
            product, getCategory(categoryMap, product), imageUrls.get(product.getId())))
        .toList();

    return new AdminProductPageResult(
        items,
        products.getNumber(),
        products.getSize(),
        products.getTotalElements(),
        products.getTotalPages()
    );
  }

  public AdminProductDetailResult getAdminProduct(Long productId) {
    Product product = getAnyProduct(productId);
    CategorySummaryResult category = getCategory(loadCategoryMap(List.of(product)), product);
    return AdminProductDetailResult.of(product, category, loadImages(productId));
  }

  private List<ProductImageResult> loadImages(Long productId) {
    return productRepository.findOrderedImages(productId);
  }

  private Map<Long, String> loadRepresentativeImageUrls(List<Product> products) {
    if (products.isEmpty()) {
      return Map.of();
    }
    List<Long> productIds = products.stream().map(Product::getId).toList();
    return productRepository.findRepresentativeImages(productIds).stream()
        .collect(Collectors.toMap(
            ProductRepository.RepresentativeImage::getProductId,
            ProductRepository.RepresentativeImage::getImageUrl));
  }

  private Slice<Product> findPublicProducts(
      Long categoryId,
      String keyword,
      Pageable pageable
  ) {
    if (categoryId != null && keyword != null) {
      return productRepository.findByStatusAndCategoryIdAndNameContainingIgnoreCase(
          ProductStatus.ON_SALE,
          categoryId,
          keyword,
          pageable
      );
    }
    if (categoryId != null) {
      return productRepository.findByStatusAndCategoryId(
          ProductStatus.ON_SALE,
          categoryId,
          pageable
      );
    }
    if (keyword != null) {
      return productRepository.findByStatusAndNameContainingIgnoreCase(
          ProductStatus.ON_SALE,
          keyword,
          pageable
      );
    }
    return productRepository.findByStatus(ProductStatus.ON_SALE, pageable);
  }

  private Product getPublicProduct(Long productId) {
    if (productId == null) {
      throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
    }
    return productRepository.findByIdAndStatus(productId, ProductStatus.ON_SALE)
        .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
  }

  private Product getAnyProduct(Long productId) {
    if (productId == null) {
      throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
    }
    return productRepository.findById(productId)
        .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
  }

  private Map<Long, CategorySummaryResult> loadCategoryMap(List<Product> products) {
    Set<Long> categoryIds = products.stream()
        .map(Product::getCategoryId)
        .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<Long, CategorySummaryResult> categoryMap = categoryRepository.findAllById(categoryIds)
        .stream()
        .map(CategorySummaryResult::from)
        .collect(Collectors.toMap(CategorySummaryResult::id, Function.identity()));

    if (categoryMap.size() != categoryIds.size()) {
      throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
    }
    return categoryMap;
  }

  private CategorySummaryResult getCategory(
      Map<Long, CategorySummaryResult> categoryMap,
      Product product
  ) {
    CategorySummaryResult category = categoryMap.get(product.getCategoryId());
    if (category == null) {
      throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
    }
    return category;
  }

  private void validatePage(int page, int size) {
    if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT_VALUE);
    }
  }

  private void validateCategoryId(Long categoryId) {
    if (categoryId != null && categoryId <= 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT_VALUE);
    }
  }

  private String normalizeKeyword(String keyword) {
    if (keyword == null) {
      return null;
    }
    String normalizedKeyword = keyword.strip();
    if (normalizedKeyword.isEmpty()) {
      return null;
    }
    if (normalizedKeyword.length() > MAX_SEARCH_KEYWORD_LENGTH) {
      throw new BusinessException(ProductErrorCode.INVALID_PRODUCT_SEARCH_KEYWORD);
    }
    return normalizedKeyword;
  }
}
