package com.ecommerce.service.impl;

import com.ecommerce.dto.ProductDTO;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.service.FileStorageService;
import com.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;

    @Override
    public ProductDTO createProduct(ProductDTO.CreateProductRequest request, List<MultipartFile> images) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .discountPrice(request.getDiscountPrice())
                .discountPercentage(request.getDiscountPercentage())
                .brand(request.getBrand())
                .gender(request.getGender())
                .material(request.getMaterial())
                .color(request.getColor())
                .featured(request.getFeatured() != null && request.getFeatured())
                .category(category)
                .active(true)
                .build();

        // Add sizes
        if (request.getSizes() != null) {
            List<ProductSize> sizes = request.getSizes().stream().map(s ->
                    ProductSize.builder().size(s.getSize()).stock(s.getStock()).product(product).build()
            ).collect(Collectors.toList());
            product.setSizes(sizes);
        }

        Product saved = productRepository.save(product);

        // Upload images
        if (images != null && !images.isEmpty()) {
            List<ProductImage> productImages = new ArrayList<>();
            for (int i = 0; i < images.size(); i++) {
                String url = fileStorageService.storeFile(images.get(i));
                productImages.add(ProductImage.builder()
                        .imageUrl(url).isPrimary(i == 0).product(saved).build());
            }
            saved.setImages(productImages);
            productRepository.save(saved);
        }

        return mapToDTO(saved);
    }

    @Override
    public ProductDTO updateProduct(Long id, ProductDTO.CreateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setDiscountPrice(request.getDiscountPrice());
        product.setDiscountPercentage(request.getDiscountPercentage());
        product.setBrand(request.getBrand());
        product.setGender(request.getGender());
        product.setMaterial(request.getMaterial());
        product.setColor(request.getColor());
        product.setFeatured(request.getFeatured() != null && request.getFeatured());
        product.setCategory(category);

        if (request.getSizes() != null) {
            product.getSizes().clear();
            request.getSizes().forEach(s -> product.getSizes().add(
                    ProductSize.builder().size(s.getSize()).stock(s.getStock()).product(product).build()
            ));
        }

        return mapToDTO(productRepository.save(product));
    }

    @Override
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setActive(false);
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getProductById(Long id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .map(this::mapToDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getAllProducts(Pageable pageable) {
        return productRepository.findByActiveTrue(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByCategory(Long categoryId, Pageable pageable) {
        return productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> searchProducts(String keyword, Pageable pageable) {
        return productRepository.searchProducts(keyword, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> filterProducts(Long categoryId, String gender, BigDecimal minPrice,
                                            BigDecimal maxPrice, String brand, Pageable pageable) {
        return productRepository.filterProducts(categoryId, gender, minPrice, maxPrice, brand, pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getFeaturedProducts() {
        return productRepository.findByFeaturedTrueAndActiveTrue().stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAllBrands() {
        return productRepository.findAllBrands();
    }

    @Override
    public void addProductImages(Long productId, List<MultipartFile> images) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        images.forEach(img -> {
            String url = fileStorageService.storeFile(img);
            product.getImages().add(
                    ProductImage.builder().imageUrl(url).isPrimary(false).product(product).build());
        });
        productRepository.save(product);
    }

    @Override
    public void updateStock(Long productId, String size, Integer stock) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        product.getSizes().stream()
                .filter(s -> s.getSize().equalsIgnoreCase(size))
                .findFirst()
                .ifPresent(s -> s.setStock(stock));
        productRepository.save(product);
    }

    private ProductDTO mapToDTO(Product p) {
        List<ProductDTO.ProductImageDTO> images = p.getImages().stream()
                .map(i -> ProductDTO.ProductImageDTO.builder()
                        .id(i.getId()).imageUrl(i.getImageUrl()).isPrimary(i.isPrimary()).build())
                .collect(Collectors.toList());

        List<ProductDTO.ProductSizeDTO> sizes = p.getSizes().stream()
                .map(s -> ProductDTO.ProductSizeDTO.builder()
                        .id(s.getId()).size(s.getSize()).stock(s.getStock()).build())
                .collect(Collectors.toList());

        return ProductDTO.builder()
                .id(p.getId()).name(p.getName()).description(p.getDescription())
                .price(p.getPrice()).discountPrice(p.getDiscountPrice())
                .discountPercentage(p.getDiscountPercentage()).brand(p.getBrand())
                .gender(p.getGender()).material(p.getMaterial()).color(p.getColor())
                .active(p.isActive()).featured(p.isFeatured()).rating(p.getRating())
                .reviewCount(p.getReviewCount()).categoryId(p.getCategory().getId())
                .categoryName(p.getCategory().getName()).images(images).sizes(sizes)
                .createdAt(p.getCreatedAt()).build();
    }
}
