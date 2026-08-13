package com.ecommerce.service;

import com.ecommerce.entity.Category;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import lombok.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

public interface CategoryService {
    CategoryDTO createCategory(CategoryDTO request);
    CategoryDTO updateCategory(Long id, CategoryDTO request);
    void deleteCategory(Long id);
    CategoryDTO getCategoryById(Long id);
    List<CategoryDTO> getAllCategories();
    List<CategoryDTO> getActiveCategories();

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    class CategoryDTO {
        private Long id;
        private String name;
        private String description;
        private String image;
        private Boolean active;
        private long productCount;
    }
}

@Service
@RequiredArgsConstructor
@Transactional
class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    public CategoryDTO createCategory(CategoryDTO request) {
        if (categoryRepository.findByName(request.getName()).isPresent())
            throw new BadRequestException("Category already exists: " + request.getName());
        Category cat = Category.builder()
                .name(request.getName()).description(request.getDescription())
                .image(request.getImage()).active(true).build();
        return mapToDTO(categoryRepository.save(cat));
    }

    @Override
    public CategoryDTO updateCategory(Long id, CategoryDTO request) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        cat.setName(request.getName());
        cat.setDescription(request.getDescription());
        cat.setImage(request.getImage());
        cat.setActive(request.getActive() != null && request.getActive());
        return mapToDTO(categoryRepository.save(cat));
    }

    @Override
    public void deleteCategory(Long id) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        cat.setActive(false);
        categoryRepository.save(cat);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDTO getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .map(this::mapToDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> getAllCategories() {
        return categoryRepository.findAll().stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> getActiveCategories() {
        return categoryRepository.findByActiveTrue().stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    private CategoryDTO mapToDTO(Category c) {
        return CategoryDTO.builder()
                .id(c.getId()).name(c.getName()).description(c.getDescription())
                .image(c.getImage()).active(c.isActive())
                .productCount(c.getProducts().stream().filter(p -> p.isActive()).count())
                .build();
    }
}
