package com.xxxx.ordertracking.controller;

import com.xxxx.ordertracking.common.response.ApiResponse;
import com.xxxx.ordertracking.dto.response.OrderStatusCount;
import com.xxxx.ordertracking.service.OrderStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/statistics/orders")
@RequiredArgsConstructor
public class OrderStatisticsController {
    private final OrderStatisticsService statistics;

    @GetMapping("/by-status")
    public ApiResponse<List<OrderStatusCount>> byStatus(
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM-dd") LocalDate from,
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM-dd") LocalDate to) {
        return ApiResponse.ok(statistics.byStatus(from, to));
    }
}
