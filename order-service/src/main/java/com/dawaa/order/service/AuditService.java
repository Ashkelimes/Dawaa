package com.dawaa.order.service;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.audit.AuditRecord;
import com.dawaa.order.repository.AuditRecordRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditService {

    private final AuditRecordRepository auditRecordRepository;

    public AuditService(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @RequiresRole(Role.ADMIN)
    public List<AuditRecord> find(LocalDate from, LocalDate to, String action) {
        List<AuditRecord> result = new ArrayList<>();
        for (AuditRecord record : auditRecordRepository.findAllByOrderByTimestampDesc()) {
            LocalDate day = LocalDate.ofInstant(record.getTimestamp(), ZoneId.systemDefault());
            if (from != null && day.isBefore(from)) {
                continue;
            }
            if (to != null && day.isAfter(to)) {
                continue;
            }
            if (action != null && !action.isBlank() && !record.getAction().equalsIgnoreCase(action)) {
                continue;
            }
            result.add(record);
        }
        return result;
    }
}
