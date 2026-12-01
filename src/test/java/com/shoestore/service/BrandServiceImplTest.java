package com.shoestore.service;

import com.shoestore.dto.request.BrandRequest;
import com.shoestore.entity.Brand;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.BrandRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.service.impl.BrandServiceImpl;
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
@DisplayName("Unit Tests - BrandServiceImpl (TC-013 -> TC-022)")
class BrandServiceImplTest {

    @Mock
    private BrandRepository brandRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private BrandServiceImpl brandService;

    @Test
    @DisplayName("TC-013: Tìm tất cả hãng giày không có từ khóa")
    void findAll_noKeyword_queriesActiveBrands() {
        Pageable pageable = PageRequest.of(0, 10);
        when(brandRepository.findByIsDeletedFalse(pageable)).thenReturn(new PageImpl<>(List.of(Brand.builder().id(1L).name("Nike").build())));

        Page<Brand> result = brandService.findAll(null, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(brandRepository).findByIsDeletedFalse(pageable);
    }

    @Test
    @DisplayName("TC-014: Tìm kiếm hãng giày theo từ khóa có cắt khoảng trắng thừa")
    void findAll_withKeyword_trimsAndSearchesCaseInsensitive() {
        Pageable pageable = PageRequest.of(0, 10);
        when(brandRepository.findByIsDeletedFalseAndNameContainingIgnoreCase("nike", pageable))
                .thenReturn(new PageImpl<>(List.of(Brand.builder().id(1L).name("Nike").build())));

        Page<Brand> result = brandService.findAll("  nike  ", pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(brandRepository).findByIsDeletedFalseAndNameContainingIgnoreCase("nike", pageable);
    }

    @Test
    @DisplayName("TC-015: Lấy danh sách hãng đang hoạt động theo thứ tự tên tăng dần")
    void findAllActive_returnsOrderedBrands() {
        when(brandRepository.findAllByIsDeletedFalseOrderByNameAsc())
                .thenReturn(List.of(Brand.builder().name("Adidas").build(), Brand.builder().name("Nike").build()));

        List<Brand> list = brandService.findAllActive();

        assertThat(list).extracting(Brand::getName).containsExactly("Adidas", "Nike");
    }

    @Test
    @DisplayName("TC-016: Lấy chi tiết hãng theo ID hợp lệ")
    void findById_exists_returnsBrand() {
        Brand nike = Brand.builder().id(1L).name("Nike").build();
        when(brandRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(nike));

        assertThat(brandService.findById(1L).getName()).isEqualTo("Nike");
    }

    @Test
    @DisplayName("TC-017: Lấy chi tiết hãng không tồn tại ném ResourceNotFoundException")
    void findById_missing_throwsResourceNotFound() {
        when(brandRepository.findByIdAndIsDeletedFalse(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> brandService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("TC-018: Tạo mới hãng giày hợp lệ có trim tên")
    void create_valid_savesBrand() {
        BrandRequest req = new BrandRequest();
        req.setName("  Asics  ");
        req.setDescription("Giày chạy bộ Nhật Bản");

        when(brandRepository.existsByNameIgnoreCaseAndIsDeletedFalse("Asics")).thenReturn(false);
        when(brandRepository.save(any(Brand.class))).thenAnswer(inv -> inv.getArgument(0));

        Brand created = brandService.create(req);

        assertThat(created.getName()).isEqualTo("Asics");
        assertThat(created.getDescription()).isEqualTo("Giày chạy bộ Nhật Bản");
    }

    @Test
    @DisplayName("TC-019: Chặn tạo hãng giày trùng tên (không phân biệt hoa/thường)")
    void create_duplicateName_throwsBusinessException() {
        BrandRequest req = new BrandRequest();
        req.setName("NIKE");
        when(brandRepository.existsByNameIgnoreCaseAndIsDeletedFalse("NIKE")).thenReturn(true);

        assertThatThrownBy(() -> brandService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");
    }

    @Test
    @DisplayName("TC-020: Cập nhật hãng giày trùng tên với hãng khác bị chặn")
    void update_duplicateAnotherBrand_throwsBusinessException() {
        Brand existing = Brand.builder().id(1L).name("Nike").build();
        BrandRequest req = new BrandRequest();
        req.setName("Adidas");

        when(brandRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(existing));
        when(brandRepository.existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse("Adidas", 1L)).thenReturn(true);

        assertThatThrownBy(() -> brandService.update(1L, req))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("TC-021: Xóa mềm hãng giày thành công khi không có sản phẩm liên kết")
    void softDelete_noActiveProducts_marksIsDeletedTrue() {
        Brand puma = Brand.builder().id(3L).name("Puma").build();
        when(brandRepository.findByIdAndIsDeletedFalse(3L)).thenReturn(Optional.of(puma));
        when(productRepository.countByBrandIdAndIsDeletedFalse(3L)).thenReturn(0L);

        brandService.softDelete(3L);

        assertThat(puma.getIsDeleted()).isTrue();
        verify(brandRepository).save(puma);
    }

    @Test
    @DisplayName("TC-022: Chặn xóa mềm hãng giày khi vẫn còn sản phẩm đang hoạt động")
    void softDelete_hasActiveProducts_throwsBusinessException() {
        Brand nike = Brand.builder().id(1L).name("Nike").build();
        when(brandRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(nike));
        when(productRepository.countByBrandIdAndIsDeletedFalse(1L)).thenReturn(4L);

        assertThatThrownBy(() -> brandService.softDelete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("4 sản phẩm");
        assertThat(nike.getIsDeleted()).isFalse();
    }
}
