package com.ecommerce.controller;

import com.ecommerce.dto.ApiResponse;
import com.ecommerce.dto.OrderDTO;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/delivery")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DELIVERY_PERSON')")
public class DeliveryController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    private Long getUserId(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(u -> u.getId()).orElseThrow();
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getMyOrders(
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getDeliveryPersonOrders(getUserId(ud))));
    }

    @PatchMapping("/orders/{orderId}/location")
    public ResponseEntity<ApiResponse<OrderDTO>> updateLocation(
            @PathVariable Long orderId,
            @RequestBody Map<String, Object> payload) {
        Double lat = Double.valueOf(payload.get("latitude").toString());
        Double lng = Double.valueOf(payload.get("longitude").toString());
        String location = payload.getOrDefault("location", "").toString();
        return ResponseEntity.ok(ApiResponse.success(
                orderService.updateDeliveryLocation(orderId, lat, lng, location)));
    }

    @PatchMapping("/orders/{orderId}/status")
    public ResponseEntity<ApiResponse<OrderDTO>> updateStatus(
            @PathVariable Long orderId,
            @RequestParam com.ecommerce.enums.OrderStatus status,
            @RequestParam(defaultValue = "Status updated") String message) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.updateOrderStatus(orderId, status, message, null)));
    }
}
