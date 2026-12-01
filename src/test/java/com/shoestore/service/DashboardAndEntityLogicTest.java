package com.shoestore.service;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.response.DashboardStatsResponse;
import com.shoestore.entity.Order;
import com.shoestore.entity.OrderDetail;
import com.shoestore.entity.Product;
import com.shoestore.entity.ProductVariant;
import com.shoestore.enums.OrderStatus;
import com.shoestore.exception.ApiExceptionHandler;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.*;
import com.shoestore.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests - Dashboard, Entity Logic & Exception Handler (TC-067 -> TC-072)")
class DashboardAndEntityLogicTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVariantRepository variantRepository;
    @Mock
    private BrandRepository brandRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    @Test
    @DisplayName("TC-067: DashboardService tổng hợp đầy đủ 7 chỉ số KPI chính xác")
    void getStats_aggregatesAllSevenMetrics() {
        when(productRepository.countByIsDeletedFalse()).thenReturn(12L);
        when(variantRepository.sumTotalStock()).thenReturn(240L);
        when(brandRepository.countByIsDeletedFalse()).thenReturn(5L);
        when(categoryRepository.countByIsDeletedFalse()).thenReturn(4L);
        when(orderRepository.countByIsDeletedFalse()).thenReturn(18L);
        when(orderRepository.countByStatusAndIsDeletedFalse(OrderStatus.PENDING)).thenReturn(3L);
        when(orderRepository.sumTotalRevenue()).thenReturn(BigDecimal.valueOf(45000000));

        DashboardStatsResponse stats = dashboardService.getStats();

        assertThat(stats.getTotalProducts()).isEqualTo(12L);
        assertThat(stats.getTotalStock()).isEqualTo(240L);
        assertThat(stats.getTotalBrands()).isEqualTo(5L);
        assertThat(stats.getTotalCategories()).isEqualTo(4L);
        assertThat(stats.getTotalOrders()).isEqualTo(18L);
        assertThat(stats.getPendingOrders()).isEqualTo(3L);
        assertThat(stats.getTotalRevenue()).isEqualByComparingTo("45000000");
    }

    @Test
    @DisplayName("TC-068: Product.syncMinPrice chọn giá thấp nhất trong biến thể hoạt động và bỏ qua biến thể xóa mềm")
    void productSyncMinPrice_picksLowestActivePrice() {
        ProductVariant deletedCheap = ProductVariant.builder().price(BigDecimal.valueOf(500000)).build();
        deletedCheap.setIsDeleted(true);
        ProductVariant activeLow = ProductVariant.builder().price(BigDecimal.valueOf(1800000)).build();
        ProductVariant activeHigh = ProductVariant.builder().price(BigDecimal.valueOf(2900000)).build();

        Product p = Product.builder().variants(new ArrayList<>(List.of(deletedCheap, activeHigh, activeLow))).build();
        p.syncMinPrice();

        assertThat(p.getMinPrice()).isEqualByComparingTo("1800000");
    }

    @Test
    @DisplayName("TC-069: Product.syncMinPrice xử lý variants null hoặc rỗng đặt minPrice=0 không NPE")
    void productSyncMinPrice_nullOrEmpty_setsZeroWithoutNpe() {
        Product pNull = Product.builder().variants(null).build();
        pNull.syncMinPrice();
        assertThat(pNull.getMinPrice()).isEqualByComparingTo("0");

        Product pEmpty = Product.builder().variants(new ArrayList<>()).build();
        pEmpty.syncMinPrice();
        assertThat(pEmpty.getMinPrice()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("TC-070: Order.addOrderDetail duy trì liên kết hai chiều giữa Order và OrderDetail")
    void orderAddOrderDetail_maintainsBidirectionalLink() {
        Order order = Order.builder().orderCode("ORD-TEST").build();
        OrderDetail detail = OrderDetail.builder().quantity(2).build();

        order.addOrderDetail(detail);

        assertThat(order.getOrderDetails()).containsExactly(detail);
        assertThat(detail.getOrder()).isSameAs(order);
    }

    @Test
    @DisplayName("TC-071: Kiểm tra đầy đủ nhãn hiển thị tiếng Việt của OrderStatus và mặc định ProductFilterRequest")
    void enumsAndFilterDefaults_areConsistent() {
        assertThat(OrderStatus.values()).hasSize(5);
        assertThat(OrderStatus.PENDING.getDisplayName()).isEqualTo("Chờ xác nhận");
        assertThat(OrderStatus.CANCELLED.getBadgeClass()).isEqualTo("danger");

        ProductFilterRequest filter = new ProductFilterRequest();
        assertThat(filter.getPage()).isEqualTo(0);
        assertThat(filter.getPageSize()).isEqualTo(8);
        assertThat(filter.getSortBy()).isEqualTo("newest");
    }

    @Test
    @DisplayName("TC-072: ApiExceptionHandler ánh xạ đúng mã HTTP 404, 400, 401, 403, 500 dưới dạng JSON")
    void apiExceptionHandler_mapsStatusCodesProperly() {
        ApiExceptionHandler handler = new ApiExceptionHandler();

        assertThat(handler.handleNotFound(new ResourceNotFoundException("Not found")).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(handler.handleBusiness(new BusinessException("Bad")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(handler.handleBadCredentials(new BadCredentialsException("Bad")).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(handler.handleAccessDenied(new AccessDeniedException("Denied")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(handler.handleGeneric(new RuntimeException()).getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
