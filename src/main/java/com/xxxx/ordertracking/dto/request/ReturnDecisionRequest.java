package com.xxxx.ordertracking.dto.request;

import jakarta.validation.constraints.NotNull;

public record ReturnDecisionRequest(@NotNull Decision decision) {
    public enum Decision { APPROVED, REJECTED }
}
