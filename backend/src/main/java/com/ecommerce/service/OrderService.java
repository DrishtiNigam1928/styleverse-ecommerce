package com.ecommerce.service;

import com.ecommerce.dto.OrderDTO;
import com.ecommerce.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface OrderService {
    Map<String, Object> placeOrder(Long userId, OrderDTO.PlaceOrderRequest request);
    OrderDTO verifyPaymentAndConfirm(OrderDTO.PaymentVerifyRequest request);
    OrderDTO getOrderById(Long orderId);
    Page<OrderDTO> getOrdersByUser(Long userId, Pageable pageable);
    Page<OrderDTO> getAllOrders(Pageable pageable);
    Page<OrderDTO> getOrdersByStatus(OrderStatus status, Pageable pageable);
    OrderDTO updateOrderStatus(Long orderId, OrderStatus status, String message, String location);
    OrderDTO assignDeliveryPerson(Long orderId, Long deliveryPersonId);
    List<OrderDTO> getDeliveryPersonOrders(Long deliveryPersonId);
    OrderDTO updateDeliveryLocation(Long orderId, Double latitude, Double longitude, String location);
    void cancelOrder(Long orderId, Long userId);
}
