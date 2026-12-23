package com.dawaa.prescription.repository;

import com.dawaa.prescription.model.AuditRecord;
import org.springframework.data.repository.Repository;

import java.util.List;

/** Only save and read: the API offers no update or delete (NFR-05). */
public interface AuditRecordRepository extends Repository<AuditRecord, Long> {

    AuditRecord save(AuditRecord record);

    List<AuditRecord> findAll();
}
