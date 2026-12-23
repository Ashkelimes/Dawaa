package com.dawaa.catalog.repository;

import com.dawaa.catalog.model.Drug;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DrugRepository extends JpaRepository<Drug, Long> {

    List<Drug> findByNameContainingIgnoreCase(String name);

    List<Drug> findByCategoryIgnoreCase(String category);

    List<Drug> findByNameContainingIgnoreCaseAndCategoryIgnoreCase(String name, String category);
}
