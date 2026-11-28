package com.xxxx.ordertracking.entity;

import com.xxxx.ordertracking.enums.ReturnStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "return_requests")
public class ReturnRequest extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.ORDINAL)
    @Column(nullable = false)
    private ReturnStatus status = ReturnStatus.PENDING;
}
