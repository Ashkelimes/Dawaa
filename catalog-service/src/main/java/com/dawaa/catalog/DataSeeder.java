package com.dawaa.catalog;

import com.dawaa.catalog.model.Classification;
import com.dawaa.catalog.model.Drug;
import com.dawaa.catalog.repository.DrugRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Demo data so the catalog is not empty on first start (not used by tests). */
@Configuration
@Profile("!test")
public class DataSeeder {

    @Bean
    CommandLineRunner seed(DrugRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.save(new Drug("Panadol 500mg", "Pain relief", 35.0, Classification.OTC, null, 200));
            repository.save(new Drug("Vitamin C 1000mg", "Vitamins", 60.0, Classification.OTC, null, 150));
            repository.save(new Drug("Augmentin 1g", "Antibiotics", 120.0, Classification.PRESCRIPTION_ONLY, null, 80));
            repository.save(new Drug("Concor 5mg", "Heart", 95.0, Classification.PRESCRIPTION_ONLY, null, 60));
            repository.save(new Drug("Tramadol 50mg", "Pain relief", 150.0, Classification.CONTROLLED, 20, 40));
            repository.save(new Drug("Xanax 0.5mg", "Anxiety", 110.0, Classification.CONTROLLED, 30, 25));
        };
    }
}
