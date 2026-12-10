package com.shoestore.service;

import com.shoestore.dto.request.OrderItemRequest;
import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.response.OrderDetailResponse;
import com.shoestore.entity.*;
import com.shoestore.enums.OrderStatus;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.OrderRepository;
import com.shoestore.repository.ProductVariantRepository;
import com.shoestore.repository.UserRepository;
import com.shoestore.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests - OrderServiceImpl & Stock Integrity (TC-051 -> TC-066)")
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductVariantRepository variantRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private ProductVariant sampleVariant(Long id, int stock, long price) {
        Product p = Product.builder().id(1L).sku("NK-AF1").name("Nike Air Force 1").build();
        return ProductVariant.builder()
                .id(id).product(p).size("40").color("Trắng")
                .stockQuantity(stock).price(BigDecimal.valueOf(price)).build();
    }

    private OrderRequest buildOrderRequest(List<OrderItemRequest> items) {
        OrderRequest req = new OrderRequest();
        req.setCustomerName("  Trần Văn Bình ");
        req.setCustomerPhone(" 0987654321 ");
        req.setShippingAddress(" Hà Nội ");
        req.setNote("Giao giờ hành chính");
        req.setItems(items);
        return req;
    }

    @Test
    @DisplayName("TC-051: Tạo đơn hàng hợp lệ trừ đúng tồn kho, tính đúng tổng tiền và sinh mã ORD-")
    void create_validOrder_deductsStockAndCalculatesTotal() {
        ProductVariant v = sampleVariant(1L, 25, 2650000);
        User staff = User.builder().id(2L).username("staff").fullName("Nhân viên A").build();
        OrderRequest req = buildOrderRequest(List.of(new OrderItemRequest(1L, 2)));

        when(userRepository.findByUsernameAndIsDeletedFalse("staff")).thenReturn(Optional.of(staff));
        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(100L);
            return o;
        });

        Long orderId = orderService.create(req, "staff");

        ArgumentCaptor<Order> cap = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(cap.capture());
        assertThat(orderId).isEqualTo(100L);
        assertThat(v.getStockQuantity()).isEqualTo(23);
        assertThat(cap.getValue().getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(cap.getValue().getOrderCode()).startsWith("ORD-");
        assertThat(cap.getValue().getTotalAmount()).isEqualByComparingTo("5300000");
    }

    @Test
    @DisplayName("TC-052: Tự động gộp các dòng trùng biến thể khi tạo đơn hàng")
    void create_duplicateVariantLines_mergesQuantitiesAccurately() {
        ProductVariant v = sampleVariant(1L, 10, 1000000);
        OrderRequest req = buildOrderRequest(List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(1L, 3)
        ));

        when(userRepository.findByUsernameAndIsDeletedFalse("admin")).thenReturn(Optional.empty());
        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(101L);
            return o;
        });

        orderService.create(req, "admin");

        ArgumentCaptor<Order> cap = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(cap.capture());
        assertThat(v.getStockQuantity()).isEqualTo(5);
        assertThat(cap.getValue().getOrderDetails()).hasSize(1);
        assertThat(cap.getValue().getTotalAmount()).isEqualByComparingTo("5000000");
    }

    @Test
    @DisplayName("TC-053: Chặn tạo đơn khi danh sách items bị null (chống NullPointerException)")
    void create_nullItems_throwsBusinessException() {
        OrderRequest req = buildOrderRequest(null);

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ít nhất 1 sản phẩm");
    }

    @Test
    @DisplayName("TC-054: Chặn tạo đơn khi danh sách items rỗng")
    void create_emptyItems_throwsBusinessException() {
        OrderRequest req = buildOrderRequest(List.of());

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("TC-055: Chặn tạo đơn khi mọi dòng đều có số lượng <= 0 hoặc variantId null")
    void create_invalidQuantitiesOnly_throwsBusinessException() {
        OrderRequest req = buildOrderRequest(List.of(
                new OrderItemRequest(1L, 0),
                new OrderItemRequest(null, 2),
                new OrderItemRequest(1L, -3)
        ));

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hợp lệ");
    }

    @Test
    @DisplayName("TC-056: Tạo đơn thất bại khi biến thể không tồn tại")
    void create_missingVariant_throwsResourceNotFound() {
        OrderRequest req = buildOrderRequest(List.of(new OrderItemRequest(999L, 1)));
        when(userRepository.findByUsernameAndIsDeletedFalse("admin")).thenReturn(Optional.empty());
        when(variantRepository.findForStockUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("TC-057: Đặt vượt tồn kho bị chặn BusinessException và không lưu đơn rác")
    void create_insufficientStock_throwsBusinessExceptionAndDoesNotSaveOrder() {
        ProductVariant v = sampleVariant(1L, 5, 2000000);
        OrderRequest req = buildOrderRequest(List.of(new OrderItemRequest(1L, 99)));
        when(userRepository.findByUsernameAndIsDeletedFalse("admin")).thenReturn(Optional.empty());
        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("chỉ còn 5 đôi");
        assertThat(v.getStockQuantity()).isEqualTo(5);
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-058: Gộp dòng trùng vượt tồn kho vẫn bị phát hiện và chặn chính xác")
    void create_mergedDuplicatesExceedStock_throwsBusinessException() {
        ProductVariant v = sampleVariant(1L, 4, 2000000);
        OrderRequest req = buildOrderRequest(List.of(
                new OrderItemRequest(1L, 3),
                new OrderItemRequest(1L, 2)
        ));
        when(userRepository.findByUsernameAndIsDeletedFalse("admin")).thenReturn(Optional.empty());
        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));

        assertThatThrownBy(() -> orderService.create(req, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("chỉ còn 4 đôi");
    }

    @Test
    @DisplayName("TC-059: getDetail hiển thị 'Hệ thống' nếu createdBy bị null (không NPE)")
    void getDetail_nullCreator_displaysSystemNameSafely() {
        ProductVariant v = sampleVariant(1L, 10, 2000000);
        Order order = Order.builder().id(5L).orderCode("ORD-1").customerName("A").customerPhone("09")
                .shippingAddress("HN").status(OrderStatus.PENDING).totalAmount(BigDecimal.valueOf(2000000))
                .createdBy(null).build();
        order.addOrderDetail(OrderDetail.builder().productVariant(v).quantity(1).unitPrice(BigDecimal.valueOf(2000000)).subtotal(BigDecimal.valueOf(2000000)).build());
        when(orderRepository.findDetailById(5L)).thenReturn(Optional.of(order));

        OrderDetailResponse detail = orderService.getDetail(5L);

        assertThat(detail.getCreatedByName()).isEqualTo("Hệ thống");
        assertThat(detail.getItems()).hasSize(1);
    }

    @Test
    @DisplayName("TC-060: Cập nhật thông tin khách hàng thành công khi đơn đang PENDING")
    void updateCustomerInfo_pendingOrder_updatesSuccessfully() {
        Order order = Order.builder().id(1L).status(OrderStatus.PENDING).customerName("Old").customerPhone("01").shippingAddress("Old").build();
        OrderRequest req = buildOrderRequest(List.of());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(order));

        orderService.updateCustomerInfo(1L, req);

        assertThat(order.getCustomerName()).isEqualTo("Trần Văn Bình");
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("TC-061: Chặn sửa thông tin khách hàng khi đơn đã COMPLETED hoặc CANCELLED")
    void updateCustomerInfo_completedOrCancelled_throwsBusinessException() {
        Order completed = Order.builder().id(1L).status(OrderStatus.COMPLETED).build();
        Order cancelled = Order.builder().id(2L).status(OrderStatus.CANCELLED).build();
        OrderRequest req = buildOrderRequest(List.of());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(completed));
        when(orderRepository.findForUpdate(2L)).thenReturn(Optional.of(cancelled));

        assertThatThrownBy(() -> orderService.updateCustomerInfo(1L, req)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> orderService.updateCustomerInfo(2L, req)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("TC-062: Chuyển trạng thái PENDING -> CONFIRMED không làm thay đổi tồn kho")
    void updateStatus_pendingToConfirmed_keepsStockUnchanged() {
        ProductVariant v = sampleVariant(1L, 20, 2000000);
        Order order = Order.builder().id(1L).status(OrderStatus.PENDING).build();
        order.addOrderDetail(OrderDetail.builder().productVariant(v).quantity(2).build());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(order));

        orderService.updateStatus(1L, OrderStatus.CONFIRMED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(v.getStockQuantity()).isEqualTo(20);
        verify(variantRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-063: Hủy đơn hàng (PENDING -> CANCELLED) tự động cộng hoàn trả tồn kho chính xác")
    void updateStatus_toCancelled_restoresVariantStock() {
        ProductVariant v = sampleVariant(1L, 23, 2650000);
        Order order = Order.builder().id(1L).status(OrderStatus.PENDING).build();
        order.addOrderDetail(OrderDetail.builder().productVariant(v).quantity(2).build());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(order));

        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));

        orderService.updateStatus(1L, OrderStatus.CANCELLED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(v.getStockQuantity()).isEqualTo(25);
        verify(variantRepository).save(v);
    }

    @Test
    @DisplayName("TC-064: Chặn chuyển trạng thái khỏi CANCELLED hoặc COMPLETED (ngăn hoàn kho 2 lần)")
    void updateStatus_fromTerminalStates_throwsBusinessException() {
        Order cancelled = Order.builder().id(1L).status(OrderStatus.CANCELLED).build();
        Order completed = Order.builder().id(2L).status(OrderStatus.COMPLETED).build();
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(cancelled));
        when(orderRepository.findForUpdate(2L)).thenReturn(Optional.of(completed));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.PENDING)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> orderService.updateStatus(2L, OrderStatus.CANCELLED)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("TC-065: Xóa mềm đơn PENDING tự động hoàn lại tồn kho trước khi đánh dấu isDeleted=true")
    void softDelete_pendingOrder_restoresStockAndMarksDeleted() {
        ProductVariant v = sampleVariant(1L, 10, 2000000);
        Order order = Order.builder().id(1L).status(OrderStatus.PENDING).build();
        order.addOrderDetail(OrderDetail.builder().productVariant(v).quantity(3).build());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(order));

        when(variantRepository.findForStockUpdate(1L)).thenReturn(Optional.of(v));

        orderService.softDelete(1L);

        assertThat(v.getStockQuantity()).isEqualTo(13);
        assertThat(order.getIsDeleted()).isTrue();
    }

    @Test
    @DisplayName("TC-066: Xóa mềm đơn đã CANCELLED hoặc COMPLETED không cộng đúp tồn kho")
    void softDelete_cancelledOrCompleted_doesNotDoubleRestoreStock() {
        ProductVariant v = sampleVariant(1L, 10, 2000000);
        Order cancelled = Order.builder().id(1L).status(OrderStatus.CANCELLED).build();
        cancelled.addOrderDetail(OrderDetail.builder().productVariant(v).quantity(3).build());
        when(orderRepository.findForUpdate(1L)).thenReturn(Optional.of(cancelled));

        orderService.softDelete(1L);

        assertThat(v.getStockQuantity()).isEqualTo(10);
        assertThat(cancelled.getIsDeleted()).isTrue();
        verify(variantRepository, never()).save(any());
    }
}
