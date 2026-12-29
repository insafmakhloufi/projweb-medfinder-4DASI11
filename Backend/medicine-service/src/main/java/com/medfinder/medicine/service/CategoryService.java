package com.medfinder.medicine.service;

import com.medfinder.medicine.dto.CategoryRequest;
import com.medfinder.medicine.dto.CategoryResponse;
import com.medfinder.medicine.entity.Category;
import com.medfinder.medicine.exception.ConflictException;
import com.medfinder.medicine.exception.NotFoundException;
import com.medfinder.medicine.repository.CategoryRepository;
import com.medfinder.medicine.repository.MedicineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final MedicineRepository medicineRepository;

    public CategoryService(CategoryRepository categoryRepository, MedicineRepository medicineRepository) {
        this.categoryRepository = categoryRepository;
        this.medicineRepository = medicineRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAllByOrderByName().stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(getOrThrow(id));
    }

    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        checkNameIsFree(name, null);
        return CategoryResponse.from(categoryRepository.saveAndFlush(new Category(name)));
    }

    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getOrThrow(id);
        String name = request.name().trim();
        checkNameIsFree(name, id);
        category.setName(name);
        return CategoryResponse.from(categoryRepository.saveAndFlush(category));
    }

    /** Une catégorie qui contient des médicaments ne peut pas être supprimée. */
    public void delete(Long id) {
        Category category = getOrThrow(id);
        if (medicineRepository.existsByCategoryId(id)) {
            throw new ConflictException("La catégorie " + category.getName() + " contient des médicaments.");
        }
        categoryRepository.delete(category);
    }

    public Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable : id=" + id));
    }

    /** id : la catégorie en cours de modification, null pour une création. */
    private void checkNameIsFree(String name, Long id) {
        categoryRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("La catégorie " + name + " existe déjà.");
                });
    }
}
