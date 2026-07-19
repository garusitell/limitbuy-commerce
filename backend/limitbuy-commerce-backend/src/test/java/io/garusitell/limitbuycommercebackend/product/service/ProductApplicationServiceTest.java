package io.garusitell.limitbuycommercebackend.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import io.garusitell.limitbuycommercebackend.global.exception.ErrorCode;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductChangeCategoryCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductChangePriceCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductCreateCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesAction;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductSalesCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateBasicInfoCommand;
import io.garusitell.limitbuycommercebackend.product.application.command.ProductUpdateCommand;
import io.garusitell.limitbuycommercebackend.product.application.result.ProductCreateResult;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.domain.Money;
import io.garusitell.limitbuycommercebackend.product.domain.Product;
import io.garusitell.limitbuycommercebackend.product.domain.ProductStatus;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import io.garusitell.limitbuycommercebackend.product.exception.ProductErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import io.garusitell.limitbuycommercebackend.product.repository.ProductRepository;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Optional;
import jakarta.persistence.Version;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.JpaRepository;

@ExtendWith(MockitoExtension.class)
class ProductApplicationServiceTest {

  private static final Long PRODUCT_ID = 10L;
  private static final Long CATEGORY_ID = 20L;

  @Mock
  private ProductRepository productRepository;

  @Mock
  private CategoryRepository categoryRepository;

  @InjectMocks
  private ProductApplicationService productApplicationService;

  @Test
  void Product를_등록하고_ID_기반_상품번호와_DRAFT_상태를_반환한다() {
    // given
    Category category = Category.create("전자기기");
    ProductCreateCommand command = new ProductCreateCommand(
        "  한정 상품  ", "  상품 설명  ", 10_000L, CATEGORY_ID);
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category));
    when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
      Product product = invocation.getArgument(0);
      setProductId(product, PRODUCT_ID);
      return product;
    });

    // when
    ProductCreateResult result = productApplicationService.createProduct(command);

    // then
    ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
    verify(categoryRepository).findById(CATEGORY_ID);
    verify(productRepository).save(captor.capture());
    Product savedProduct = captor.getValue();
    assertThat(savedProduct.getName()).isEqualTo("한정 상품");
    assertThat(savedProduct.getDescription()).isEqualTo("상품 설명");
    assertThat(savedProduct.getPrice()).isEqualTo(Money.of(10_000L));
    assertThat(savedProduct.getCategory()).isSameAs(category);
    assertThat(savedProduct.getStatus()).isEqualTo(ProductStatus.DRAFT);
    assertThat(result).isEqualTo(new ProductCreateResult(PRODUCT_ID, "PRD-10", ProductStatus.DRAFT));
  }

  @Test
  void ProductCreateCommand에_수동_productCode를_받지_않는다() {
    // when
    String[] componentNames = Arrays.stream(ProductCreateCommand.class.getRecordComponents())
        .map(RecordComponent::getName)
        .toArray(String[]::new);

    // then
    assertThat(componentNames).containsExactly("name", "description", "price", "categoryId");
  }

  @Test
  void null_ProductCreateCommand는_Repository_호출_전에_거부한다() {
    // when & then
    assertNullCommand(() -> productApplicationService.createProduct(null));
    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_ProductUpdateBasicInfoCommand는_Repository_호출_전에_거부한다() {
    // when & then
    assertNullCommand(() -> productApplicationService.updateBasicInfo(PRODUCT_ID, null));
    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_ProductChangePriceCommand는_Repository_호출_전에_거부한다() {
    // when & then
    assertNullCommand(() -> productApplicationService.changePrice(PRODUCT_ID, null));
    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_ProductChangeCategoryCommand는_Repository_호출_전에_거부한다() {
    // when & then
    assertNullCommand(() -> productApplicationService.changeCategory(PRODUCT_ID, null));
    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_ProductUpdateCommand는_Repository_호출_전에_거부한다() {
    assertNullCommand(() -> productApplicationService.updateProduct(PRODUCT_ID, null));

    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_ProductSalesCommand와_null_action은_Repository_호출_전에_거부한다() {
    assertNullCommand(() -> productApplicationService.changeSales(PRODUCT_ID, null));
    assertThatThrownBy(() -> productApplicationService.changeSales(
        PRODUCT_ID, new ProductSalesCommand(null)))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("command action must not be null");

    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void null_Category_ID로_Product를_등록하면_404다() {
    // given
    ProductCreateCommand command = new ProductCreateCommand("상품", null, 1L, null);

    // when & then
    assertBusinessException(
        () -> productApplicationService.createProduct(command),
        CategoryErrorCode.CATEGORY_NOT_FOUND);
    verifyNoInteractions(categoryRepository, productRepository);
  }

  @Test
  void 존재하지_않는_Category로_Product를_등록하면_404다() {
    // given
    ProductCreateCommand command = new ProductCreateCommand("상품", null, 1L, CATEGORY_ID);
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.empty());

    // when & then
    assertBusinessException(
        () -> productApplicationService.createProduct(command),
        CategoryErrorCode.CATEGORY_NOT_FOUND);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 가격이_0원이면_Product를_등록하지_않는다() {
    // given
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(createCategory()));
    ProductCreateCommand command = new ProductCreateCommand("상품", null, 0L, CATEGORY_ID);

    // when & then
    assertBusinessException(
        () -> productApplicationService.createProduct(command),
        ProductErrorCode.INVALID_PRODUCT_PRICE);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 음수_가격이면_Money_규칙으로_Product를_등록하지_않는다() {
    // given
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(createCategory()));
    ProductCreateCommand command = new ProductCreateCommand("상품", null, -1L, CATEGORY_ID);

    // when & then
    assertBusinessException(
        () -> productApplicationService.createProduct(command),
        CommonErrorCode.INVALID_INPUT_VALUE);
    verify(productRepository, never()).save(any());
  }

  @Test
  void Product_등록_description은_null과_공백을_null로_정규화한다() {
    Category category = createCategory();
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category));
    when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
      Product product = invocation.getArgument(0);
      setProductId(product, PRODUCT_ID);
      return product;
    });

    productApplicationService.createProduct(
        new ProductCreateCommand("상품", null, 1L, CATEGORY_ID));
    productApplicationService.createProduct(
        new ProductCreateCommand("상품", "   ", 1L, CATEGORY_ID));

    ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
    verify(productRepository, org.mockito.Mockito.times(2)).save(captor.capture());
    assertThat(captor.getAllValues()).extracting(Product::getDescription)
        .containsExactly(null, null);
  }

  @Test
  void Product_등록_description은_strip_후_10000자까지_허용한다() {
    Category category = createCategory();
    String description = "설".repeat(10_000);
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category));
    when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
      Product product = invocation.getArgument(0);
      setProductId(product, PRODUCT_ID);
      return product;
    });

    productApplicationService.createProduct(
        new ProductCreateCommand("상품", "  " + description + "  ", 1L, CATEGORY_ID));

    ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
    verify(productRepository).save(captor.capture());
    assertThat(captor.getValue().getDescription()).isEqualTo(description);
  }

  @Test
  void Product_등록_description이_strip_후_10001자면_실패한다() {
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(createCategory()));

    assertBusinessException(
        () -> productApplicationService.createProduct(
            new ProductCreateCommand("상품", "  " + "설".repeat(10_001) + "  ", 1L, CATEGORY_ID)),
        ProductErrorCode.INVALID_PRODUCT_DESCRIPTION);

    verify(productRepository, never()).save(any());
  }

  @Test
  void 기본_정보를_변경하고_save를_재호출하지_않는다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    productApplicationService.updateBasicInfo(
        PRODUCT_ID, new ProductUpdateBasicInfoCommand("  변경 상품  ", "  변경 설명  "));

    // then
    assertThat(product.getName()).isEqualTo("변경 상품");
    assertThat(product.getDescription()).isEqualTo("변경 설명");
    verify(productRepository, never()).save(any());
  }

  @Test
  void 기본_정보_변경에_실패하면_Product_상태를_유지한다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    assertBusinessException(
        () -> productApplicationService.updateBasicInfo(
            PRODUCT_ID, new ProductUpdateBasicInfoCommand("   ", "변경 설명")),
        ProductErrorCode.INVALID_PRODUCT_NAME);

    // then
    assertThat(product.getName()).isEqualTo("한정 상품");
    assertThat(product.getDescription()).isEqualTo("상품 설명");
    verify(productRepository, never()).save(any());
  }

  @Test
  void 가격을_변경하고_save를_재호출하지_않는다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    productApplicationService.changePrice(PRODUCT_ID, new ProductChangePriceCommand(20_000L));

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(20_000L));
    verify(productRepository, never()).save(any());
  }

  @Test
  void 가격을_0원으로_변경하면_실패하고_기존_가격을_유지한다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    assertBusinessException(
        () -> productApplicationService.changePrice(PRODUCT_ID, new ProductChangePriceCommand(0L)),
        ProductErrorCode.INVALID_PRODUCT_PRICE);

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
    verify(productRepository, never()).save(any());
  }

  @Test
  void 음수_가격으로_변경하면_Money_규칙으로_실패하고_기존_가격을_유지한다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    assertBusinessException(
        () -> productApplicationService.changePrice(PRODUCT_ID, new ProductChangePriceCommand(-1L)),
        CommonErrorCode.INVALID_INPUT_VALUE);

    // then
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
    verify(productRepository, never()).save(any());
  }

  @Test
  void Category를_변경하고_save를_재호출하지_않는다() {
    // given
    Product product = createProduct();
    product.startSale();
    Category changedCategory = Category.create("생활가전");
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(changedCategory));

    // when
    productApplicationService.changeCategory(
        PRODUCT_ID, new ProductChangeCategoryCommand(CATEGORY_ID));

    // then
    assertThat(product.getCategory()).isSameAs(changedCategory);
    verify(productRepository, never()).save(any());
  }

  @Test
  void Product_전체_정보를_변경하고_dirty_checking을_사용한다() {
    Product product = createProduct();
    Category changedCategory = Category.create("생활가전");
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(changedCategory));

    productApplicationService.updateProduct(
        PRODUCT_ID,
        new ProductUpdateCommand("  변경 상품  ", "   ", 20_000L, CATEGORY_ID));

    assertThat(product.getName()).isEqualTo("변경 상품");
    assertThat(product.getDescription()).isNull();
    assertThat(product.getPrice()).isEqualTo(Money.of(20_000L));
    assertThat(product.getCategory()).isSameAs(changedCategory);
    verify(productRepository, never()).save(any());
  }

  @Test
  void Product_전체_변경은_마지막_요청이_최종_상태가_된다() {
    Product product = createProduct();
    Category firstCategory = Category.create("생활가전");
    Category lastCategory = Category.create("식품");
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(21L)).thenReturn(Optional.of(firstCategory));
    when(categoryRepository.findById(22L)).thenReturn(Optional.of(lastCategory));

    productApplicationService.updateProduct(
        PRODUCT_ID, new ProductUpdateCommand("첫 요청", "첫 설명", 20_000L, 21L));
    productApplicationService.updateProduct(
        PRODUCT_ID, new ProductUpdateCommand("마지막 요청", "마지막 설명", 30_000L, 22L));

    assertThat(product.getName()).isEqualTo("마지막 요청");
    assertThat(product.getDescription()).isEqualTo("마지막 설명");
    assertThat(product.getPrice()).isEqualTo(Money.of(30_000L));
    assertThat(product.getCategory()).isSameAs(lastCategory);
    assertThat(Arrays.stream(Product.class.getDeclaredFields())
        .anyMatch(field -> field.isAnnotationPresent(Version.class))).isFalse();
    verify(productRepository, never()).save(any());
  }

  @Test
  void 전체_변경에서_Product가_없으면_404이며_Category를_조회하지_않는다() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    assertBusinessException(
        () -> productApplicationService.updateProduct(
            PRODUCT_ID, new ProductUpdateCommand("상품", null, 1L, CATEGORY_ID)),
        ProductErrorCode.PRODUCT_NOT_FOUND);

    verifyNoInteractions(categoryRepository);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 전체_변경에서_Category가_없으면_404이며_Product를_유지한다() {
    Product product = createProduct();
    Category originalCategory = product.getCategory();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.empty());

    assertBusinessException(
        () -> productApplicationService.updateProduct(
            PRODUCT_ID, new ProductUpdateCommand("변경 상품", "변경 설명", 20_000L, CATEGORY_ID)),
        CategoryErrorCode.CATEGORY_NOT_FOUND);

    assertThat(product.getName()).isEqualTo("한정 상품");
    assertThat(product.getDescription()).isEqualTo("상품 설명");
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
    assertThat(product.getCategory()).isSameAs(originalCategory);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 전체_변경_description이_10001자면_모든_필드를_유지한다() {
    Product product = createProduct();
    Category originalCategory = product.getCategory();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(Category.create("생활가전")));

    assertBusinessException(
        () -> productApplicationService.updateProduct(
            PRODUCT_ID,
            new ProductUpdateCommand(
                "변경 상품", "설".repeat(10_001), 20_000L, CATEGORY_ID)),
        ProductErrorCode.INVALID_PRODUCT_DESCRIPTION);

    assertThat(product.getName()).isEqualTo("한정 상품");
    assertThat(product.getDescription()).isEqualTo("상품 설명");
    assertThat(product.getPrice()).isEqualTo(Money.of(10_000L));
    assertThat(product.getCategory()).isSameAs(originalCategory);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 존재하지_않는_Category로_변경하면_404이고_Product_상태를_유지한다() {
    // given
    Product product = createProduct();
    Category originalCategory = product.getCategory();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.empty());

    // when
    assertBusinessException(
        () -> productApplicationService.changeCategory(
            PRODUCT_ID, new ProductChangeCategoryCommand(CATEGORY_ID)),
        CategoryErrorCode.CATEGORY_NOT_FOUND);

    // then
    assertThat(product.getCategory()).isSameAs(originalCategory);
    verify(productRepository, never()).save(any());
  }

  @Test
  void null_Category로_변경하면_404이고_Product_상태를_유지한다() {
    // given
    Product product = createProduct();
    Category originalCategory = product.getCategory();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when
    assertBusinessException(
        () -> productApplicationService.changeCategory(
            PRODUCT_ID, new ProductChangeCategoryCommand(null)),
        CategoryErrorCode.CATEGORY_NOT_FOUND);

    // then
    assertThat(product.getCategory()).isSameAs(originalCategory);
    verifyNoInteractions(categoryRepository);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 서비스에서_상태_전이와_동일_상태_명령을_멱등하게_처리한다() {
    // given
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    // when & then
    productApplicationService.startSale(PRODUCT_ID);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
    productApplicationService.startSale(PRODUCT_ID);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
    productApplicationService.stopSale(PRODUCT_ID);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
    productApplicationService.stopSale(PRODUCT_ID);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
    productApplicationService.startSale(PRODUCT_ID);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 단일_판매_명령으로_START와_STOP을_처리하고_멱등하다() {
    Product product = createProduct();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

    productApplicationService.changeSales(
        PRODUCT_ID, new ProductSalesCommand(ProductSalesAction.START));
    productApplicationService.changeSales(
        PRODUCT_ID, new ProductSalesCommand(ProductSalesAction.START));
    assertThat(product.getStatus()).isEqualTo(ProductStatus.ON_SALE);

    productApplicationService.changeSales(
        PRODUCT_ID, new ProductSalesCommand(ProductSalesAction.STOP));
    productApplicationService.changeSales(
        PRODUCT_ID, new ProductSalesCommand(ProductSalesAction.STOP));
    assertThat(product.getStatus()).isEqualTo(ProductStatus.STOPPED);
    verify(productRepository, never()).save(any());
  }

  @Test
  void 판매_명령의_Product가_없으면_404다() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    assertBusinessException(
        () -> productApplicationService.changeSales(
            PRODUCT_ID, new ProductSalesCommand(ProductSalesAction.START)),
        ProductErrorCode.PRODUCT_NOT_FOUND);
  }

  @Test
  void null_Product_ID를_받는_모든_변경은_404다() {
    // given
    Runnable[] actions = {
        () -> productApplicationService.updateBasicInfo(
            null, new ProductUpdateBasicInfoCommand("상품", null)),
        () -> productApplicationService.changePrice(null, new ProductChangePriceCommand(1L)),
        () -> productApplicationService.changeCategory(
            null, new ProductChangeCategoryCommand(CATEGORY_ID)),
        () -> productApplicationService.startSale(null),
        () -> productApplicationService.stopSale(null)
    };

    // when & then
    for (Runnable action : actions) {
      assertBusinessException(action, ProductErrorCode.PRODUCT_NOT_FOUND);
    }
    verifyNoInteractions(productRepository, categoryRepository);
  }

  @Test
  void 존재하지_않는_Product에_대한_모든_변경은_404다() {
    // given
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());
    Runnable[] actions = {
        () -> productApplicationService.updateBasicInfo(
            PRODUCT_ID, new ProductUpdateBasicInfoCommand("상품", null)),
        () -> productApplicationService.changePrice(
            PRODUCT_ID, new ProductChangePriceCommand(1L)),
        () -> productApplicationService.changeCategory(
            PRODUCT_ID, new ProductChangeCategoryCommand(CATEGORY_ID)),
        () -> productApplicationService.startSale(PRODUCT_ID),
        () -> productApplicationService.stopSale(PRODUCT_ID)
    };

    // when & then
    for (Runnable action : actions) {
      assertBusinessException(action, ProductErrorCode.PRODUCT_NOT_FOUND);
    }
    verifyNoInteractions(categoryRepository);
  }

  @Test
  void 등록만_Result를_반환하고_나머지_명령은_void다() throws NoSuchMethodException {
    // when
    Method create = ProductApplicationService.class.getMethod(
        "createProduct", ProductCreateCommand.class);
    Method update = ProductApplicationService.class.getMethod(
        "updateBasicInfo", Long.class, ProductUpdateBasicInfoCommand.class);
    Method changePrice = ProductApplicationService.class.getMethod(
        "changePrice", Long.class, ProductChangePriceCommand.class);
    Method changeCategory = ProductApplicationService.class.getMethod(
        "changeCategory", Long.class, ProductChangeCategoryCommand.class);
    Method startSale = ProductApplicationService.class.getMethod("startSale", Long.class);
    Method stopSale = ProductApplicationService.class.getMethod("stopSale", Long.class);

    // then
    assertThat(create.getReturnType()).isEqualTo(ProductCreateResult.class);
    assertThat(update.getReturnType()).isEqualTo(void.class);
    assertThat(changePrice.getReturnType()).isEqualTo(void.class);
    assertThat(changeCategory.getReturnType()).isEqualTo(void.class);
    assertThat(startSale.getReturnType()).isEqualTo(void.class);
    assertThat(stopSale.getReturnType()).isEqualTo(void.class);
  }

  @Test
  void Repository는_각_Entity와_Long_ID의_JpaRepository다() {
    assertJpaRepositoryType(ProductRepository.class, Product.class);
    assertJpaRepositoryType(CategoryRepository.class, Category.class);
  }

  private Product createProduct() {
    return Product.create("한정 상품", "상품 설명", Money.of(10_000L), createCategory());
  }

  private Category createCategory() {
    return Category.create("전자기기");
  }

  private void setProductId(Product product, Long id) {
    try {
      Field idField = Product.class.getDeclaredField("id");
      idField.setAccessible(true);
      idField.set(product, id);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError("테스트용 Product ID 설정에 실패했습니다.", exception);
    }
  }

  private void assertBusinessException(Runnable action, ErrorCode errorCode) {
    assertThatThrownBy(action::run)
        .isInstanceOf(BusinessException.class)
        .extracting(exception -> ((BusinessException) exception).getErrorCode())
        .isEqualTo(errorCode);
  }

  private void assertNullCommand(Runnable action) {
    assertThatThrownBy(action::run)
        .isInstanceOf(NullPointerException.class)
        .hasMessage("command must not be null");
  }

  private void assertJpaRepositoryType(Class<?> repositoryType, Class<?> entityType) {
    Type genericInterface = repositoryType.getGenericInterfaces()[0];
    assertThat(genericInterface).isInstanceOf(ParameterizedType.class);
    ParameterizedType parameterizedType = (ParameterizedType) genericInterface;
    assertThat(parameterizedType.getRawType()).isEqualTo(JpaRepository.class);
    assertThat(parameterizedType.getActualTypeArguments())
        .containsExactly(entityType, Long.class);
  }
}
