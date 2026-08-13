package com.ecommerce.service.impl;

import com.ecommerce.dto.CartDTO;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    public CartDTO getCart(Long userId, String sessionId) {
        Cart cart = findOrCreateCart(userId, sessionId);
        return mapToDTO(cart);
    }

    @Override
    public CartDTO addToCart(Long userId, CartDTO.AddToCartRequest request) {
        Cart cart = findOrCreateCart(userId, request.getSessionId());
        if (cart.getItems() == null) cart.setItems(new ArrayList<>());

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        List<ProductSize> sizes = product.getSizes();
        if (sizes == null || sizes.isEmpty())
            throw new BadRequestException("No sizes available for this product");

        ProductSize productSize = sizes.stream()
                .filter(s -> s.getSize().equalsIgnoreCase(request.getSize()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Size not available: " + request.getSize()));

        if (productSize.getStock() < request.getQuantity())
            throw new BadRequestException("Insufficient stock. Available: " + productSize.getStock());

        Optional<CartItem> existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(request.getProductId())
                          && i.getSize().equalsIgnoreCase(request.getSize()))
                .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            int newQty = item.getQuantity() + request.getQuantity();
            if (newQty > productSize.getStock())
                throw new BadRequestException("Cannot add more. Available stock: " + productSize.getStock());
            item.setQuantity(newQty);
            item.setTotalPrice(item.getPrice().multiply(BigDecimal.valueOf(newQty)));
        } else {
            BigDecimal price = product.getDiscountPrice() != null ? product.getDiscountPrice() : product.getPrice();
            BigDecimal totalPrice = price.multiply(BigDecimal.valueOf(request.getQuantity()));
            CartItem item = CartItem.builder()
                    .cart(cart).product(product).size(request.getSize())
                    .quantity(request.getQuantity()).price(price).totalPrice(totalPrice)
                    .build();
            cart.getItems().add(item);
        }

        return mapToDTO(cartRepository.save(cart));
    }

    @Override
    public CartDTO updateCartItem(Long userId, String sessionId, Long itemId, Integer quantity) {
        Cart cart = findOrCreateCart(userId, sessionId);
        if (cart.getItems() == null) cart.setItems(new ArrayList<>());

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        if (quantity <= 0) {
            cart.getItems().remove(item);
        } else {
            if (item.getProduct().getSizes() != null) {
                item.getProduct().getSizes().stream()
                        .filter(s -> s.getSize().equalsIgnoreCase(item.getSize()))
                        .findFirst().ifPresent(ps -> {
                            if (quantity > ps.getStock())
                                throw new BadRequestException("Insufficient stock. Available: " + ps.getStock());
                        });
            }
            item.setQuantity(quantity);
            item.setTotalPrice(item.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
        return mapToDTO(cartRepository.save(cart));
    }

    @Override
    public CartDTO removeFromCart(Long userId, String sessionId, Long itemId) {
        Cart cart = findOrCreateCart(userId, sessionId);
        if (cart.getItems() != null) cart.getItems().removeIf(i -> i.getId().equals(itemId));
        return mapToDTO(cartRepository.save(cart));
    }

    @Override
    public void clearCart(Long userId, String sessionId) {
        Cart cart = findOrCreateCart(userId, sessionId);
        if (cart.getItems() != null) cart.getItems().clear();
        cartRepository.save(cart);
    }

    @Override
    public CartDTO mergeGuestCart(Long userId, String sessionId) {
        Optional<Cart> guestCartOpt = cartRepository.findBySessionId(sessionId);
        if (guestCartOpt.isEmpty()) return getCart(userId, null);

        Cart guestCart = guestCartOpt.get();
        Cart userCart = findOrCreateCart(userId, null);
        if (userCart.getItems() == null) userCart.setItems(new ArrayList<>());
        if (guestCart.getItems() == null) guestCart.setItems(new ArrayList<>());

        guestCart.getItems().forEach(guestItem -> {
            Optional<CartItem> existing = userCart.getItems().stream()
                    .filter(i -> i.getProduct().getId().equals(guestItem.getProduct().getId())
                              && i.getSize().equalsIgnoreCase(guestItem.getSize()))
                    .findFirst();
            if (existing.isPresent()) {
                CartItem ex = existing.get();
                ex.setQuantity(ex.getQuantity() + guestItem.getQuantity());
                ex.setTotalPrice(ex.getPrice().multiply(BigDecimal.valueOf(ex.getQuantity())));
            } else {
                BigDecimal price = guestItem.getPrice();
                CartItem newItem = CartItem.builder()
                        .cart(userCart).product(guestItem.getProduct())
                        .size(guestItem.getSize()).quantity(guestItem.getQuantity())
                        .price(price).totalPrice(price.multiply(BigDecimal.valueOf(guestItem.getQuantity())))
                        .build();
                userCart.getItems().add(newItem);
            }
        });

        cartRepository.delete(guestCart);
        return mapToDTO(cartRepository.save(userCart));
    }

    private Cart findOrCreateCart(Long userId, String sessionId) {
        if (userId != null) {
            return cartRepository.findByUserId(userId).orElseGet(() -> {
                User user = userRepository.findById(userId)
                        .orElseThrow(() -> new ResourceNotFoundException("User", userId));
                return cartRepository.save(Cart.builder().user(user).items(new ArrayList<>()).build());
            });
        } else {
            return cartRepository.findBySessionId(sessionId).orElseGet(() ->
                    cartRepository.save(Cart.builder().sessionId(sessionId).items(new ArrayList<>()).build()));
        }
    }

    private CartDTO mapToDTO(Cart cart) {
        List<CartItem> cartItems = cart.getItems() != null ? cart.getItems() : new ArrayList<>();

        List<CartDTO.CartItemDTO> items = cartItems.stream().map(item -> {
            BigDecimal totalPrice = item.getTotalPrice() != null
                    ? item.getTotalPrice()
                    : item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));

            String imageUrl = "";
            if (item.getProduct().getImages() != null && !item.getProduct().getImages().isEmpty()) {
                imageUrl = item.getProduct().getImages().stream()
                        .filter(ProductImage::isPrimary).findFirst()
                        .map(ProductImage::getImageUrl)
                        .orElse(item.getProduct().getImages().get(0).getImageUrl());
            }

            Integer stock = 0;
            if (item.getProduct().getSizes() != null) {
                stock = item.getProduct().getSizes().stream()
                        .filter(s -> s.getSize().equalsIgnoreCase(item.getSize()))
                        .findFirst().map(ProductSize::getStock).orElse(0);
            }

            return CartDTO.CartItemDTO.builder()
                    .id(item.getId()).productId(item.getProduct().getId())
                    .productName(item.getProduct().getName()).productImage(imageUrl)
                    .size(item.getSize()).quantity(item.getQuantity())
                    .price(item.getPrice()).totalPrice(totalPrice).availableStock(stock)
                    .build();
        }).collect(Collectors.toList());

        BigDecimal total = items.stream().map(CartDTO.CartItemDTO::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartDTO.builder().id(cart.getId()).items(items)
                .totalAmount(total).totalItems(items.size()).build();
    }
}
