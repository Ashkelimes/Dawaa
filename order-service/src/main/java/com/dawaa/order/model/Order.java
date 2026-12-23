package com.dawaa.order.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String orderRef;

    private Long customerId;
    private String deliveryAddress;
    private BigDecimal totalAmount;
    private String paymentRef;
    private LocalDateTime createdAt;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private List<OrderItem> items = new ArrayList<>();

    public Order() {
    }

    public Order(String orderRef, Long customerId, String deliveryAddress, BigDecimal totalAmount,
                 String paymentRef, LocalDateTime createdAt) {
        this.orderRef = orderRef;
        this.customerId = customerId;
        this.deliveryAddress = deliveryAddress;
        this.totalAmount = totalAmount;
        this.paymentRef = paymentRef;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getOrderRef() { return orderRef; }
    public Long getCustomerId() { return customerId; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getPaymentRef() { return paymentRef; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }
}
