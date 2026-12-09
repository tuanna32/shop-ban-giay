package com.shoestore.repository;

import com.shoestore.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByIsDeletedFalseOrderByNameAsc();
    Page<Category> findByIsDeletedFalse(Pageable pageable);
    Page<Category> findByIsDeletedFalseAndNameContainingIgnoreCase(String name, Pageable pageable);
    Optional<Category> findByIdAndIsDeletedFalse(Long id);
    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);
    boolean existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(String name, Long id);
    long countByIsDeletedFalse();
}
