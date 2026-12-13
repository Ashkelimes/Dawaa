package com.dawaa.catalog.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Drug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String category;
    private Double price;

    @Enumerated(EnumType.STRING)
    private Classification classification;

    // only used for CONTROLLED drugs: maximum quantity per patient in 30 days
    private Integer maxQtyPer30Days;

    private Integer stock;

    public Drug() {
    }

    public Drug(String name, String category, Double price, Classification classification,
                Integer maxQtyPer30Days, Integer stock) {
        this.name = name;
        this.category = category;
        this.price = price;
        this.classification = classification;
        this.maxQtyPer30Days = maxQtyPer30Days;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }
    public Classification getClassification() { return classification; }
    public void setClassification(Classification classification) { this.classification = classification; }
    public Integer getMaxQtyPer30Days() { return maxQtyPer30Days; }
    public void setMaxQtyPer30Days(Integer maxQtyPer30Days) { this.maxQtyPer30Days = maxQtyPer30Days; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
}
