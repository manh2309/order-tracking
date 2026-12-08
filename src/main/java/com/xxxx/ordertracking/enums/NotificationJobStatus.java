package com.xxxx.ordertracking.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;

@Getter
public enum NotificationJobStatus {
    PENDING(1),
    PROCESSING(2),
    SENT(3),
    FAILED(4);

    @EnumeratedValue
    private final byte code;

    NotificationJobStatus(int code) {
        this.code = (byte) code;
    }
}
