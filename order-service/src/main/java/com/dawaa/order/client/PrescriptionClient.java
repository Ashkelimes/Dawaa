package com.dawaa.order.client;

import com.dawaa.order.dto.CoverageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "prescription-service")
public interface PrescriptionClient {

    @GetMapping("/prescriptions/coverage")
    CoverageResponse coverage(@RequestParam("userId") Long userId, @RequestParam("drugId") Long drugId);
}
