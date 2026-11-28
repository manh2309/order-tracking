package com.xxxx.ordertracking.service;

import com.xxxx.ordertracking.dto.response.OrderStatusCount;

import java.time.LocalDate;
import java.util.List;

public interface OrderStatisticsService {
    List<OrderStatusCount> byStatus(LocalDate from, LocalDate to);
}
