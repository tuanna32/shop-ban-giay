package com.shoestore.service;

import com.shoestore.dto.request.CategoryRequest;
import com.shoestore.entity.Category;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.CategoryRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests - CategoryServiceImpl (TC-023 -> TC-032)")
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    @DisplayName("TC-023: Lấy danh sách danh mục phân trang khi từ khóa rỗng")
    void findAll_blankKeyword_callsFindByIsDeletedFalse() {
        Pageable pageable = PageRequest.of(0, 10);
        when(categoryRepository.findByIsDeletedFalse(pageable))
                .thenReturn(new PageImpl<>(List.of(Category.builder().id(1L).name("Sneaker").build())));

        Page<Category> page = categoryService.findAll("   ", pageable);

        assertThat(page.getContent()).hasSize(1);
        verify(categoryRepository).findByIsDeletedFalse(pageable);
    }

    @Test
    @DisplayName("TC-024: Tìm kiếm danh mục theo từ khóa chính xác")
    void findAll_withKeyword_searchesByName() {
        Pageable pageable = PageRequest.of(0, 10);
        when(categoryRepository.findByIsDeletedFalseAndNameContainingIgnoreCase("Chạy", pageable))
                .thenReturn(new PageImpl<>(List.of(Category.builder().id(2L).name("Chạy bộ").build())));

        Page<Category> page = categoryService.findAll(" Chạy ", pageable);

        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("TC-025: Lấy tất cả danh mục hoạt động sắp xếp theo tên")
    void findAllActive_returnsActiveList() {
        when(categoryRepository.findAllByIsDeletedFalseOrderByNameAsc())
                .thenReturn(List.of(Category.builder().name("Bóng rổ").build(), Category.builder().name("Sneaker").build()));

        assertThat(categoryService.findAllActive()).hasSize(2);
    }

    @Test
    @DisplayName("TC-026: Tìm danh mục theo ID tồn tại")
    void findById_exists_returnsCategory() {
        when(categoryRepository.findByIdAndIsDeletedFalse(1L))
                .thenReturn(Optional.of(Category.builder().id(1L).name("Sneaker").build()));

        assertThat(categoryService.findById(1L).getName()).isEqualTo("Sneaker");
    }

    @Test
    @DisplayName("TC-027: Tìm danh mục theo ID không tồn tại ném ResourceNotFoundException")
    void findById_missing_throwsNotFound() {
        when(categoryRepository.findByIdAndIsDeletedFalse(88L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(88L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("TC-028: Tạo danh mục mới hợp lệ")
    void create_valid_savesCategory() {
        CategoryRequest req = new CategoryRequest();
        req.setName("  Giày Tây  ");
        req.setDescription("Lịch lãm công sở");

        when(categoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse("Giày Tây")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category created = categoryService.create(req);

        assertThat(created.getName()).isEqualTo("Giày Tây");
    }

    @Test
    @DisplayName("TC-029: Chặn tạo danh mục trùng tên")
    void create_duplicateName_throwsBusinessException() {
        CategoryRequest req = new CategoryRequest();
        req.setName("Sneaker");
        when(categoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse("Sneaker")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");
    }

    @Test
    @DisplayName("TC-030: Cập nhật danh mục thành công khi không trùng tên danh mục khác")
    void update_valid_updatesCategory() {
        Category existing = Category.builder().id(1L).name("Sneaker").build();
        CategoryRequest req = new CategoryRequest();
        req.setName("Sneaker Cổ Thấp");
        req.setDescription("Cập nhật");

        when(categoryRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse("Sneaker Cổ Thấp", 1L)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category updated = categoryService.update(1L, req);

        assertThat(updated.getName()).isEqualTo("Sneaker Cổ Thấp");
    }

    @Test
    @DisplayName("TC-031: Xóa mềm danh mục thành công khi không còn sản phẩm")
    void softDelete_noProducts_marksDeleted() {
        Category cat = Category.builder().id(2L).name("Sandal").build();
        when(categoryRepository.findByIdAndIsDeletedFalse(2L)).thenReturn(Optional.of(cat));
        when(productRepository.countByCategoryIdAndIsDeletedFalse(2L)).thenReturn(0L);

        categoryService.softDelete(2L);

        assertThat(cat.getIsDeleted()).isTrue();
        verify(categoryRepository).save(cat);
    }

    @Test
    @DisplayName("TC-032: Chặn xóa mềm danh mục khi vẫn còn sản phẩm liên kết")
    void softDelete_hasProducts_throwsBusinessException() {
        Category cat = Category.builder().id(1L).name("Sneaker").build();
        when(categoryRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(cat));
        when(productRepository.countByCategoryIdAndIsDeletedFalse(1L)).thenReturn(3L);

        assertThatThrownBy(() -> categoryService.softDelete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("3 sản phẩm");
        assertThat(cat.getIsDeleted()).isFalse();
    }
}
