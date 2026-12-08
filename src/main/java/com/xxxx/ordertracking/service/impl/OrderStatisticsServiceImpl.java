package com.xxxx.ordertracking.service.impl;

import com.xxxx.ordertracking.common.exception.ApiException;
import com.xxxx.ordertracking.common.exception.ErrorCode;
import com.xxxx.ordertracking.dto.response.OrderStatusCount;
import com.xxxx.ordertracking.enums.OrderStatus;
import com.xxxx.ordertracking.repository.OrderRepository;
import com.xxxx.ordertracking.service.OrderStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderStatisticsServiceImpl implements OrderStatisticsService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long MAX_RANGE_DAYS = 365;
    private final OrderRepository orders;

    @Override
    @Transactional(readOnly = true)
    public List<OrderStatusCount> byStatus(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new ApiException(ErrorCode.INVALID_STATISTICS_DATE_RANGE);
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new ApiException(ErrorCode.STATISTICS_DATE_RANGE_TOO_LARGE);
        }
        var counts = new EnumMap<OrderStatus, Long>(OrderStatus.class);
        for (var row : orders.countByCurrentStatus(startUtc(from), startUtc(to.plusDays(1)))) {
            counts.put(row.status(), row.orderCount());
        }
        return Arrays.stream(OrderStatus.values())
                .map(status -> new OrderStatusCount(status, counts.getOrDefault(status, 0L)))
                .toList();
    }

    private static LocalDateTime startUtc(LocalDate date) {
        return date.atStartOfDay(REPORT_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
}
