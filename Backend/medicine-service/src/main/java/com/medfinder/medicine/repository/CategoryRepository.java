package com.medfinder.medicine.repository;

import com.medfinder.medicine.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByName();

    Optional<Category> findByNameIgnoreCase(String name);
}
