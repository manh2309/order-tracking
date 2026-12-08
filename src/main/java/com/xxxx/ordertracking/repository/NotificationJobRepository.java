package com.xxxx.ordertracking.repository;

import com.xxxx.ordertracking.entity.NotificationJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationJobRepository extends JpaRepository<NotificationJob, String> {
    @Modifying
    @Query(value = """
            UPDATE notification_jobs
            SET status = CASE WHEN retry_count + 1 >= max_retries THEN :failed ELSE :pending END,
                next_retry_at = CASE WHEN retry_count + 1 >= max_retries THEN next_retry_at ELSE :now END,
                retry_count = retry_count + 1,
                locked_at = NULL,
                last_error = 'Processing lease expired',
                modified_date = :now
            WHERE deleted = 0
              AND status = :processing
              AND locked_at < :staleBefore
            """, nativeQuery = true)
    int requeueStuckJobs(byte processing, byte pending, byte failed, LocalDateTime staleBefore, LocalDateTime now);

    @Query(value = """
            SELECT * FROM notification_jobs
            WHERE deleted = 0
              AND status = :pending
              AND next_retry_at <= :now
            ORDER BY next_retry_at ASC, created_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<NotificationJob> findDuePendingForUpdate(byte pending, LocalDateTime now, int limit);

    @Modifying
    @Query(value = """
            UPDATE notification_jobs
            SET status = :sent,
                sent_at = :now,
                locked_at = NULL,
                last_error = NULL,
                modified_date = :now
            WHERE id = :id
              AND deleted = 0
              AND status = :processing
              AND locked_at = :lockedAt
            """, nativeQuery = true)
    int markSent(String id, byte processing, byte sent, LocalDateTime lockedAt, LocalDateTime now);

    @Modifying
    @Query(value = """
            UPDATE notification_jobs
            SET status = :nextStatus,
                retry_count = :nextRetryCount,
                next_retry_at = :nextRetryAt,
                locked_at = NULL,
                last_error = :lastError,
                modified_date = :now
            WHERE id = :id
              AND deleted = 0
              AND status = :processing
              AND locked_at = :lockedAt
            """, nativeQuery = true)
    int markRetryOrFailed(String id, byte processing, byte nextStatus, int nextRetryCount,
                          LocalDateTime nextRetryAt, String lastError, LocalDateTime lockedAt, LocalDateTime now);
}
