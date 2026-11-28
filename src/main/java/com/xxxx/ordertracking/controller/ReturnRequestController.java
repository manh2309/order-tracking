package com.xxxx.ordertracking.controller;

import com.xxxx.ordertracking.common.response.ApiResponse;
import com.xxxx.ordertracking.config.AccountPrincipal;
import com.xxxx.ordertracking.dto.request.ReturnDecisionRequest;
import com.xxxx.ordertracking.dto.response.ReturnRequestResponse;
import com.xxxx.ordertracking.service.ReturnRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/return-requests")
@RequiredArgsConstructor
public class ReturnRequestController {
    private final ReturnRequestService returns;

    @PostMapping("/{requestId}/decision")
    public ApiResponse<ReturnRequestResponse> decide(@AuthenticationPrincipal AccountPrincipal principal,
                                                    @PathVariable String requestId,
                                                    @Valid @RequestBody ReturnDecisionRequest request) {
        return ApiResponse.ok(returns.decide(principal.getAccountId(), requestId, request.decision()));
    }
}
