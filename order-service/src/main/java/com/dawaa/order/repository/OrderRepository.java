package com.dawaa.order.repository;

import com.dawaa.order.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @Query("select coalesce(sum(i.quantity), 0) from Order o join o.items i "
            + "where o.customerId = :customerId and i.drugId = :drugId and o.createdAt >= :since")
    int sumQuantitySince(@Param("customerId") Long customerId,
                         @Param("drugId") Long drugId,
                         @Param("since") LocalDateTime since);
}
