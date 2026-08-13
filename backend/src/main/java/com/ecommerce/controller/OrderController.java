package com.ecommerce.controller;

import com.ecommerce.dto.ApiResponse;
import com.ecommerce.dto.OrderDTO;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    private Long getUserId(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(u -> u.getId()).orElseThrow();
    }

    @PostMapping("/place")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> placeOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody OrderDTO.PlaceOrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.placeOrder(getUserId(userDetails), request), "Order placed"));
    }

    @PostMapping("/verify-payment")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<OrderDTO>> verifyPayment(
            @RequestBody OrderDTO.PaymentVerifyRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.verifyPaymentAndConfirm(request), "Payment verified"));
    }

    @GetMapping("/my-orders")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> myOrders(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getOrdersByUser(getUserId(userDetails),
                        PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(id)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        orderService.cancelOrder(id, getUserId(userDetails));
        return ResponseEntity.ok(ApiResponse.success(null, "Order cancelled"));
    }

    // Admin endpoints
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) OrderStatus status) {
        Page<OrderDTO> orders = (status != null)
                ? orderService.getOrdersByStatus(status, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                : orderService.getAllOrders(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderDTO>> updateStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status,
            @RequestParam(defaultValue = "Status updated") String message,
            @RequestParam(required = false) String location) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.updateOrderStatus(id, status, message, location)));
    }

    @PatchMapping("/{id}/assign-delivery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderDTO>> assignDelivery(
            @PathVariable Long id,
            @RequestParam Long deliveryPersonId) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.assignDeliveryPerson(id, deliveryPersonId)));
    }
}
