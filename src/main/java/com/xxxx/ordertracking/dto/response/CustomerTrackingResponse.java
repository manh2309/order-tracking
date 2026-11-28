package com.xxxx.ordertracking.dto.response;

import com.xxxx.ordertracking.enums.ShipmentStatus;

import java.time.LocalDateTime;
import java.util.List;

public record CustomerTrackingResponse(String orderId, String shipmentId, ShipmentStatus shipmentStatus,
                                       List<Event> events) {
    public record Event(ShipmentStatus fromStatus, ShipmentStatus toStatus, LocalDateTime occurredAt) {}
}
