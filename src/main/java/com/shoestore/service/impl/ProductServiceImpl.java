package com.shoestore.service.impl;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.request.ProductRequest;
import com.shoestore.dto.request.ProductVariantRequest;
import com.shoestore.dto.response.ProductDetailResponse;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.dto.response.ProductVariantResponse;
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
import com.shoestore.service.ProductService;
import com.shoestore.specification.ProductSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> searchAndFilter(ProductFilterRequest filter) {
        Sort sort = resolveSort(filter != null ? filter.getSortBy() : "newest");
        int page = filter != null ? Math.max(filter.getPage(), 0) : 0;
        int size = filter != null && filter.getPageSize() > 0 ? Math.min(filter.getPageSize(), 50) : 8;
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Product> productPage = productRepository.findAll(ProductSpecification.filterBy(filter), pageable);

        return productPage.map(product -> {
            List<ProductVariant> activeVariants = variantRepository
                    .findByProductIdAndIsDeletedFalseOrderBySizeAscColorAsc(product.getId());

            BigDecimal minPrice = activeVariants.stream()
                    .map(ProductVariant::getPrice)
                    .min(Comparator.naturalOrder())
                    .orElse(product.getMinPrice());

            BigDecimal maxPrice = activeVariants.stream()
                    .map(ProductVariant::getPrice)
                    .max(Comparator.naturalOrder())
                    .orElse(minPrice);

            int totalStock = activeVariants.stream()
                    .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                    .sum();

            List<String> sizes = activeVariants.stream()
                    .map(ProductVariant::getSize)
                    .distinct()
                    .toList();

            List<String> colors = activeVariants.stream()
                    .map(ProductVariant::getColor)
                    .distinct()
                    .toList();

            return ProductSummaryResponse.builder()
                    .id(product.getId())
                    .sku(product.getSku())
                    .name(product.getName())
                    .imageUrl(product.getImageUrl())
                    .brandName(product.getBrand().getName())
                    .categoryName(product.getCategory().getName())
                    .minPrice(minPrice)
                    .maxPrice(maxPrice)
                    .totalStock(totalStock)
                    .variantCount(activeVariants.size())
                    .sizes(sizes)
                    .colors(colors)
                    .createdAt(product.getCreatedAt())
                    .build();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse getDetail(Long id) {
        Product product = productRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + id));

        List<ProductVariantResponse> variants = product.getVariants().stream()
                .filter(v -> !Boolean.TRUE.equals(v.getIsDeleted()))
                .sorted(Comparator.comparing(ProductVariant::getSize).thenComparing(ProductVariant::getColor))
                .map(v -> ProductVariantResponse.builder()
                        .id(v.getId())
                        .variantSku(v.getVariantSku())
                        .size(v.getSize())
                        .color(v.getColor())
                        .stockQuantity(v.getStockQuantity())
                        .price(v.getPrice())
                        .build())
                .toList();

        int totalStock = variants.stream()
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();

        return ProductDetailResponse.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .imageUrl(product.getImageUrl())
                .brandId(product.getBrand().getId())
                .brandName(product.getBrand().getName())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .minPrice(product.getMinPrice())
                .totalStock(totalStock)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .variants(variants)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductRequest getForEdit(Long id) {
        Product product = productRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + id));
        ProductRequest dto = new ProductRequest();
        dto.setId(product.getId());
        dto.setSku(product.getSku());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setImageUrl(product.getImageUrl());
        dto.setBrandId(product.getBrand().getId());
        dto.setCategoryId(product.getCategory().getId());
        return dto;
    }

    @Override
    @Transactional
    public Long create(ProductRequest request) {
        String sku = request.getSku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new BusinessException("Mã SKU '" + sku + "' đã tồn tại.");
        }

        Brand brand = brandRepository.findByIdAndIsDeletedFalse(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Hãng giày không tồn tại."));
        Category category = categoryRepository.findByIdAndIsDeletedFalse(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại."));

        Product product = Product.builder()
                .sku(sku)
                .name(request.getName().trim())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .brand(brand)
                .category(category)
                .minPrice(BigDecimal.ZERO)
                .build();

        // Nếu người dùng nhập biến thể khởi tạo ngay khi tạo sản phẩm
        if (StringUtils.hasText(request.getInitialSize())
                && StringUtils.hasText(request.getInitialColor())
                && request.getInitialPrice() != null) {
            ProductVariant initialVariant = ProductVariant.builder()
                    .product(product)
                    .variantSku(generateVariantSku(sku, request.getInitialSize(), request.getInitialColor()))
                    .size(request.getInitialSize().trim())
                    .color(request.getInitialColor().trim())
                    .stockQuantity(request.getInitialStock() != null ? request.getInitialStock() : 0)
                    .price(request.getInitialPrice())
                    .build();
            product.getVariants().add(initialVariant);
            product.syncMinPrice();
        }

        return productRepository.save(product).getId();
    }

    @Override
    @Transactional
    public void update(Long id, ProductRequest request) {
        Product product = productRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + id));

        String sku = request.getSku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new BusinessException("Mã SKU '" + sku + "' đã thuộc về sản phẩm khác.");
        }

        Brand brand = brandRepository.findByIdAndIsDeletedFalse(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Hãng giày không tồn tại."));
        Category category = categoryRepository.findByIdAndIsDeletedFalse(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại."));

        product.setSku(sku);
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setImageUrl(request.getImageUrl());
        product.setBrand(brand);
        product.setCategory(category);

        productRepository.save(product);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Product product = productRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + id));
        product.setIsDeleted(true);
        product.getVariants().forEach(v -> v.setIsDeleted(true));
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void addVariant(Long productId, ProductVariantRequest request) {
        Product product = productRepository.findDetailById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + productId));

        String size = request.getSize().trim();
        String color = request.getColor().trim();

        if (variantRepository.existsByProductIdAndSizeAndColorIgnoreCaseAndIsDeletedFalse(productId, size, color)) {
            throw new BusinessException("Biến thể Size " + size + " - Màu " + color + " đã tồn tại.");
        }

        String variantSku = StringUtils.hasText(request.getVariantSku())
                ? request.getVariantSku().trim().toUpperCase()
                : generateVariantSku(product.getSku(), size, color);
        if (variantRepository.existsByVariantSkuIgnoreCase(variantSku)) {
            throw new BusinessException("SKU biến thể đã được sử dụng.");
        }

        ProductVariant variant = ProductVariant.builder()
                .product(product)
                .variantSku(variantSku)
                .size(size)
                .color(color)
                .stockQuantity(request.getStockQuantity())
                .price(request.getPrice())
                .build();

        product.getVariants().add(variant);
        variantRepository.save(variant);
        product.syncMinPrice();
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariantRequest getVariantForEdit(Long variantId) {
        ProductVariant variant = variantRepository.findByIdAndIsDeletedFalse(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể ID: " + variantId));
        ProductVariantRequest dto = new ProductVariantRequest();
        dto.setId(variant.getId());
        dto.setProductId(variant.getProduct().getId());
        dto.setVariantSku(variant.getVariantSku());
        dto.setSize(variant.getSize());
        dto.setColor(variant.getColor());
        dto.setStockQuantity(variant.getStockQuantity());
        dto.setPrice(variant.getPrice());
        return dto;
    }

    @Override
    @Transactional
    public void updateVariant(Long variantId, ProductVariantRequest request) {
        ProductVariant variant = variantRepository.findForStockUpdate(variantId)
                .filter(v -> !Boolean.TRUE.equals(v.getIsDeleted())
                        && !Boolean.TRUE.equals(v.getProduct().getIsDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể ID: " + variantId));

        Long productId = variant.getProduct().getId();
        String size = request.getSize().trim();
        String color = request.getColor().trim();

        if (variantRepository.existsByProductIdAndSizeAndColorIgnoreCaseAndIdNotAndIsDeletedFalse(productId, size, color, variantId)) {
            throw new BusinessException("Biến thể Size " + size + " - Màu " + color + " đã tồn tại.");
        }

        if (StringUtils.hasText(request.getVariantSku())) {
            String sku = request.getVariantSku().strip().toUpperCase(java.util.Locale.ROOT);
            if (variantRepository.existsByVariantSkuIgnoreCaseAndIdNot(sku, variantId)) {
                throw new BusinessException("SKU biến thể đã được sử dụng.");
            }
            variant.setVariantSku(sku);
        }
        variant.setSize(size);
        variant.setColor(color);
        variant.setStockQuantity(request.getStockQuantity());
        variant.setPrice(request.getPrice());
        variantRepository.save(variant);

        Product product = productRepository.findDetailById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + productId));
        product.syncMinPrice();
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void softDeleteVariant(Long variantId) {
        ProductVariant variant = variantRepository.findForStockUpdate(variantId)
                .filter(v -> !Boolean.TRUE.equals(v.getIsDeleted())
                        && !Boolean.TRUE.equals(v.getProduct().getIsDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể ID: " + variantId));
        Long productId = variant.getProduct().getId();
        variant.setIsDeleted(true);
        variantRepository.save(variant);

        Product product = productRepository.findDetailById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm ID: " + productId));
        product.syncMinPrice();
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAvailableSizes() {
        return variantRepository.findAllDistinctSizes();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAvailableColors() {
        return variantRepository.findAllDistinctColors();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductVariant> getAvailableVariantsForOrder() {
        return variantRepository.findAllAvailableForOrder();
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sortBy) {
            case "priceAsc" -> Sort.by(Sort.Direction.ASC, "minPrice");
            case "priceDesc" -> Sort.by(Sort.Direction.DESC, "minPrice");
            case "nameAsc" -> Sort.by(Sort.Direction.ASC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private String generateVariantSku(String productSku, String size, String color) {
        String cleanColor = color.trim().replaceAll("[^a-zA-Z0-9]", "").toUpperCase();
        if (cleanColor.length() > 4) {
            cleanColor = cleanColor.substring(0, 4);
        }
        if (cleanColor.isEmpty()) {
            cleanColor = "CLR";
        }
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return productSku + "-" + size.trim() + "-" + cleanColor + "-" + suffix;
    }
}
