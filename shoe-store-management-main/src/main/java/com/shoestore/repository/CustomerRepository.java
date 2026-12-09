
package com.shoestore.repository;

import com.shoestore.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("SELECT c FROM Customer c " +
            "WHERE c.isDeleted = false AND " +
            "(:keyword IS NULL OR :keyword = '' " +
            "OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR c.phone LIKE CONCAT('%', :keyword, '%') " +
            "OR LOWER(COALESCE(c.email, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Customer> searchActiveCustomers(
            @Param("keyword") String keyword,
            Pageable pageable
    );

    Optional<Customer> findByIdAndIsDeletedFalse(Long id);
}
