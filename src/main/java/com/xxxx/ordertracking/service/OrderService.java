package com.xxxx.ordertracking.service;

import com.xxxx.ordertracking.dto.request.CreateOrderRequest;
import com.xxxx.ordertracking.dto.request.CreateShipmentRequest;
import com.xxxx.ordertracking.dto.response.*;

public interface OrderService {
    CreateOrderResponse createOrder(CreateOrderRequest request, String accountId);
    OrderSummary confirm(String orderId);
    OrderDetailResponse detail(String accountId, String id);
    OrderSummary confirmReceipt(String accountId, String id);
    OrderSummary cancel(String accountId, String id, String reason);
    CreateShipmentResponse createShipment(String orderId, CreateShipmentRequest request);
    CustomerTrackingResponse getTracking(String orderId, String accountId);
}
