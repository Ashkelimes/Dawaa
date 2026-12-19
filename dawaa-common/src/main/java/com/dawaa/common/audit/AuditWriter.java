package com.dawaa.common.audit;

public interface AuditWriter {

    void append(AuditRecord record);
}
