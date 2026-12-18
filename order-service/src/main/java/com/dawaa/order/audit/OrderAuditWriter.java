package com.dawaa.order.audit;

import com.dawaa.common.audit.AuditRecord;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.order.repository.AuditRecordRepository;
import org.springframework.stereotype.Component;

@Component
public class OrderAuditWriter implements AuditWriter {

    private final AuditRecordRepository auditRecordRepository;

    public OrderAuditWriter(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @Override
    public void append(AuditRecord record) {
        auditRecordRepository.save(record);
    }
}
