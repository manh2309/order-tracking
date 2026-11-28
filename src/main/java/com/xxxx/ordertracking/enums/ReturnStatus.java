package com.xxxx.ordertracking.enums;

import jakarta.persistence.EnumeratedValue;

public enum ReturnStatus {
    PENDING(1), APPROVED(2), REJECTED(3);

    @EnumeratedValue
    private final byte code;

    ReturnStatus(int code) {
        this.code = (byte) code;
    }
}
