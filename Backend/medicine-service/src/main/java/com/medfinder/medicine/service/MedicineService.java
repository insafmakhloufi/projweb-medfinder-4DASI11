package com.medfinder.medicine.service;

import com.medfinder.medicine.dto.MedicineRequest;
import com.medfinder.medicine.dto.MedicineResponse;
import com.medfinder.medicine.dto.PageResponse;
import com.medfinder.medicine.entity.Medicine;
import com.medfinder.medicine.exception.ConflictException;
import com.medfinder.medicine.exception.NotFoundException;
import com.medfinder.medicine.repository.MedicineRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class MedicineService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MedicineRepository medicineRepository;
    private final CategoryService categoryService;

    public MedicineService(MedicineRepository medicineRepository, CategoryService categoryService) {
        this.medicineRepository = medicineRepository;
        this.categoryService = categoryService;
    }

    /** Recherche par nom ou principe actif, avec un filtre facultatif par catégorie. */
    @Transactional(readOnly = true)
    public PageResponse<MedicineResponse> search(String q, Long categoryId, int page, int size) {
        String text = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("name"));
        Page<Medicine> result = categoryId == null
                ? medicineRepository.search(text, pageable)
                : medicineRepository.searchInCategory(text, categoryId, pageable);
        return PageResponse.from(result.map(MedicineResponse::from));
    }

    @Transactional(readOnly = true)
    public MedicineResponse findById(Long id) {
        return MedicineResponse.from(getOrThrow(id));
    }

    /** Génériques : les autres médicaments avec le même principe actif, du moins cher au plus cher. */
    @Transactional(readOnly = true)
    public List<MedicineResponse> findAlternatives(Long id) {
        Medicine medicine = getOrThrow(id);
        return medicineRepository
                .findByActiveIngredientIgnoreCaseAndIdNotOrderByPrice(medicine.getActiveIngredient(), id)
                .stream().map(MedicineResponse::from).toList();
    }

    public MedicineResponse create(MedicineRequest request) {
        return save(new Medicine(), request);
    }

    public MedicineResponse update(Long id, MedicineRequest request) {
        return save(getOrThrow(id), request);
    }

    public void delete(Long id) {
        medicineRepository.delete(getOrThrow(id));
    }

    private MedicineResponse save(Medicine medicine, MedicineRequest request) {
        String name = request.name().trim();
        checkNameIsFree(name, medicine.getId());
        medicine.setCategory(categoryService.getOrThrow(request.categoryId()));
        medicine.setName(name);
        medicine.setActiveIngredient(request.activeIngredient().trim());
        medicine.setDosage(request.dosage().trim());
        medicine.setForm(request.form());
        medicine.setManufacturer(request.manufacturer().trim());
        medicine.setPrice(request.price());
        medicine.setPrescriptionRequired(request.prescriptionRequired());
        return MedicineResponse.from(medicineRepository.saveAndFlush(medicine));
    }

    /** id : le médicament en cours de modification, null pour une création. */
    private void checkNameIsFree(String name, Long id) {
        medicineRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Le médicament " + name + " existe déjà.");
                });
    }

    private Medicine getOrThrow(Long id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Médicament introuvable : id=" + id));
    }
}
