package com.dawaa.common.audit;

import com.dawaa.common.annotation.Role;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "audit_records")
public class AuditRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private Role role;

    @Column(nullable = false, updatable = false)
    private String action;

    @Column(nullable = false, updatable = false)
    private String target;

    @Column(nullable = false, updatable = false)
    private Instant timestamp;

    protected AuditRecord() {
    }

    public AuditRecord(
            String actor,
            Role role,
            String action,
            String target,
            Instant timestamp
    ) {
        this.actor = actor;
        this.role = role;
        this.action = action;
        this.target = target;
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public String getActor() {
        return actor;
    }

    public Role getRole() {
        return role;
    }

    public String getAction() {
        return action;
    }

    public String getTarget() {
        return target;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
