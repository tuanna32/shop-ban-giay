package com.shoestore.service.impl;

import com.shoestore.dto.request.OrderItemRequest;
import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.response.CustomerOrderResponse;
import com.shoestore.dto.response.OrderDetailResponse;
import com.shoestore.dto.response.OrderItemResponse;
import com.shoestore.dto.response.OrderSummaryResponse;
import com.shoestore.entity.Order;
import com.shoestore.entity.OrderDetail;
import com.shoestore.entity.ProductVariant;
import com.shoestore.entity.User;
import com.shoestore.enums.OrderStatus;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.OrderRepository;
import com.shoestore.repository.ProductVariantRepository;
import com.shoestore.repository.UserRepository;
import com.shoestore.service.OrderService;
import com.shoestore.specification.OrderSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.TreeMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> findAll(String keyword, OrderStatus status, Pageable pageable) {
        return orderRepository.findAll(OrderSpecification.filterBy(keyword, status), pageable)
                .map(order -> OrderSummaryResponse.builder()
                        .id(order.getId())
                        .orderCode(order.getOrderCode())
                        .customerName(order.getCustomerName())
                        .customerPhone(order.getCustomerPhone())
                        .status(order.getStatus())
                        .totalAmount(order.getTotalAmount())
                        .createdByName(order.getCreatedBy() != null ? order.getCreatedBy().getFullName() : "Hệ thống")
                        .itemCount(order.getOrderDetails().stream().mapToInt(OrderDetail::getQuantity).sum())
                        .createdAt(order.getCreatedAt())
                        .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerOrderResponse> findCustomerHistory(Long customerId, int page) {
        if (page < 0) throw new BusinessException("Số trang không hợp lệ.");
        return orderRepository.findCustomerHistory(customerId,
                PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "id")));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailResponse getDetail(Long id) {
        Order order = orderRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng ID: " + id));

        List<OrderItemResponse> items = order.getOrderDetails().stream()
                .map(d -> OrderItemResponse.builder()
                        .variantId(d.getProductVariant().getId())
                        .productName(d.getProductVariant().getProduct().getName())
                        .productSku(d.getProductVariant().getProduct().getSku())
                        .size(d.getProductVariant().getSize())
                        .color(d.getProductVariant().getColor())
                        .quantity(d.getQuantity())
                        .unitPrice(d.getUnitPrice())
                        .subtotal(d.getSubtotal())
                        .build())
                .toList();

        return OrderDetailResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .customerName(order.getCustomerName())
                .customerPhone(order.getCustomerPhone())
                .shippingAddress(order.getShippingAddress())
                .note(order.getNote())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .createdByName(order.getCreatedBy() != null ? order.getCreatedBy().getFullName() : "Hệ thống")
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .items(items)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderRequest getForEdit(Long id) {
        Order order = orderRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng ID: " + id));
        OrderRequest dto = new OrderRequest();
        dto.setId(order.getId());
        dto.setCustomerName(order.getCustomerName());
        dto.setCustomerPhone(order.getCustomerPhone());
        dto.setShippingAddress(order.getShippingAddress());
        dto.setNote(order.getNote());
        return dto;
    }

    @Override
    @Transactional
    public Long create(OrderRequest request, String currentUsername) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Đơn hàng phải có ít nhất 1 sản phẩm.");
        }

        // Gộp các dòng trùng productVariantId để kiểm tra tồn kho chính xác
        Map<Long, Integer> mergedItems = new TreeMap<>();
        for (OrderItemRequest item : request.getItems()) {
            if (item == null || item.getProductVariantId() == null
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException("Vui lòng chọn biến thể hợp lệ và nhập số lượng lớn hơn 0.");
            }
            try {
                mergedItems.merge(item.getProductVariantId(), item.getQuantity(), Math::addExact);
            } catch (ArithmeticException ex) {
                throw new BusinessException("Số lượng sản phẩm vượt quá giới hạn.");
            }
        }

        User creator = userRepository.findByUsernameAndIsDeletedFalse(currentUsername).orElse(null);

        Order order = Order.builder()
                .orderCode(generateOrderCode())
                .customerName(request.getCustomerName().trim())
                .customerPhone(request.getCustomerPhone().trim())
                .shippingAddress(request.getShippingAddress().trim())
                .note(request.getNote())
                .status(OrderStatus.PENDING)
                .createdBy(creator)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : mergedItems.entrySet()) {
            ProductVariant variant = variantRepository.findForStockUpdate(entry.getKey())
                    .filter(v -> !Boolean.TRUE.equals(v.getIsDeleted())
                            && !Boolean.TRUE.equals(v.getProduct().getIsDeleted()))
                    .orElseThrow(() -> new ResourceNotFoundException("Biến thể sản phẩm không tồn tại (ID: " + entry.getKey() + ")."));

            int qty = entry.getValue();
            if (variant.getStockQuantity() < qty) {
                throw new BusinessException(
                        "Sản phẩm '" + variant.getProduct().getName() + "' (Size " + variant.getSize()
                                + " - " + variant.getColor() + ") chỉ còn " + variant.getStockQuantity() + " đôi trong kho."
                );
            }

            // Trừ tồn kho
            variant.setStockQuantity(variant.getStockQuantity() - qty);
            variantRepository.save(variant);

            BigDecimal unitPrice = variant.getPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty));
            totalAmount = totalAmount.add(subtotal);

            OrderDetail detail = OrderDetail.builder()
                    .productVariant(variant)
                    .quantity(qty)
                    .unitPrice(unitPrice)
                    .subtotal(subtotal)
                    .build();
            order.addOrderDetail(detail);
        }

        order.setTotalAmount(totalAmount);
        return orderRepository.save(order).getId();
    }

    @Override
    @Transactional
    public void updateCustomerInfo(Long id, OrderRequest request) {
        Order order = orderRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng ID: " + id));
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessException("Không thể sửa đơn hàng đã hoàn thành hoặc đã hủy.");
        }
        order.setCustomerName(request.getCustomerName().trim());
        order.setCustomerPhone(request.getCustomerPhone().trim());
        order.setShippingAddress(request.getShippingAddress().trim());
        order.setNote(request.getNote());
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void updateStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng ID: " + id));

        OrderStatus currentStatus = order.getStatus();
        if (currentStatus == newStatus) {
            return;
        }
        if (currentStatus == OrderStatus.CANCELLED) {
            throw new BusinessException("Đơn hàng đã hủy, không thể chuyển sang trạng thái khác.");
        }
        if (currentStatus == OrderStatus.COMPLETED) {
            throw new BusinessException("Đơn hàng đã hoàn thành, không thể thay đổi trạng thái.");
        }

        // Hoàn lại tồn kho nếu hủy đơn
        if (newStatus == OrderStatus.CANCELLED) {
            restoreStock(order);
        }

        order.setStatus(newStatus);
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Order order = orderRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng ID: " + id));

        // Hoàn lại kho nếu đơn chưa hủy và chưa hoàn thành
        if (order.getStatus() != OrderStatus.CANCELLED && order.getStatus() != OrderStatus.COMPLETED) {
            restoreStock(order);
        }

        order.setIsDeleted(true);
        orderRepository.save(order);
    }

    private void restoreStock(Order order) {
        var details = order.getOrderDetails().stream()
                .sorted(Comparator.comparing(item -> item.getProductVariant().getId()))
                .toList();
        for (OrderDetail detail : details) {
            Long variantId = detail.getProductVariant().getId();
            ProductVariant variant = variantRepository.findForStockUpdate(variantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể ID: " + variantId));
            try {
                variant.setStockQuantity(Math.addExact(variant.getStockQuantity(), detail.getQuantity()));
            } catch (ArithmeticException ex) {
                throw new BusinessException("Không thể hoàn kho vì số lượng vượt quá giới hạn.");
            }
            variantRepository.save(variant);
        }
    }

    private String generateOrderCode() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomPart = UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        return "ORD-" + datePart + "-" + randomPart;
    }
}
