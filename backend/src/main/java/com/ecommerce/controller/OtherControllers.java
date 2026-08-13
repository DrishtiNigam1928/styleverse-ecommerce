package com.ecommerce.controller;

import com.ecommerce.dto.ApiResponse;
import com.ecommerce.dto.ProductDTO;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.CategoryService;
import com.ecommerce.service.ReviewService;
import com.ecommerce.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// ─────────────── CATEGORY CONTROLLER ───────────────
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryService.CategoryDTO>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getActiveCategories()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryService.CategoryDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getCategoryById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryService.CategoryDTO>> create(
            @RequestBody CategoryService.CategoryDTO request) {
        return ResponseEntity.ok(ApiResponse.success(
                categoryService.createCategory(request), "Category created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryService.CategoryDTO>> update(
            @PathVariable Long id, @RequestBody CategoryService.CategoryDTO request) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.updateCategory(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Category deleted"));
    }
}

// ─────────────── WISHLIST CONTROLLER ───────────────
@RestController
@RequestMapping("/wishlist")
@RequiredArgsConstructor
class WishlistController {

    private final WishlistService wishlistService;
    private final UserRepository userRepository;

    private Long getUserId(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(u -> u.getId()).orElseThrow();
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<ProductDTO>>> getWishlist(
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.success(wishlistService.getWishlist(getUserId(ud))));
    }

    @PostMapping("/{productId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> add(
            @PathVariable Long productId, @AuthenticationPrincipal UserDetails ud) {
        Long userId = getUserId(ud);
        // If already in wishlist, just return success (don't throw error)
        if (!wishlistService.isInWishlist(userId, productId)) {
            wishlistService.addToWishlist(userId, productId);
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Added to wishlist"));
    }

    @DeleteMapping("/{productId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> remove(
            @PathVariable Long productId, @AuthenticationPrincipal UserDetails ud) {
        wishlistService.removeFromWishlist(getUserId(ud), productId);
        return ResponseEntity.ok(ApiResponse.success(null, "Removed from wishlist"));
    }

    @GetMapping("/{productId}/check")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> check(
            @PathVariable Long productId, @AuthenticationPrincipal UserDetails ud) {
        boolean inWishlist = wishlistService.isInWishlist(getUserId(ud), productId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("inWishlist", inWishlist)));
    }
}

// ─────────────── REVIEW CONTROLLER ───────────────
@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
class ReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    private Long getUserId(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(u -> u.getId()).orElseThrow();
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<ReviewService.ReviewDTO>>> getProductReviews(
            @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getProductReviews(productId)));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()") // Fixed: was hasRole('CUSTOMER') - now any logged in user can review
    public ResponseEntity<ApiResponse<ReviewService.ReviewDTO>> addReview(
            @AuthenticationPrincipal UserDetails ud,
            @RequestBody ReviewService.ReviewDTO request) {
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.addReview(getUserId(ud), request), "Review submitted"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        reviewService.deleteReview(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Review deleted"));
    }
}
