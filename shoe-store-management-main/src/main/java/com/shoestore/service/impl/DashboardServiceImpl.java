package com.shoestore.service.impl;

import com.shoestore.dto.response.DashboardStatsResponse;
import com.shoestore.enums.OrderStatus;
import com.shoestore.repository.BrandRepository;
import com.shoestore.repository.CategoryRepository;
import com.shoestore.repository.OrderRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.repository.ProductVariantRepository;
import com.shoestore.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        return DashboardStatsResponse.builder()
                .totalProducts(productRepository.countByIsDeletedFalse())
                .totalStock(variantRepository.sumTotalStock())
                .totalBrands(brandRepository.countByIsDeletedFalse())
                .totalCategories(categoryRepository.countByIsDeletedFalse())
                .totalOrders(orderRepository.countByIsDeletedFalse())
                .pendingOrders(orderRepository.countByStatusAndIsDeletedFalse(OrderStatus.PENDING))
                .totalRevenue(orderRepository.sumTotalRevenue())
                .build();
    }
}
