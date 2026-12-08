package com.shoestore.service;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.request.ProductRequest;
import com.shoestore.dto.request.ProductVariantRequest;
import com.shoestore.dto.response.ProductDetailResponse;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.entity.Brand;
import com.shoestore.entity.Category;
import com.shoestore.entity.Product;
import com.shoestore.entity.ProductVariant;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.BrandRepository;
import com.shoestore.repository.CategoryRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.repository.ProductVariantRepository;
import com.shoestore.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests - ProductServiceImpl & Variants (TC-033 -> TC-050)")
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVariantRepository variantRepository;
    @Mock
    private BrandRepository brandRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct() {
        Brand nike = Brand.builder().id(1L).name("Nike").build();
        Category sneaker = Category.builder().id(1L).name("Sneaker").build();
        return Product.builder()
                .id(10L)
                .sku("NK-AF1-001")
                .name("Nike Air Force 1")
                .brand(nike)
                .category(sneaker)
                .minPrice(BigDecimal.valueOf(2600000))
                .variants(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("TC-033: searchAndFilter với filter=null không gây NullPointerException, mặc định page=0 size=8")
    @SuppressWarnings("unchecked")
    void searchAndFilter_nullFilter_usesSafeDefaults() {
        when(productRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<ProductSummaryResponse> res = productService.searchAndFilter(null);

        ArgumentCaptor<Pageable> cap = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), cap.capture());
        assertThat(cap.getValue().getPageNumber()).isEqualTo(0);
        assertThat(cap.getValue().getPageSize()).isEqualTo(8);
        assertThat(res.getContent()).isEmpty();
    }

    @Test
    @DisplayName("TC-034: Chống DoS phân trang: pageSize > 50 bị giới hạn về 50 và page âm về 0")
    @SuppressWarnings("unchecked")
    void searchAndFilter_extremePaging_clampsPageAndSize() {
        ProductFilterRequest filter = new ProductFilterRequest();
        filter.setPage(-5);
        filter.setPageSize(99999);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        productService.searchAndFilter(filter);

        ArgumentCaptor<Pageable> cap = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), cap.capture());
        assertThat(cap.getValue().getPageNumber()).isEqualTo(0);
        assertThat(cap.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    @DisplayName("TC-035: Sắp xếp sản phẩm theo giá tăng dần (priceAsc)")
    @SuppressWarnings("unchecked")
    void searchAndFilter_sortPriceAsc_usesMinPriceAsc() {
        ProductFilterRequest filter = new ProductFilterRequest();
        filter.setSortBy("priceAsc");
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

        productService.searchAndFilter(filter);

        ArgumentCaptor<Pageable> cap = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), cap.capture());
        assertThat(cap.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "minPrice"));
    }

    @Test
    @DisplayName("TC-036: Sắp xếp sản phẩm theo giá giảm dần (priceDesc)")
    @SuppressWarnings("unchecked")
    void searchAndFilter_sortPriceDesc_usesMinPriceDesc() {
        ProductFilterRequest filter = new ProductFilterRequest();
        filter.setSortBy("priceDesc");
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

        productService.searchAndFilter(filter);

        ArgumentCaptor<Pageable> cap = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), cap.capture());
        assertThat(cap.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "minPrice"));
    }

    @Test
    @DisplayName("TC-037: Sắp xếp sản phẩm theo tên A-Z (nameAsc) và xử lý giá trị sort lạ an toàn")
    @SuppressWarnings("unchecked")
    void searchAndFilter_sortNameAscAndUnknown_resolvesSafely() {
        ProductFilterRequest f1 = new ProductFilterRequest();
        f1.setSortBy("nameAsc");
        ProductFilterRequest f2 = new ProductFilterRequest();
        f2.setSortBy("'; DROP TABLE products;--");
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

        productService.searchAndFilter(f1);
        productService.searchAndFilter(f2);

        ArgumentCaptor<Pageable> cap = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository, times(2)).findAll(any(Specification.class), cap.capture());
        assertThat(cap.getAllValues().get(0).getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "name"));
        assertThat(cap.getAllValues().get(1).getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Test
    @DisplayName("TC-038: Tổng hợp minPrice, maxPrice, totalStock, sizes và colors chính xác từ biến thể")
    @SuppressWarnings("unchecked")
    void searchAndFilter_aggregatesVariantStatsCorrectly() {
        Product p = sampleProduct();
        ProductVariant v1 = ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").stockQuantity(10).price(BigDecimal.valueOf(2500000)).build();
        ProductVariant v2 = ProductVariant.builder().id(2L).product(p).size("41").color("Đen").stockQuantity(15).price(BigDecimal.valueOf(2800000)).build();

        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(p)));
        when(variantRepository.findByProductIdAndIsDeletedFalseOrderBySizeAscColorAsc(10L)).thenReturn(List.of(v1, v2));

        ProductSummaryResponse summary = productService.searchAndFilter(new ProductFilterRequest()).getContent().get(0);

        assertThat(summary.getMinPrice()).isEqualByComparingTo("2500000");
        assertThat(summary.getMaxPrice()).isEqualByComparingTo("2800000");
        assertThat(summary.getTotalStock()).isEqualTo(25);
        assertThat(summary.getVariantCount()).isEqualTo(2);
        assertThat(summary.getSizes()).containsExactly("40", "41");
        assertThat(summary.getColors()).containsExactly("Trắng", "Đen");
    }

    @Test
    @DisplayName("TC-039: getDetail loại bỏ biến thể đã xóa mềm và chỉ tính tổng tồn biến thể hoạt động")
    void getDetail_excludesSoftDeletedVariants() {
        Product p = sampleProduct();
        ProductVariant active = ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").stockQuantity(12).price(BigDecimal.valueOf(2600000)).build();
        ProductVariant deleted = ProductVariant.builder().id(2L).product(p).size("42").color("Đỏ").stockQuantity(99).price(BigDecimal.valueOf(1000000)).build();
        deleted.setIsDeleted(true);
        p.getVariants().addAll(List.of(active, deleted));

        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));

        ProductDetailResponse detail = productService.getDetail(10L);

        assertThat(detail.getVariants()).hasSize(1);
        assertThat(detail.getTotalStock()).isEqualTo(12);
    }

    @Test
    @DisplayName("TC-040: getDetail ném ResourceNotFoundException nếu ID không tồn tại")
    void getDetail_missing_throwsResourceNotFound() {
        when(productRepository.findDetailById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getDetail(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("TC-041: Tạo sản phẩm chuẩn hóa SKU in hoa và tạo biến thể khởi tạo đồng bộ minPrice")
    void create_withInitialVariant_normalizesSkuAndSyncsMinPrice() {
        ProductRequest req = new ProductRequest();
        req.setSku("  nk-test-01 ");
        req.setName("  Nike Test  ");
        req.setBrandId(1L);
        req.setCategoryId(1L);
        req.setInitialSize("41");
        req.setInitialColor("Đen");
        req.setInitialStock(10);
        req.setInitialPrice(BigDecimal.valueOf(2500000));

        when(productRepository.existsBySkuIgnoreCaseAndIsDeletedFalse("NK-TEST-01")).thenReturn(false);
        when(brandRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(Brand.builder().id(1L).name("Nike").build()));
        when(categoryRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(Category.builder().id(1L).name("Sneaker").build()));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product saved = inv.getArgument(0);
            saved.setId(55L);
            return saved;
        });

        Long id = productService.create(req);

        ArgumentCaptor<Product> cap = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(cap.capture());
        assertThat(id).isEqualTo(55L);
        assertThat(cap.getValue().getSku()).isEqualTo("NK-TEST-01");
        assertThat(cap.getValue().getMinPrice()).isEqualByComparingTo("2500000");
        assertThat(cap.getValue().getVariants()).hasSize(1);
    }

    @Test
    @DisplayName("TC-042: Chặn tạo sản phẩm khi trùng mã SKU đang hoạt động")
    void create_duplicateSku_throwsBusinessException() {
        ProductRequest req = new ProductRequest();
        req.setSku("nk-af1-001");
        when(productRepository.existsBySkuIgnoreCaseAndIsDeletedFalse("NK-AF1-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");
    }

    @Test
    @DisplayName("TC-043: Tạo sản phẩm thất bại khi Brand không tồn tại")
    void create_missingBrand_throwsResourceNotFound() {
        ProductRequest req = new ProductRequest();
        req.setSku("NK-NEW");
        req.setBrandId(99L);
        req.setCategoryId(1L);
        when(productRepository.existsBySkuIgnoreCaseAndIsDeletedFalse("NK-NEW")).thenReturn(false);
        when(brandRepository.findByIdAndIsDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Hãng giày");
    }

    @Test
    @DisplayName("TC-044: Tạo sản phẩm thất bại khi Category không tồn tại")
    void create_missingCategory_throwsResourceNotFound() {
        ProductRequest req = new ProductRequest();
        req.setSku("NK-NEW");
        req.setBrandId(1L);
        req.setCategoryId(99L);
        when(productRepository.existsBySkuIgnoreCaseAndIsDeletedFalse("NK-NEW")).thenReturn(false);
        when(brandRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(Brand.builder().id(1L).build()));
        when(categoryRepository.findByIdAndIsDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Danh mục");
    }

    @Test
    @DisplayName("TC-045: Cập nhật sản phẩm chặn trùng SKU của sản phẩm khác")
    void update_duplicateSkuAnotherProduct_throwsBusinessException() {
        Product existing = sampleProduct();
        ProductRequest req = new ProductRequest();
        req.setSku("AD-UB-001");
        when(productRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySkuIgnoreCaseAndIdNotAndIsDeletedFalse("AD-UB-001", 10L)).thenReturn(true);

        assertThatThrownBy(() -> productService.update(10L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("sản phẩm khác");
    }

    @Test
    @DisplayName("TC-046: Xóa mềm sản phẩm tự động xóa mềm toàn bộ biến thể con")
    void softDelete_marksProductAndAllVariantsDeleted() {
        Product p = sampleProduct();
        ProductVariant v1 = ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").price(BigDecimal.TEN).build();
        ProductVariant v2 = ProductVariant.builder().id(2L).product(p).size("41").color("Đen").price(BigDecimal.TEN).build();
        p.getVariants().addAll(List.of(v1, v2));
        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));

        productService.softDelete(10L);

        assertThat(p.getIsDeleted()).isTrue();
        assertThat(v1.getIsDeleted()).isTrue();
        assertThat(v2.getIsDeleted()).isTrue();
        verify(productRepository).save(p);
    }

    @Test
    @DisplayName("TC-047: Thêm biến thể mới tự sinh SKU biến thể và đồng bộ minPrice thấp hơn")
    void addVariant_valid_generatesSkuAndSyncsMinPrice() {
        Product p = sampleProduct();
        p.getVariants().add(ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").price(BigDecimal.valueOf(2600000)).build());
        ProductVariantRequest req = new ProductVariantRequest();
        req.setSize("41");
        req.setColor("Đen");
        req.setStockQuantity(8);
        req.setPrice(BigDecimal.valueOf(2100000));

        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));
        when(variantRepository.existsByProductIdAndSizeAndColorIgnoreCaseAndIsDeletedFalse(10L, "41", "Đen")).thenReturn(false);

        productService.addVariant(10L, req);

        assertThat(p.getMinPrice()).isEqualByComparingTo("2100000");
        verify(variantRepository).save(any(ProductVariant.class));
        verify(productRepository).save(p);
    }

    @Test
    @DisplayName("TC-048: Chặn thêm biến thể trùng cặp (Size, Màu sắc) trên cùng sản phẩm")
    void addVariant_duplicateSizeColor_throwsBusinessException() {
        Product p = sampleProduct();
        ProductVariantRequest req = new ProductVariantRequest();
        req.setSize("40");
        req.setColor("Trắng");
        req.setStockQuantity(5);
        req.setPrice(BigDecimal.valueOf(2600000));

        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));
        when(variantRepository.existsByProductIdAndSizeAndColorIgnoreCaseAndIsDeletedFalse(10L, "40", "Trắng")).thenReturn(true);

        assertThatThrownBy(() -> productService.addVariant(10L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");
    }

    @Test
    @DisplayName("TC-049: Cập nhật biến thể tự động tính lại minPrice của sản phẩm cha")
    void updateVariant_valid_updatesAndResyncsMinPrice() {
        Product p = sampleProduct();
        ProductVariant v = ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").stockQuantity(10).price(BigDecimal.valueOf(2600000)).build();
        p.getVariants().add(v);

        ProductVariantRequest req = new ProductVariantRequest();
        req.setSize("40");
        req.setColor("Trắng");
        req.setStockQuantity(20);
        req.setPrice(BigDecimal.valueOf(1990000));

        when(variantRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(v));
        when(variantRepository.existsByProductIdAndSizeAndColorIgnoreCaseAndIdNotAndIsDeletedFalse(10L, "40", "Trắng", 1L)).thenReturn(false);
        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));

        productService.updateVariant(1L, req);

        assertThat(v.getStockQuantity()).isEqualTo(20);
        assertThat(p.getMinPrice()).isEqualByComparingTo("1990000");
    }

    @Test
    @DisplayName("TC-050: Xóa mềm biến thể cuối cùng đặt minPrice của sản phẩm về 0")
    void softDeleteVariant_lastVariant_resetsMinPriceToZero() {
        Product p = sampleProduct();
        ProductVariant v = ProductVariant.builder().id(1L).product(p).size("40").color("Trắng").stockQuantity(5).price(BigDecimal.valueOf(2600000)).build();
        p.getVariants().add(v);

        when(variantRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(v));
        when(productRepository.findDetailById(10L)).thenReturn(Optional.of(p));

        productService.softDeleteVariant(1L);

        assertThat(v.getIsDeleted()).isTrue();
        assertThat(p.getMinPrice()).isEqualByComparingTo("0");
    }
}
