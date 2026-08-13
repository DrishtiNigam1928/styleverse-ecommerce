package com.ecommerce.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CartDTO {
    private Long id;
    private List<CartItemDTO> items;
    private BigDecimal totalAmount;
    private Integer totalItems;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CartItemDTO {
        private Long id;
        private Long productId;
        private String productName;
        private String productImage;
        private String size;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal totalPrice;
        private Integer availableStock;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AddToCartRequest {
        private Long productId;
        private String size;
        private Integer quantity;
        private String sessionId; // for guest users
    }
}
