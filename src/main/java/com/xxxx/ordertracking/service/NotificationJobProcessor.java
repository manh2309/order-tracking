package com.xxxx.ordertracking.service;

import com.xxxx.ordertracking.entity.NotificationJob;
import com.xxxx.ordertracking.enums.NotificationJobStatus;
import com.xxxx.ordertracking.repository.NotificationJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationJobProcessor {
    private static final Duration LEASE_TIMEOUT = Duration.ofMinutes(5);
    private static final int MAX_ERROR_LENGTH = 500;

    private final NotificationJobRepository jobRepository;

    public record ClaimedJob(
            String id,
            String recipientEmail,
            String subject,
            String body,
            int retryCount,
            int maxRetries,
            LocalDateTime lockedAt
    ) {}

    @Transactional
    public int requeueStuckJobs(LocalDateTime now) {
        return jobRepository.requeueStuckJobs(
                NotificationJobStatus.PROCESSING.getCode(),
                NotificationJobStatus.PENDING.getCode(),
                NotificationJobStatus.FAILED.getCode(),
                now.minus(LEASE_TIMEOUT),
                now
        );
    }

    @Transactional
    public List<ClaimedJob> claimPendingBatch(int batchSize, LocalDateTime now) {
        List<NotificationJob> jobs = jobRepository.findDuePendingForUpdate(
                NotificationJobStatus.PENDING.getCode(), now, batchSize);
        for (NotificationJob job : jobs) {
            job.setStatus(NotificationJobStatus.PROCESSING);
            job.setLockedAt(now);
            job.setModifiedDate(now);
        }
        return jobs.stream()
                .map(j -> new ClaimedJob(
                        j.getId(), j.getRecipientEmail(), j.getSubject(), j.getBody(),
                        j.getRetryCount(), j.getMaxRetries(), now))
                .toList();
    }

    @Transactional
    public void markSent(ClaimedJob job, LocalDateTime now) {
        jobRepository.markSent(
                job.id(),
                NotificationJobStatus.PROCESSING.getCode(),
                NotificationJobStatus.SENT.getCode(),
                job.lockedAt(),
                now
        );
    }

    @Transactional
    public void markFailedOrRetry(ClaimedJob job, String rawError, LocalDateTime now) {
        int nextRetryCount = job.retryCount() + 1;
        boolean exhausted = nextRetryCount >= job.maxRetries();
        NotificationJobStatus nextStatus = exhausted
                ? NotificationJobStatus.FAILED
                : NotificationJobStatus.PENDING;
        LocalDateTime nextRetryAt = exhausted ? now : now.plusMinutes(backoffMinutes(nextRetryCount));

        jobRepository.markRetryOrFailed(
                job.id(),
                NotificationJobStatus.PROCESSING.getCode(),
                nextStatus.getCode(),
                nextRetryCount,
                nextRetryAt,
                truncateError(rawError),
                job.lockedAt(),
                now
        );
    }

    private long backoffMinutes(int retryCount) {
        return retryCount == 1 ? 1L : 5L;
    }

    private String truncateError(String rawError) {
        if (rawError == null || rawError.isBlank()) return "Unknown mail error";
        return rawError.length() <= MAX_ERROR_LENGTH ? rawError : rawError.substring(0, MAX_ERROR_LENGTH);
    }
}
