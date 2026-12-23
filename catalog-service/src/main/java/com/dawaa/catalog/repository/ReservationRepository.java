package com.dawaa.catalog.repository;

import com.dawaa.catalog.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByOrderRef(String orderRef);
}
