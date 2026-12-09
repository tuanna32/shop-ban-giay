package com.shoestore.specification;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.entity.Product;
import com.shoestore.entity.ProductVariant;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> filterBy(ProductFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Luôn loại trừ bản ghi đã xóa mềm
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // Tìm theo tên sản phẩm hoặc mã SKU
            if (StringUtils.hasText(filter.getKeyword())) {
                String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                Predicate nameLike = cb.like(cb.lower(root.get("name")), pattern);
                Predicate skuLike = cb.like(cb.lower(root.get("sku")), pattern);
                predicates.add(cb.or(nameLike, skuLike));
            }

            // Lọc theo Hãng
            if (filter.getBrandId() != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), filter.getBrandId()));
            }

            // Lọc theo Danh mục
            if (filter.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), filter.getCategoryId()));
            }

            // Lọc đa điều kiện trên biến thể (Giá min-max, Size, Màu sắc) dùng EXISTS subquery
            // để đảm bảo phân trang Pageable + ORDER BY không bị nhân bản bản ghi
            boolean hasVariantCondition = filter.getMinPrice() != null
                    || filter.getMaxPrice() != null
                    || StringUtils.hasText(filter.getSize())
                    || StringUtils.hasText(filter.getColor());

            if (hasVariantCondition && query != null) {
                Subquery<Long> variantSubquery = query.subquery(Long.class);
                Root<ProductVariant> variantRoot = variantSubquery.from(ProductVariant.class);

                List<Predicate> variantPredicates = new ArrayList<>();
                variantPredicates.add(cb.equal(variantRoot.get("product"), root));
                variantPredicates.add(cb.isFalse(variantRoot.get("isDeleted")));

                if (filter.getMinPrice() != null) {
                    variantPredicates.add(cb.greaterThanOrEqualTo(variantRoot.get("price"), filter.getMinPrice()));
                }
                if (filter.getMaxPrice() != null) {
                    variantPredicates.add(cb.lessThanOrEqualTo(variantRoot.get("price"), filter.getMaxPrice()));
                }
                if (StringUtils.hasText(filter.getSize())) {
                    variantPredicates.add(cb.equal(variantRoot.get("size"), filter.getSize().trim()));
                }
                if (StringUtils.hasText(filter.getColor())) {
                    variantPredicates.add(cb.equal(
                            cb.lower(variantRoot.get("color")),
                            filter.getColor().trim().toLowerCase()
                    ));
                }

                variantSubquery.select(variantRoot.get("id"))
                        .where(variantPredicates.toArray(new Predicate[0]));
                predicates.add(cb.exists(variantSubquery));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
