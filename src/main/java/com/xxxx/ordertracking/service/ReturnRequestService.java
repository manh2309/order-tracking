package com.xxxx.ordertracking.service;

import com.xxxx.ordertracking.dto.request.ReturnDecisionRequest.Decision;
import com.xxxx.ordertracking.dto.response.ReturnRequestResponse;

public interface ReturnRequestService {
    ReturnRequestResponse create(String accountId, String orderId, String reason);
    ReturnRequestResponse decide(String adminId, String requestId, Decision decision);
}
