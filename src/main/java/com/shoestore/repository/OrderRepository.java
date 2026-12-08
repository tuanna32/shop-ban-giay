package com.shoestore.repository;

import com.shoestore.entity.Order;
import com.shoestore.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByIdAndIsDeletedFalse(Long id);

    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN FETCH o.createdBy " +
            "LEFT JOIN FETCH o.orderDetails d " +
            "LEFT JOIN FETCH d.productVariant v " +
            "LEFT JOIN FETCH v.product " +
            "WHERE o.id = :id AND o.isDeleted = false")
    Optional<Order> findDetailById(@Param("id") Long id);

    long countByIsDeletedFalse();

    long countByStatusAndIsDeletedFalse(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o " +
            "WHERE o.isDeleted = false AND o.status <> com.shoestore.enums.OrderStatus.CANCELLED")
    BigDecimal sumTotalRevenue();
}
