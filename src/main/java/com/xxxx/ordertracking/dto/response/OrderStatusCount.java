package com.xxxx.ordertracking.dto.response;

import com.xxxx.ordertracking.enums.OrderStatus;

public record OrderStatusCount(OrderStatus status, long orderCount) {}
