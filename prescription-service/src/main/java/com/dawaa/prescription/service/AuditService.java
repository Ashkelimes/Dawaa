package com.dawaa.prescription.service;

import com.dawaa.prescription.model.AuditRecord;
import com.dawaa.prescription.repository.AuditRecordRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class AuditService {

    private final AuditRecordRepository repository;

    public AuditService(AuditRecordRepository repository) {
        this.repository = repository;
    }

    public AuditRecord record(String actor, String role, String action, String target) {
        return repository.save(new AuditRecord(actor, role, action, target, LocalDateTime.now()));
    }

    /** ADM-3: filter by date range and action, newest first. */
    public List<AuditRecord> find(LocalDate from, LocalDate to, String action) {
        return repository.findAll().stream()
                .filter(r -> from == null || !r.getTimestamp().toLocalDate().isBefore(from))
                .filter(r -> to == null || !r.getTimestamp().toLocalDate().isAfter(to))
                .filter(r -> action == null || action.isBlank() || r.getAction().equalsIgnoreCase(action))
                .sorted(Comparator.comparing(AuditRecord::getTimestamp).reversed())
                .toList();
    }
}
