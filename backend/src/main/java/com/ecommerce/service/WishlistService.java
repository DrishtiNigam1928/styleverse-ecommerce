package com.ecommerce.service;

import com.ecommerce.dto.ProductDTO;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import lombok.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

// ─────────────────────────── WISHLIST ───────────────────────────
public interface WishlistService {
    List<ProductDTO> getWishlist(Long userId);
    void addToWishlist(Long userId, Long productId);
    void removeFromWishlist(Long userId, Long productId);
    boolean isInWishlist(Long userId, Long productId);
}

@Service
@RequiredArgsConstructor
@Transactional
class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getWishlist(Long userId) {
        return wishlistRepository.findByUserId(userId).stream()
                .map(item -> mapProduct(item.getProduct()))
                .collect(Collectors.toList());
    }

    @Override
    public void addToWishlist(Long userId, Long productId) {
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId))
            throw new BadRequestException("Product already in wishlist");
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Product product = productRepository.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        wishlistRepository.save(WishlistItem.builder().user(user).product(product).build());
    }

    @Override
    public void removeFromWishlist(Long userId, Long productId) {
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInWishlist(Long userId, Long productId) {
        return wishlistRepository.existsByUserIdAndProductId(userId, productId);
    }

    private ProductDTO mapProduct(Product p) {
        String img = p.getImages().stream().filter(ProductImage::isPrimary).findFirst()
                .map(ProductImage::getImageUrl).orElse("");
        return ProductDTO.builder()
                .id(p.getId()).name(p.getName()).price(p.getPrice())
                .discountPrice(p.getDiscountPrice()).brand(p.getBrand())
                .rating(p.getRating()).reviewCount(p.getReviewCount())
                .images(List.of(ProductDTO.ProductImageDTO.builder().imageUrl(img).isPrimary(true).build()))
                .build();
    }
}
