package com.dawaa.prescription.dto;

import java.time.LocalDate;
import java.util.Set;

public class ApproveRequest {
    private Set<Long> drugIds;
    private LocalDate validUntil;

    public Set<Long> getDrugIds() { return drugIds; }
    public void setDrugIds(Set<Long> drugIds) { this.drugIds = drugIds; }
    public LocalDate getValidUntil() { return validUntil; }
    public void setValidUntil(LocalDate validUntil) { this.validUntil = validUntil; }
}
