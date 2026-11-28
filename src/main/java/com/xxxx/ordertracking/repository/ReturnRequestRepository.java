package com.xxxx.ordertracking.repository;

import com.xxxx.ordertracking.entity.ReturnRequest;
import com.xxxx.ordertracking.enums.ReturnStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, String> {
    boolean existsByOrder_IdAndDeletedAndStatusIn(String orderId, Byte deleted, Collection<ReturnStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReturnRequest> findByIdAndDeleted(String id, Byte deleted);
}
