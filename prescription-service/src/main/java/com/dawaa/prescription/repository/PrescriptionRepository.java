package com.dawaa.prescription.repository;

import com.dawaa.prescription.model.Prescription;
import com.dawaa.prescription.model.PrescriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByCustomerIdOrderByUploadedAtDesc(Long customerId);

    List<Prescription> findByStatusOrderByUploadedAtAsc(PrescriptionStatus status);

    List<Prescription> findByCustomerIdAndStatus(Long customerId, PrescriptionStatus status);
}
