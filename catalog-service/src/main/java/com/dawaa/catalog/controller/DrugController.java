package com.dawaa.catalog.controller;

import com.dawaa.catalog.model.Drug;
import com.dawaa.catalog.service.DrugService;
import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/drugs")
public class DrugController {

    private final DrugService drugService;

    public DrugController(DrugService drugService) {
        this.drugService = drugService;
    }

    @GetMapping
    public List<Drug> search(@RequestParam(required = false) String name,
                             @RequestParam(required = false) String category) {
        return drugService.search(name, category);
    }

    @GetMapping("/{id}")
    public Drug get(@PathVariable Long id) {
        return drugService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresRole(Role.ADMIN)
    public Drug create(@RequestBody Drug drug) {
        return drugService.create(drug);
    }

    @PutMapping("/{id}")
    @RequiresRole(Role.ADMIN)
    public Drug update(@PathVariable Long id, @RequestBody Drug drug) {
        return drugService.update(id, drug);
    }

    @PutMapping("/{id}/stock")
    @RequiresRole(Role.ADMIN)
    public Drug setStock(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer quantity = body.get("quantity");
        if (quantity == null) {
            throw new IllegalArgumentException("quantity is required");
        }
        return drugService.setStock(id, quantity);
    }
}
