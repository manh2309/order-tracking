package com.xxxx.ordertracking.scheduler;

import com.xxxx.ordertracking.service.NotificationJobProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {
    private static final int BATCH_SIZE = 20;

    private final NotificationJobProcessor processor;
    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    @Scheduled(fixedDelay = 1000)
    public void processPendingNotifications() {
        LocalDateTime now = utcNow();
        processor.requeueStuckJobs(now);

        List<NotificationJobProcessor.ClaimedJob> jobs = processor.claimPendingBatch(BATCH_SIZE, now);
        for (NotificationJobProcessor.ClaimedJob job : jobs) {
            try {
                sendEmail(job);
                processor.markSent(job, utcNow());
            } catch (Exception ex) {
                log.warn("Failed to send notification job {}: {}", job.id(), ex.getMessage());
                processor.markFailedOrRetry(job, ex.getMessage(), utcNow());
            }
        }
    }

    private void sendEmail(NotificationJobProcessor.ClaimedJob job) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(job.recipientEmail());
        message.setSubject(job.subject());
        message.setText(job.body());
        mailSender.send(message);
    }

    private LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}