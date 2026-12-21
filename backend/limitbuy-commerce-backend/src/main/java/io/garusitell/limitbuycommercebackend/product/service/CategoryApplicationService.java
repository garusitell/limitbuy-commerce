package io.garusitell.limitbuycommercebackend.product.service;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.product.application.command.CategoryCreateCommand;
import io.garusitell.limitbuycommercebackend.product.application.result.CategorySummaryResult;
import io.garusitell.limitbuycommercebackend.product.domain.Category;
import io.garusitell.limitbuycommercebackend.product.exception.CategoryErrorCode;
import io.garusitell.limitbuycommercebackend.product.repository.CategoryRepository;
import java.sql.SQLException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryApplicationService {

  private static final int MYSQL_DUPLICATE_ENTRY = 1062;

  private final CategoryRepository categoryRepository;

  public List<CategorySummaryResult> getCategories() {
    return categoryRepository.findAll(Sort.by("name")).stream()
        .map(CategorySummaryResult::from)
        .toList();
  }

  @Transactional
  public CategorySummaryResult create(CategoryCreateCommand command) {
    Category category = Category.create(command.name());
    try {
      // Flush here so even a concurrent duplicate insert is handled within this use case.
      return CategorySummaryResult.from(categoryRepository.saveAndFlush(category));
    } catch (DataIntegrityViolationException exception) {
      if (exception.getMostSpecificCause() instanceof SQLException cause
          && cause.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
        throw new BusinessException(CategoryErrorCode.DUPLICATE_CATEGORY_NAME);
      }
      throw exception;
    }
  }
}
