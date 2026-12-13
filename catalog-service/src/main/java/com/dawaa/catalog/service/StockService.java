package com.dawaa.catalog.service;

import com.dawaa.catalog.exception.ApiException;
import com.dawaa.catalog.model.Drug;
import com.dawaa.catalog.model.Reservation;
import com.dawaa.catalog.repository.DrugRepository;
import com.dawaa.catalog.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockService {

    private final DrugRepository drugRepository;
    private final ReservationRepository reservationRepository;

    public StockService(DrugRepository drugRepository, ReservationRepository reservationRepository) {
        this.drugRepository = drugRepository;
        this.reservationRepository = reservationRepository;
    }

    /**
     * Reserves every item or none (FR-05, DOM-4). One local transaction: if any item
     * is short, the exception rolls back everything done so far.
     * Repeating the call for the same orderRef changes nothing (safe retry).
     */
    @Transactional
    public void reserve(String orderRef, Map<Long, Integer> items) {
        if (orderRef == null || orderRef.isBlank()) {
            throw new IllegalArgumentException("orderRef is required");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("At least one item is required");
        }
        if (!reservationRepository.findByOrderRef(orderRef).isEmpty()) {
            return;
        }
        List<Reservation> reservations = new ArrayList<>();
        for (Map.Entry<Long, Integer> item : items.entrySet()) {
            int qty = item.getValue() == null ? 0 : item.getValue();
            if (qty <= 0) {
                throw new IllegalArgumentException("Quantity must be at least 1");
            }
            Drug drug = drugRepository.findById(item.getKey())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND",
                            "Drug " + item.getKey() + " not found"));
            if (drug.getStock() < qty) {
                throw new ApiException(HttpStatus.CONFLICT, "NO_STOCK",
                        "Not enough stock for " + drug.getName() + ": available " + drug.getStock());
            }
            drug.setStock(drug.getStock() - qty);
            drugRepository.save(drug);
            reservations.add(new Reservation(orderRef, drug.getId(), qty));
        }
        reservationRepository.saveAll(reservations);
    }

    /** Gives the reserved quantities back. Releasing twice, or an unknown orderRef, does nothing. */
    @Transactional
    public int release(String orderRef) {
        int released = 0;
        for (Reservation r : reservationRepository.findByOrderRef(orderRef)) {
            if (r.isReleased()) {
                continue;
            }
            drugRepository.findById(r.getDrugId()).ifPresent(drug -> {
                drug.setStock(drug.getStock() + r.getQuantity());
                drugRepository.save(drug);
            });
            r.setReleased(true);
            reservationRepository.save(r);
            released++;
        }
        return released;
    }

    public Map<Long, Integer> toItems(List<Map<String, Object>> raw) {
        Map<Long, Integer> items = new LinkedHashMap<>();
        if (raw == null) {
            return items;
        }
        for (Map<String, Object> row : raw) {
            Object drugId = row.get("drugId");
            Object qty = row.get("qty");
            if (!(drugId instanceof Number) || !(qty instanceof Number)) {
                throw new IllegalArgumentException("Each item needs drugId and qty");
            }
            items.merge(((Number) drugId).longValue(), ((Number) qty).intValue(), Integer::sum);
        }
        return items;
    }
}
