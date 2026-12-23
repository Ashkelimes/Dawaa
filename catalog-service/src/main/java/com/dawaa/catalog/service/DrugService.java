package com.dawaa.catalog.service;

import com.dawaa.catalog.exception.ApiException;
import com.dawaa.catalog.model.Classification;
import com.dawaa.catalog.model.Drug;
import com.dawaa.catalog.repository.DrugRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DrugService {

    private final DrugRepository drugRepository;

    public DrugService(DrugRepository drugRepository) {
        this.drugRepository = drugRepository;
    }

    public List<Drug> search(String name, String category) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasCategory = category != null && !category.isBlank();
        if (hasName && hasCategory) {
            return drugRepository.findByNameContainingIgnoreCaseAndCategoryIgnoreCase(name, category);
        }
        if (hasName) {
            return drugRepository.findByNameContainingIgnoreCase(name);
        }
        if (hasCategory) {
            return drugRepository.findByCategoryIgnoreCase(category);
        }
        return drugRepository.findAll();
    }

    public Drug get(Long id) {
        return drugRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Drug " + id + " not found"));
    }

    @Transactional
    public Drug create(Drug drug) {
        validate(drug);
        drug.setId(null);
        return drugRepository.save(drug);
    }

    @Transactional
    public Drug update(Long id, Drug changes) {
        validate(changes);
        Drug drug = get(id);
        drug.setName(changes.getName());
        drug.setCategory(changes.getCategory());
        drug.setPrice(changes.getPrice());
        drug.setClassification(changes.getClassification());
        drug.setMaxQtyPer30Days(changes.getMaxQtyPer30Days());
        if (changes.getStock() != null) {
            drug.setStock(changes.getStock());
        }
        return drugRepository.save(drug);
    }

    @Transactional
    public Drug setStock(Long id, int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        Drug drug = get(id);
        drug.setStock(quantity);
        return drugRepository.save(drug);
    }

    private void validate(Drug drug) {
        if (drug.getName() == null || drug.getName().isBlank()) {
            throw new IllegalArgumentException("Drug name is required");
        }
        if (drug.getPrice() == null || drug.getPrice() < 0) {
            throw new IllegalArgumentException("Price must be zero or more");
        }
        if (drug.getClassification() == null) {
            throw new IllegalArgumentException("Classification is required (OTC, PRESCRIPTION_ONLY or CONTROLLED)");
        }
        if (drug.getStock() != null && drug.getStock() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        if (drug.getClassification() == Classification.CONTROLLED
                && (drug.getMaxQtyPer30Days() == null || drug.getMaxQtyPer30Days() <= 0)) {
            throw new IllegalArgumentException("A controlled drug needs a maximum quantity per 30 days");
        }
        if (drug.getClassification() != Classification.CONTROLLED) {
            drug.setMaxQtyPer30Days(null);
        }
        if (drug.getStock() == null) {
            drug.setStock(0);
        }
    }
}
