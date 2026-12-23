package com.dawaa.prescription.controller;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.prescription.dto.ApproveRequest;
import com.dawaa.prescription.dto.RejectRequest;
import com.dawaa.prescription.model.Prescription;
import com.dawaa.prescription.service.PrescriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/prescriptions")
public class PrescriptionController {

    private final PrescriptionService service;

    public PrescriptionController(PrescriptionService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresRole(Role.CUSTOMER)
    public Prescription upload(@RequestHeader("X-User-Id") Long userId, @RequestParam("file") MultipartFile file) {
        return service.upload(userId, file);
    }

    @GetMapping("/mine")
    @RequiresRole(Role.CUSTOMER)
    public List<Prescription> mine(@RequestHeader("X-User-Id") Long userId) {
        return service.listForCustomer(userId);
    }

    @GetMapping("/pending")
    @RequiresRole(Role.PHARMACIST)
    public List<Prescription> pending() {
        return service.pending();
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable Long id,
                                        @RequestHeader("X-User-Id") Long userId,
                                        @RequestHeader("X-User-Role") String role) {
        Prescription p = service.getForImage(id, userId, role);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(p.getContentType()))
                .body(service.readImage(p));
    }

    @PostMapping("/{id}/approve")
    @RequiresRole(Role.PHARMACIST)
    public Prescription approve(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId,
                                @RequestBody ApproveRequest request) {
        return service.approve(id, userId, request.getDrugIds(), request.getValidUntil());
    }

    @PostMapping("/{id}/reject")
    @RequiresRole(Role.PHARMACIST)
    public Prescription reject(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId,
                               @RequestBody RejectRequest request) {
        return service.reject(id, userId, request.getNote());
    }

    /** Internal: called by the Order Service (PrescriptionAspect) through Feign. */
    @GetMapping("/coverage")
    public Map<String, Boolean> coverage(@RequestParam Long userId, @RequestParam Long drugId) {
        return Map.of("covered", service.isCovered(userId, drugId));
    }
}
