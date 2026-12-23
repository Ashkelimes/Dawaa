package com.dawaa.catalog.controller;

import com.dawaa.catalog.service.StockService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Internal endpoints, called by the Order Service through Feign. */
@RestController
@RequestMapping("/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/reserve")
    @SuppressWarnings("unchecked")
    public Map<String, Object> reserve(@RequestBody Map<String, Object> body) {
        String orderRef = (String) body.get("orderRef");
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        stockService.reserve(orderRef, stockService.toItems(items));
        return Map.of("orderRef", String.valueOf(orderRef), "reserved", true);
    }

    @PostMapping("/release")
    public Map<String, Object> release(@RequestBody Map<String, String> body) {
        int released = stockService.release(body.get("orderRef"));
        return Map.of("orderRef", String.valueOf(body.get("orderRef")), "released", released);
    }
}
