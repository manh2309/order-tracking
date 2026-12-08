package com.xxxx.ordertracking.service.impl;

import com.xxxx.ordertracking.common.exception.ApiException;
import com.xxxx.ordertracking.common.exception.ErrorCode;
import com.xxxx.ordertracking.common.exception.GlobalExceptionHandler;
import com.xxxx.ordertracking.controller.OrderStatisticsController;
import com.xxxx.ordertracking.dto.response.OrderStatusCount;
import com.xxxx.ordertracking.enums.OrderStatus;
import com.xxxx.ordertracking.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrderStatisticsTest {

    @Mock
    private OrderRepository orderRepository;

    private OrderStatisticsServiceImpl service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = new OrderStatisticsServiceImpl(orderRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderStatisticsController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setConversionService(new DefaultFormattingConversionService())
                .build();
    }

    @Test
    void byStatusConvertsVietnamDateRangeToHalfOpenUtcAndFillsMissingStatusesWithZero() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 28);
        LocalDateTime expectedStartUtc = LocalDateTime.of(2026, 10, 31, 17, 0);
        LocalDateTime expectedEndUtc = LocalDateTime.of(2026, 11, 28, 17, 0);

        when(orderRepository.countByCurrentStatus(expectedStartUtc, expectedEndUtc))
                .thenReturn(List.of(
                        new OrderStatusCount(OrderStatus.PENDING, 3L),
                        new OrderStatusCount(OrderStatus.COMPLETED, 7L)
                ));

        List<OrderStatusCount> result = service.byStatus(from, to);

        verify(orderRepository).countByCurrentStatus(expectedStartUtc, expectedEndUtc);
        assertThat(result).containsExactly(
                new OrderStatusCount(OrderStatus.PENDING, 3L),
                new OrderStatusCount(OrderStatus.AWAITING_PAYMENT, 0L),
                new OrderStatusCount(OrderStatus.CONFIRMED, 0L),
                new OrderStatusCount(OrderStatus.COMPLETED, 7L),
                new OrderStatusCount(OrderStatus.CANCELLED, 0L)
        );
    }

    @Test
    void byStatusRejectsFromAfterTo() {
        assertThatThrownBy(() -> service.byStatus(LocalDate.of(2026, 11, 29), LocalDate.of(2026, 11, 28)))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_STATISTICS_DATE_RANGE.name());
        verifyNoInteractions(orderRepository);
    }

    @Test
    void byStatusAllowsExactly365InclusiveDaysAndRejects366Days() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate maxAllowedTo = LocalDate.of(2026, 12, 31); // 365 days inclusive
        when(orderRepository.countByCurrentStatus(
                LocalDateTime.of(2025, 12, 31, 17, 0),
                LocalDateTime.of(2026, 12, 31, 17, 0)))
                .thenReturn(List.of());

        assertThat(service.byStatus(from, maxAllowedTo)).hasSize(OrderStatus.values().length);

        LocalDate tooWideTo = LocalDate.of(2027, 1, 1); // 366 days inclusive
        assertThatThrownBy(() -> service.byStatus(from, tooWideTo))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo(ErrorCode.STATISTICS_DATE_RANGE_TOO_LARGE.name());
    }

    @Test
    void controllerRejectsNonExistentCalendarDateLikeFeb30() throws Exception {
        mockMvc.perform(get("/api/v1/admin/statistics/orders/by-status")
                        .param("from", "2026-02-01")
                        .param("to", "2026-02-30"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orderRepository);
    }
}
