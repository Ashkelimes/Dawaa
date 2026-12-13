package com.dawaa.prescription.service;

import com.dawaa.common.annotation.ComplianceAudit;
import com.dawaa.prescription.exception.ApiException;
import com.dawaa.prescription.model.Prescription;
import com.dawaa.prescription.model.PrescriptionStatus;
import com.dawaa.prescription.repository.PrescriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PrescriptionService {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "application/pdf", ".pdf");

    private final PrescriptionRepository repository;
    private final Path uploadDir;

    public PrescriptionService(PrescriptionRepository repository,
                               @Value("${dawaa.upload-dir:uploads}") String uploadDir) {
        this.repository = repository;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath();
    }

    /** FR-06: JPG, PNG or PDF up to 5 MB, stored with status PENDING. */
    @Transactional
    public Prescription upload(Long customerId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalidFile("No file was sent");
        }
        String type = file.getContentType();
        if (type == null || !ALLOWED_TYPES.containsKey(type)) {
            throw invalidFile("Only JPG, PNG or PDF files are accepted");
        }
        if (file.getSize() > MAX_SIZE) {
            throw invalidFile("The file is larger than 5 MB");
        }
        String storedName = UUID.randomUUID() + ALLOWED_TYPES.get(type);
        try {
            Files.createDirectories(uploadDir);
            file.transferTo(uploadDir.resolve(storedName));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR", "The file could not be stored");
        }
        Prescription p = new Prescription();
        p.setCustomerId(customerId);
        p.setOriginalFileName(file.getOriginalFilename());
        p.setContentType(type);
        p.setStoredFileName(storedName);
        p.setUploadedAt(LocalDateTime.now());
        return repository.save(p);
    }

    public List<Prescription> listForCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByUploadedAtDesc(customerId);
    }

    /** PHA-1: oldest first. */
    public List<Prescription> pending() {
        return repository.findByStatusOrderByUploadedAtAsc(PrescriptionStatus.PENDING);
    }

    public Prescription get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Prescription " + id + " not found"));
    }

    /** The audit entry is written by the compliance audit aspect after this method returns. */
    @Transactional
    @ComplianceAudit(action = "PRESCRIPTION_APPROVED")
    public Prescription approve(Long id, Long pharmacistId, Set<Long> drugIds, LocalDate validUntil) {
        if (drugIds == null || drugIds.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one covered drug");
        }
        if (validUntil == null || validUntil.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("The valid-until date must be today or later");
        }
        Prescription p = pendingOrFail(id);
        p.setStatus(PrescriptionStatus.APPROVED);
        p.getCoveredDrugIds().clear();
        p.getCoveredDrugIds().addAll(drugIds);
        p.setValidUntil(validUntil);
        markReviewed(p, pharmacistId);
        return repository.save(p);
    }

    @Transactional
    @ComplianceAudit(action = "PRESCRIPTION_REJECTED")
    public Prescription reject(Long id, Long pharmacistId, String note) {
        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException("A rejection needs a note that explains the reason");
        }
        Prescription p = pendingOrFail(id);
        p.setStatus(PrescriptionStatus.REJECTED);
        p.setReviewNote(note);
        markReviewed(p, pharmacistId);
        return repository.save(p);
    }

    /** FR-09 / DOM-2: does an approved, unexpired prescription of this customer cover the drug? */
    public boolean isCovered(Long customerId, Long drugId) {
        LocalDate today = LocalDate.now();
        return repository.findByCustomerIdAndStatus(customerId, PrescriptionStatus.APPROVED).stream()
                .anyMatch(p -> p.covers(drugId, today));
    }

    /** NFR-04 / CUS-8: only the owner and pharmacists may open the image. */
    public Prescription getForImage(Long id, Long userId, String role) {
        Prescription p = get(id);
        boolean pharmacist = "PHARMACIST".equalsIgnoreCase(role);
        boolean owner = userId != null && userId.equals(p.getCustomerId());
        if (!pharmacist && !owner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot open this prescription");
        }
        return p;
    }

    public byte[] readImage(Prescription p) {
        try {
            return Files.readAllBytes(uploadDir.resolve(p.getStoredFileName()));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "The image file is missing");
        }
    }

    private Prescription pendingOrFail(Long id) {
        Prescription p = get(id);
        if (p.getStatus() != PrescriptionStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REVIEWED", "This prescription was already reviewed");
        }
        return p;
    }

    private void markReviewed(Prescription p, Long pharmacistId) {
        p.setReviewedBy(pharmacistId);
        p.setReviewedAt(LocalDateTime.now());
    }

    private ApiException invalidFile(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_FILE", message);
    }
}
