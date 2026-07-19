package io.garusitell.limitbuycommercebackend.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import io.garusitell.limitbuycommercebackend.global.exception.ErrorCode;
import io.garusitell.limitbuycommercebackend.product.application.command.AdminProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.command.PublicProductListQuery;
import io.garusitell.limitbuycommercebackend.product.application.result.AdminProductPageResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductDetailResult;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductSliceResult;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class ProductQueryServiceTest {

  @Mock
  private ProductRepository productRepository;

  @Mock
  private CategoryRepository categoryRepository;

  @InjectMocks
  private ProductQueryService productQueryService;

  @Test
  void 공개_목록은_ON_SALE과_필터_4조합에_맞는_파생_쿼리를_사용한다() {
    when(productRepository.findByStatus(eq(ProductStatus.ON_SALE), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));
    productQueryService.getProducts(new PublicProductListQuery(null, null, 0, 20));
    verify(productRepository).findByStatus(eq(ProductStatus.ON_SALE), any(Pageable.class));

    reset(productRepository);
    when(productRepository.findByStatusAndCategoryId(
        eq(ProductStatus.ON_SALE), eq(1L), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));
    productQueryService.getProducts(new PublicProductListQuery(1L, null, 0, 20));
    verify(productRepository).findByStatusAndCategoryId(
        eq(ProductStatus.ON_SALE), eq(1L), any(Pageable.class));

    reset(productRepository);
    when(productRepository.findByStatusAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq("검색어"), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));
    productQueryService.getProducts(new PublicProductListQuery(null, "  검색어  ", 0, 20));
    verify(productRepository).findByStatusAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq("검색어"), any(Pageable.class));

    reset(productRepository);
    when(productRepository.findByStatusAndCategoryIdAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq(1L), eq("검색어"), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));
    productQueryService.getProducts(new PublicProductListQuery(1L, "검색어", 0, 20));
    verify(productRepository).findByStatusAndCategoryIdAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq(1L), eq("검색어"), any(Pageable.class));
  }

  @Test
  void null과_공백_keyword는_필터를_적용하지_않는다() {
    when(productRepository.findByStatus(any(), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));

    productQueryService.getProducts(new PublicProductListQuery(null, null, 0, 20));
    productQueryService.getProducts(new PublicProductListQuery(null, "   ", 0, 20));

    verify(productRepository, times(2))
        .findByStatus(eq(ProductStatus.ON_SALE), any(Pageable.class));
  }

  @Test
  void strip_후_길이_200인_keyword를_정규화해_Repository에_전달한다() {
    String keyword = "가".repeat(200);
    when(productRepository.findByStatusAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq(keyword), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));

    productQueryService.getProducts(
        new PublicProductListQuery(null, "  " + keyword + "  ", 0, 20));

    verify(productRepository).findByStatusAndNameContainingIgnoreCase(
        eq(ProductStatus.ON_SALE), eq(keyword), any(Pageable.class));
  }

  @Test
  void strip_후_길이_201인_keyword는_400이고_Repository를_호출하지_않는다() {
    assertBusinessException(
        () -> productQueryService.getProducts(
            new PublicProductListQuery(null, "  " + "가".repeat(201) + "  ", 0, 20)),
        ProductErrorCode.INVALID_PRODUCT_SEARCH_KEYWORD);

    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void 공개_목록은_createdAt_DESC와_id_DESC로_정렬한다() {
    ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
    when(productRepository.findByStatus(any(), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));

    productQueryService.getProducts(new PublicProductListQuery(null, null, 2, 20));

    verify(productRepository).findByStatus(
        eq(ProductStatus.ON_SALE), captor.capture());
    Pageable pageable = captor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(2);
    assertThat(pageable.getPageSize()).isEqualTo(20);
    assertThat(pageable.getSort().getOrderFor("createdAt").getDirection())
        .isEqualTo(Sort.Direction.DESC);
    assertThat(pageable.getSort().getOrderFor("id").getDirection())
        .isEqualTo(Sort.Direction.DESC);
  }

  @Test
  void 페이지_크기_1과_100은_허용한다() {
    when(productRepository.findByStatus(any(), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of()));

    productQueryService.getProducts(new PublicProductListQuery(null, null, 0, 1));
    productQueryService.getProducts(new PublicProductListQuery(null, null, 0, 100));

    verify(productRepository, times(2))
        .findByStatus(eq(ProductStatus.ON_SALE), any(Pageable.class));
  }

  @Test
  void 잘못된_페이지와_Category_ID는_Repository_호출_전에_400이다() {
    List<PublicProductListQuery> invalidQueries = List.of(
        new PublicProductListQuery(null, null, -1, 20),
        new PublicProductListQuery(null, null, 0, 0),
        new PublicProductListQuery(null, null, 0, 101),
        new PublicProductListQuery(0L, null, 0, 20),
        new PublicProductListQuery(-1L, null, 0, 20)
    );

    invalidQueries.forEach(query -> assertBusinessException(
        () -> productQueryService.getProducts(query), CommonErrorCode.INVALID_INPUT_VALUE));

    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void 공개_상세는_ON_SALE만_조회하고_없거나_비공개면_404다() {
    when(productRepository.findByIdAndStatus(10L, ProductStatus.ON_SALE))
        .thenReturn(Optional.empty());

    assertBusinessException(
        () -> productQueryService.getProduct(10L), ProductErrorCode.PRODUCT_NOT_FOUND);
    assertBusinessException(
        () -> productQueryService.getProduct(null), ProductErrorCode.PRODUCT_NOT_FOUND);

    verify(productRepository).findByIdAndStatus(10L, ProductStatus.ON_SALE);
    verifyNoInteractions(categoryRepository);
  }

  @Test
  void 공개_상세는_이미지가_없으면_대표_URL_null과_빈_목록을_반환한다() {
    Category category = category(1L, "전자기기");
    Product product = product(10L, "상품", category, ProductStatus.ON_SALE);
    when(productRepository.findByIdAndStatus(10L, ProductStatus.ON_SALE))
        .thenReturn(Optional.of(product));
    when(categoryRepository.findAllById(anyCollection())).thenReturn(List.of(category));

    ProductDetailResult result = productQueryService.getProduct(10L);

    assertThat(result.productNumber()).isEqualTo("PRD-10");
    assertThat(result.category().name()).isEqualTo("전자기기");
    assertThat(result.representativeImageUrl()).isNull();
    assertThat(result.images()).isEmpty();
  }

  @Test
  void Category_ID를_중복_제거해_한번만_일괄_조회하고_Map으로_조립한다() {
    Product first = mockProduct(10L, 1L, "첫 상품");
    Product second = mockProduct(11L, 1L, "둘째 상품");
    Product third = mockProduct(12L, 2L, "셋째 상품");
    Category electronics = category(1L, "전자기기");
    Category food = category(2L, "식품");
    when(productRepository.findByStatus(any(), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of(first, second, third)));
    when(categoryRepository.findAllById(anyCollection()))
        .thenReturn(List.of(food, electronics));

    ProductSliceResult result = productQueryService.getProducts(
        new PublicProductListQuery(null, null, 0, 20));

    ArgumentCaptor<Iterable<Long>> ids = iterableCaptor();
    verify(categoryRepository).findAllById(ids.capture());
    assertThat(ids.getValue()).containsExactly(1L, 2L);
    assertThat(result.items()).extracting(item -> item.category().name())
        .containsExactly("전자기기", "전자기기", "식품");
    verify(first, never()).getCategory();
    verify(second, never()).getCategory();
    verify(third, never()).getCategory();
  }

  @Test
  void 일괄_조회한_Category가_누락되면_404다() {
    Product first = mock(Product.class);
    Product second = mock(Product.class);
    when(first.getCategoryId()).thenReturn(1L);
    when(second.getCategoryId()).thenReturn(2L);
    when(productRepository.findByStatus(any(), any(Pageable.class)))
        .thenReturn(new SliceImpl<>(List.of(first, second)));
    when(categoryRepository.findAllById(anyCollection()))
        .thenReturn(List.of(category(1L, "전자기기")));

    assertBusinessException(
        () -> productQueryService.getProducts(
            new PublicProductListQuery(null, null, 0, 20)),
        CategoryErrorCode.CATEGORY_NOT_FOUND);
  }

  @Test
  void 관리자_목록은_status가_없으면_findAll_있으면_findAllByStatus를_사용한다() {
    when(productRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
    AdminProductPageResult all = productQueryService.getAdminProducts(
        new AdminProductListQuery(null, 0, 20));
    assertThat(all.totalElements()).isZero();
    verify(productRepository).findAll(any(Pageable.class));

    reset(productRepository);
    when(productRepository.findAllByStatus(eq(ProductStatus.DRAFT), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of()));
    productQueryService.getAdminProducts(new AdminProductListQuery(ProductStatus.DRAFT, 0, 20));
    verify(productRepository).findAllByStatus(eq(ProductStatus.DRAFT), any(Pageable.class));
  }

  @SuppressWarnings("unchecked")
  private ArgumentCaptor<Iterable<Long>> iterableCaptor() {
    return ArgumentCaptor.forClass(Iterable.class);
  }

  private Product mockProduct(Long id, Long categoryId, String name) {
    Product product = mock(Product.class);
    when(product.getId()).thenReturn(id);
    when(product.getCategoryId()).thenReturn(categoryId);
    when(product.getName()).thenReturn(name);
    when(product.getPrice()).thenReturn(Money.of(10_000L));
    return product;
  }

  private Product product(Long id, String name, Category category, ProductStatus status) {
    Product product = Product.create(name, "설명", Money.of(10_000L), category);
    setField(product, "id", id);
    setField(product, "status", status);
    return product;
  }

  private Category category(Long id, String name) {
    Category category = Category.create(name);
    setField(category, "id", id);
    return category;
  }

  private void setField(Object target, String fieldName, Object value) {
    try {
      Field field = target.getClass().getDeclaredField(fieldName);
      field.setAccessible(true);
      field.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError("테스트 fixture 설정 실패", exception);
    }
  }

  private void assertBusinessException(Runnable action, ErrorCode errorCode) {
    assertThatThrownBy(action::run)
        .isInstanceOf(BusinessException.class)
        .extracting(exception -> ((BusinessException) exception).getErrorCode())
        .isEqualTo(errorCode);
  }
}
