package com.shoestore.repository;

import com.shoestore.entity.Brand;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    List<Brand> findAllByIsDeletedFalseOrderByNameAsc();
    Page<Brand> findByIsDeletedFalse(Pageable pageable);
    Page<Brand> findByIsDeletedFalseAndNameContainingIgnoreCase(String name, Pageable pageable);
    Optional<Brand> findByIdAndIsDeletedFalse(Long id);
    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);
    boolean existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(String name, Long id);
    long countByIsDeletedFalse();
}
