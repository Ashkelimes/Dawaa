package com.dawaa.order.client;

import com.dawaa.order.dto.ChargeRequest;
import com.dawaa.order.dto.ChargeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-gateway")
public interface PaymentGatewayClient {

    @PostMapping("/charge")
    ChargeResponse charge(@RequestBody ChargeRequest request);
}
