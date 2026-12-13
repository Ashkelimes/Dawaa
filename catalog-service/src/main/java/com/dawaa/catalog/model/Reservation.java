package com.dawaa.catalog.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** One reserved line of an order. Kept so the reservation can be released later. */
@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String orderRef;
    private Long drugId;
    private Integer quantity;
    private boolean released;

    public Reservation() {
    }

    public Reservation(String orderRef, Long drugId, Integer quantity) {
        this.orderRef = orderRef;
        this.drugId = drugId;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public String getOrderRef() { return orderRef; }
    public Long getDrugId() { return drugId; }
    public Integer getQuantity() { return quantity; }
    public boolean isReleased() { return released; }
    public void setReleased(boolean released) { this.released = released; }
}
