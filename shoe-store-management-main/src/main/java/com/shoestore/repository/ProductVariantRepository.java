package com.shoestore.repository;

import com.shoestore.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdAndIsDeletedFalseOrderBySizeAscColorAsc(Long productId);

    Optional<ProductVariant> findByIdAndIsDeletedFalse(Long id);

    boolean existsByProductIdAndSizeAndColorIgnoreCaseAndIsDeletedFalse(Long productId, String size, String color);

    boolean existsByProductIdAndSizeAndColorIgnoreCaseAndIdNotAndIsDeletedFalse(Long productId, String size, String color, Long id);

    @Query("SELECT v FROM ProductVariant v " +
            "JOIN FETCH v.product p " +
            "JOIN FETCH p.brand " +
            "WHERE v.isDeleted = false AND p.isDeleted = false AND v.stockQuantity > 0 " +
            "ORDER BY p.name ASC, v.size ASC, v.color ASC")
    List<ProductVariant> findAllAvailableForOrder();

    @Query("SELECT DISTINCT v.size FROM ProductVariant v " +
            "JOIN v.product p " +
            "WHERE v.isDeleted = false AND p.isDeleted = false " +
            "ORDER BY v.size ASC")
    List<String> findAllDistinctSizes();

    @Query("SELECT DISTINCT v.color FROM ProductVariant v " +
            "JOIN v.product p " +
            "WHERE v.isDeleted = false AND p.isDeleted = false " +
            "ORDER BY v.color ASC")
    List<String> findAllDistinctColors();

    @Query("SELECT COALESCE(SUM(v.stockQuantity), 0) FROM ProductVariant v " +
            "JOIN v.product p " +
            "WHERE v.isDeleted = false AND p.isDeleted = false")
    long sumTotalStock();

    @Query("SELECT v FROM ProductVariant v " +
            "JOIN FETCH v.product p " +
            "WHERE v.isDeleted = false AND p.isDeleted = false " +
            "AND v.stockQuantity <= :limit " +
            "ORDER BY v.stockQuantity ASC, p.name ASC")
    List<ProductVariant> findLowStockVariants(
            @org.springframework.data.repository.query.Param("limit") Integer limit);
}
