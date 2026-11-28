package com.xxxx.ordertracking.controller;

import com.xxxx.ordertracking.common.response.ApiResponse;
import com.xxxx.ordertracking.config.AccountPrincipal;
import com.xxxx.ordertracking.dto.request.CancelRequest;
import com.xxxx.ordertracking.dto.request.CreateReturnRequest;
import com.xxxx.ordertracking.dto.request.CreateOrderRequest;
import com.xxxx.ordertracking.dto.request.CreateShipmentRequest;
import com.xxxx.ordertracking.dto.response.*;
import com.xxxx.ordertracking.enums.OrderStatus;
import com.xxxx.ordertracking.repository.OrderRepository;
import com.xxxx.ordertracking.service.OrderExportService;
import com.xxxx.ordertracking.service.OrderService;
import com.xxxx.ordertracking.service.ReturnRequestService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final ReturnRequestService returns;
    private final OrderRepository orders;
    private final OrderExportService exporter;

    @PostMapping
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(orderService.createOrder(request, principal.getAccountId())));
    }

    @GetMapping
    public ApiResponse<Page<OrderSummary>> history(@AuthenticationPrincipal AccountPrincipal user,
            @RequestParam(required = false) OrderStatus status, Pageable pageable) {
        return ApiResponse.ok(orders.history(user.getAccountId(), status,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize())));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderDetailResponse> detail(@AuthenticationPrincipal AccountPrincipal user,
                                                    @PathVariable String id) {
        return ApiResponse.ok(orderService.detail(user.getAccountId(), id));
    }

    @PostMapping("/{id}/confirm-receipt")
    public ApiResponse<OrderSummary> confirmReceipt(@AuthenticationPrincipal AccountPrincipal user,
                                                    @PathVariable String id) {
        return ApiResponse.ok(orderService.confirmReceipt(user.getAccountId(), id));
    }

    @PostMapping("/{orderId}/return-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReturnRequestResponse> requestReturn(@AuthenticationPrincipal AccountPrincipal user,
                                                           @PathVariable String orderId,
                                                           @Valid @RequestBody CreateReturnRequest request) {
        return ApiResponse.created(returns.create(user.getAccountId(), orderId, request.reason()));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderSummary> cancel(@AuthenticationPrincipal AccountPrincipal user, @PathVariable String id,
                                            @Valid @RequestBody CancelRequest request) {
        return ApiResponse.ok(orderService.cancel(user.getAccountId(), id, request.reason()));
    }

    @GetMapping("/export")
    public void export(@AuthenticationPrincipal AccountPrincipal user, @RequestParam(required = false) OrderStatus status,
                       HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"orders.xlsx\"");
        exporter.write(user.getAccountId(), status, response.getOutputStream());
    }

    @PostMapping("/{id}/confirm")
    public ApiResponse<OrderSummary> confirm(@PathVariable String id) {
        return ApiResponse.ok(orderService.confirm(id));
    }

    @PostMapping("/{orderId}/shipment")
    public ResponseEntity<ApiResponse<CreateShipmentResponse>> createShipment(@PathVariable("orderId") String orderId,
                                                              @Valid @RequestBody CreateShipmentRequest createShipmentRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(orderService.createShipment(orderId, createShipmentRequest)));
    }

    @GetMapping("/{orderId}/tracking")
    public ApiResponse<CustomerTrackingResponse> trackingOrder(@PathVariable("orderId") String orderId, @AuthenticationPrincipal AccountPrincipal user) {
        return ApiResponse.ok(orderService.getTracking(orderId, user.getAccountId()));
    }
}
