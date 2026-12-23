package com.dawaa.prescription.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** TEMPORARY: the shared AuditRecord will live in dawaa-common (Member 1). Append-only. */
@Entity
public class AuditRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String actor;
    private String role;
    private String action;
    private String target;
    private LocalDateTime timestamp;

    public AuditRecord() {
    }

    public AuditRecord(String actor, String role, String action, String target, LocalDateTime timestamp) {
        this.actor = actor;
        this.role = role;
        this.action = action;
        this.target = target;
        this.timestamp = timestamp;
    }

    public Long getId() { return id; }
    public String getActor() { return actor; }
    public String getRole() { return role; }
    public String getAction() { return action; }
    public String getTarget() { return target; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
