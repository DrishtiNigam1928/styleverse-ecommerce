package com.ecommerce.service;

import com.ecommerce.dto.ProductDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    ProductDTO createProduct(ProductDTO.CreateProductRequest request, List<MultipartFile> images);
    ProductDTO updateProduct(Long id, ProductDTO.CreateProductRequest request);
    void deleteProduct(Long id);
    ProductDTO getProductById(Long id);
    Page<ProductDTO> getAllProducts(Pageable pageable);
    Page<ProductDTO> getProductsByCategory(Long categoryId, Pageable pageable);
    Page<ProductDTO> searchProducts(String keyword, Pageable pageable);
    Page<ProductDTO> filterProducts(Long categoryId, String gender, BigDecimal minPrice,
                                    BigDecimal maxPrice, String brand, Pageable pageable);
    List<ProductDTO> getFeaturedProducts();
    List<String> getAllBrands();
    void addProductImages(Long productId, List<MultipartFile> images);
    void updateStock(Long productId, String size, Integer stock);
}
