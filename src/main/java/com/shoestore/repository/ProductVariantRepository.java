package com.shoestore.repository;

import com.shoestore.entity.ProductVariant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdAndIsDeletedFalseOrderBySizeAscColorAsc(Long productId);

    Optional<ProductVariant> findByIdAndIsDeletedFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select variant from ProductVariant variant where variant.id = :id")
    Optional<ProductVariant> findForStockUpdate(@Param("id") Long id);

    boolean existsByVariantSkuIgnoreCase(String variantSku);
    boolean existsByVariantSkuIgnoreCaseAndIdNot(String variantSku, Long id);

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
}
