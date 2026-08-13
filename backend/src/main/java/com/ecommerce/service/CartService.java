package com.ecommerce.service;

import com.ecommerce.dto.CartDTO;

public interface CartService {
    CartDTO getCart(Long userId, String sessionId);
    CartDTO addToCart(Long userId, CartDTO.AddToCartRequest request);
    CartDTO updateCartItem(Long userId, String sessionId, Long itemId, Integer quantity);
    CartDTO removeFromCart(Long userId, String sessionId, Long itemId);
    void clearCart(Long userId, String sessionId);
    CartDTO mergeGuestCart(Long userId, String sessionId);
}
