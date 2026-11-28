package com.xxxx.ordertracking.service.impl;

import com.xxxx.ordertracking.common.exception.ApiException;
import com.xxxx.ordertracking.common.exception.ErrorCode;
import com.xxxx.ordertracking.dto.request.ReturnDecisionRequest.Decision;
import com.xxxx.ordertracking.dto.response.ReturnRequestResponse;
import com.xxxx.ordertracking.entity.Order;
import com.xxxx.ordertracking.entity.ReturnRequest;
import com.xxxx.ordertracking.enums.OrderStatus;
import com.xxxx.ordertracking.enums.ReturnStatus;
import com.xxxx.ordertracking.repository.OrderRepository;
import com.xxxx.ordertracking.repository.ReturnRequestRepository;
import com.xxxx.ordertracking.service.ReturnRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReturnRequestServiceImpl implements ReturnRequestService {
    private final OrderRepository orders;
    private final ReturnRequestRepository returns;

    @Override
    @Transactional
    public ReturnRequestResponse create(String accountId, String orderId, String reason) {
        Order order = orders.lockCustomerOrder(accountId, orderId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new ApiException(ErrorCode.ORDER_NOT_RETURNABLE);
        }
        if (returns.existsByOrder_IdAndDeletedAndStatusIn(orderId, (byte) 0,
                List.of(ReturnStatus.PENDING, ReturnStatus.APPROVED))) {
            throw new ApiException(ErrorCode.RETURN_REQUEST_EXISTS);
        }
        ReturnRequest request = new ReturnRequest();
        request.setOrder(order);
        request.setCreatedBy(accountId);
        request.setReason(reason.strip());
        returns.save(request);
        return new ReturnRequestResponse(request.getId(), orderId, request.getStatus());
    }

    @Override
    @Transactional
    public ReturnRequestResponse decide(String adminId, String requestId, Decision decision) {
        ReturnRequest request = returns.findByIdAndDeleted(requestId, (byte) 0)
                .orElseThrow(() -> new ApiException(ErrorCode.RETURN_REQUEST_NOT_FOUND));
        if (request.getStatus() != ReturnStatus.PENDING) {
            throw new ApiException(ErrorCode.RETURN_REQUEST_ALREADY_DECIDED);
        }
        request.setStatus(switch (decision) {
            case APPROVED -> ReturnStatus.APPROVED;
            case REJECTED -> ReturnStatus.REJECTED;
        });
        request.setModifiedBy(adminId);
        return new ReturnRequestResponse(requestId, request.getOrder().getId(), request.getStatus());
    }
}
