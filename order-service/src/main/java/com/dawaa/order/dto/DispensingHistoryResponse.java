package com.dawaa.order.dto;

public record DispensingHistoryResponse(Long userId, Long drugId, int days, int quantity) {
}
