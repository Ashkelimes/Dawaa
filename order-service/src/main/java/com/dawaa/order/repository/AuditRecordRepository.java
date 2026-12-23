package com.dawaa.order.repository;

import com.dawaa.common.audit.AuditRecord;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface AuditRecordRepository extends Repository<AuditRecord, Long> {

    AuditRecord save(AuditRecord record);

    List<AuditRecord> findAllByOrderByTimestampDesc();
}
