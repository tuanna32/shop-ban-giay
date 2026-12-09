package com.shoestore.service;

import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.response.CustomerOrderResponse;
import com.shoestore.dto.response.OrderDetailResponse;
import com.shoestore.dto.response.OrderSummaryResponse;
import com.shoestore.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    Page<OrderSummaryResponse> findAll(String keyword, OrderStatus status, Pageable pageable);
    Page<CustomerOrderResponse> findCustomerHistory(Long customerId, int page);
    OrderDetailResponse getDetail(Long id);
    OrderRequest getForEdit(Long id);
    Long create(OrderRequest request, String currentUsername);
    void updateCustomerInfo(Long id, OrderRequest request);
    void updateStatus(Long id, OrderStatus newStatus);
    void softDelete(Long id);
}
