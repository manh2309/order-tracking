package com.xxxx.ordertracking.dto.response;

import com.xxxx.ordertracking.enums.ReturnStatus;

public record ReturnRequestResponse(String requestId, String orderId, ReturnStatus status) {}
