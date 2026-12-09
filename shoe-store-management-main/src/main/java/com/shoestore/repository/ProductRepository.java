package com.shoestore.repository;

import com.shoestore.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndIsDeletedFalse(Long id);

    @Query("SELECT p FROM Product p " +
            "JOIN FETCH p.brand " +
            "JOIN FETCH p.category " +
            "LEFT JOIN FETCH p.variants " +
            "WHERE p.id = :id AND p.isDeleted = false")
    Optional<Product> findDetailById(@Param("id") Long id);

    boolean existsBySkuIgnoreCaseAndIsDeletedFalse(String sku);

    boolean existsBySkuIgnoreCaseAndIdNotAndIsDeletedFalse(String sku, Long id);

    long countByIsDeletedFalse();

    long countByBrandIdAndIsDeletedFalse(Long brandId);

    long countByCategoryIdAndIsDeletedFalse(Long categoryId);
}
