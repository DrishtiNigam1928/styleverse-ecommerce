package com.ecommerce.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductDTO {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal discountPrice;
    private Integer discountPercentage;
    private String brand;
    private String gender;
    private String material;
    private String color;
    private Boolean active;
    private Boolean featured;
    private Double rating;
    private Integer reviewCount;
    private Long categoryId;
    private String categoryName;
    private List<ProductImageDTO> images;
    private List<ProductSizeDTO> sizes;
    private LocalDateTime createdAt;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProductImageDTO {
        private Long id;
        private String imageUrl;
        private Boolean isPrimary;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProductSizeDTO {
        private Long id;
        private String size;
        private Integer stock;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateProductRequest {
        private String name;
        private String description;
        private BigDecimal price;
        private BigDecimal discountPrice;
        private Integer discountPercentage;
        private String brand;
        private String gender;
        private String material;
        private String color;
        private Boolean featured;
        private Long categoryId;
        private List<ProductSizeDTO> sizes;
    }
}
