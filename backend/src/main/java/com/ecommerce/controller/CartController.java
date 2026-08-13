package com.ecommerce.controller;

import com.ecommerce.dto.ApiResponse;
import com.ecommerce.dto.CartDTO;
import com.ecommerce.entity.User;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final UserRepository userRepository;

    private Long getUserId(UserDetails userDetails) {
        if (userDetails == null) return null;
        return userRepository.findByEmail(userDetails.getUsername())
                .map(User::getId)
                .orElse(null);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartDTO>> getCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String sessionId) {
        Long userId = getUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(userId, sessionId)));
    }

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<CartDTO>> addToCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody CartDTO.AddToCartRequest request) {
        Long userId = getUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(cartService.addToCart(userId, request)));
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartDTO>> updateItem(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long itemId,
            @RequestParam Integer quantity,
            @RequestParam(required = false) String sessionId) {
        Long userId = getUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(
                cartService.updateCartItem(userId, sessionId, itemId, quantity)));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartDTO>> removeItem(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long itemId,
            @RequestParam(required = false) String sessionId) {
        Long userId = getUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(
                cartService.removeFromCart(userId, sessionId, itemId)));
    }

    @DeleteMapping("/clear")
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String sessionId) {
        Long userId = getUserId(userDetails);
        cartService.clearCart(userId, sessionId);
        return ResponseEntity.ok(ApiResponse.success(null, "Cart cleared"));
    }

    @PostMapping("/merge")
    public ResponseEntity<ApiResponse<CartDTO>> mergeCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String sessionId) {
        Long userId = getUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(cartService.mergeGuestCart(userId, sessionId)));
    }
}
