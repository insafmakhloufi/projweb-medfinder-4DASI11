package com.medfinder.medicine.repository;

import com.medfinder.medicine.entity.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** EntityGraph : charge la catégorie dans la même requête SQL. */
public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    /** Recherche par nom ou principe actif ; text est déjà en minuscules, "" = tout. */
    @EntityGraph(attributePaths = "category")
    @Query("select m from Medicine m where lower(m.name) like concat('%', :text, '%') "
            + "or lower(m.activeIngredient) like concat('%', :text, '%')")
    Page<Medicine> search(@Param("text") String text, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("select m from Medicine m where m.category.id = :categoryId "
            + "and (lower(m.name) like concat('%', :text, '%') "
            + "or lower(m.activeIngredient) like concat('%', :text, '%'))")
    Page<Medicine> searchInCategory(@Param("text") String text, @Param("categoryId") Long categoryId,
                                    Pageable pageable);

    /** Génériques : même principe actif, sauf le médicament lui-même. */
    @EntityGraph(attributePaths = "category")
    List<Medicine> findByActiveIngredientIgnoreCaseAndIdNotOrderByPrice(String activeIngredient, Long id);

    Optional<Medicine> findByNameIgnoreCase(String name);

    boolean existsByCategoryId(Long categoryId);
}
