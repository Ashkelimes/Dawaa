package com.dawaa.order.client;

import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.dto.ReleaseRequest;
import com.dawaa.order.dto.ReserveRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "catalog-service")
public interface CatalogClient {

    @GetMapping("/drugs/{id}")
    DrugDto getDrug(@PathVariable("id") Long id);

    @PostMapping("/stock/reserve")
    void reserveStock(@RequestBody ReserveRequest request);

    @PostMapping("/stock/release")
    void releaseStock(@RequestBody ReleaseRequest request);
}
