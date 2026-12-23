package com.dawaa.order.dto;

import java.util.List;

public record ReserveRequest(String orderRef, List<StockItem> items) {
}
