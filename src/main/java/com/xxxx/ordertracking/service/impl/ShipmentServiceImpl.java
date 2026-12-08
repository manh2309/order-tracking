package com.xxxx.ordertracking.service.impl;

import com.xxxx.ordertracking.common.exception.ApiException;
import com.xxxx.ordertracking.common.exception.ErrorCode;
import com.xxxx.ordertracking.dto.request.CreateShipmentEventRequest;
import com.xxxx.ordertracking.dto.response.CreateShipmentEventResponse;
import com.xxxx.ordertracking.entity.NotificationJob;
import com.xxxx.ordertracking.entity.ShipmentEvent;
import com.xxxx.ordertracking.enums.NotificationJobStatus;
import com.xxxx.ordertracking.enums.ShipmentStatus;
import com.xxxx.ordertracking.repository.NotificationJobRepository;
import com.xxxx.ordertracking.repository.ShipmentEventRepository;
import com.xxxx.ordertracking.repository.ShipmentRepository;
import com.xxxx.ordertracking.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final ShipmentEventRepository eventRepository;
    private final NotificationJobRepository notificationJobRepository;

    @Override
    @Transactional
    public CreateShipmentEventResponse createShipmentEvent(String shipmentId, String accountId,
                                                           CreateShipmentEventRequest request) {
        ShipmentStatus target = request.shipmentStatus();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        ShipmentStatus previous;
        int updated;
        switch (target) {
            case SHIPPING -> {
                previous = ShipmentStatus.PICKING;
                updated = shipmentRepository.startShipping(shipmentId, accountId, previous.getCode(), target.getCode(), now);
            }
            case DELIVERED -> {
                previous = ShipmentStatus.SHIPPING;
                updated = shipmentRepository.markDelivered(shipmentId, accountId, previous.getCode(), target.getCode(), now);
            }
            default -> throw new ApiException(ErrorCode.INVALID_SHIPMENT_STATUS_TRANSITION);
        }
        if (updated == 0) {
            if (!shipmentRepository.existsByIdAndShipper_IdAndDeleted(shipmentId, accountId, (byte) 0)) {
                throw new ApiException(ErrorCode.SHIPMENT_NOT_FOUND);
            }
            throw new ApiException(ErrorCode.INVALID_SHIPMENT_STATUS_TRANSITION);
        }

        ShipmentEvent event = new ShipmentEvent();
        event.setShipment(shipmentRepository.getReferenceById(shipmentId));
        event.setCreatedBy(accountId);
        event.setFromStatus(previous);
        event.setToStatus(target);
        event.setOccurredAt(now);
        eventRepository.save(event);
        ShipmentRepository.NotificationTarget info = shipmentRepository.findNotificationTarget(shipmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.ACCOUNT_NOT_FOUND));
        NotificationJob notificationJob = buildNotificationJob(event, info, target, accountId, now);
        notificationJobRepository.save(notificationJob);
        return new CreateShipmentEventResponse(event.getId(), shipmentId, event.getFromStatus(),
                event.getToStatus(), event.getOccurredAt());
    }

    private NotificationJob buildNotificationJob(
            ShipmentEvent event,
            ShipmentRepository.NotificationTarget info,
            ShipmentStatus target,
            String accountId,
            LocalDateTime now) {
        String subject;
        String body;
        String timeText = now.atOffset(ZoneOffset.UTC)
                .atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"))
                .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));

        switch (target) {
            case SHIPPING -> {
                subject = "Đơn hàng " + info.getOrderCode() + " đang được giao";
                body = String.format(
                        "Đơn hàng %s (mã vận đơn: %s) đã được shipper lấy hàng lúc %s và đang trên đường giao đến bạn.",
                        info.getOrderCode(), info.getTrackingNumber(), timeText);
            }
            case DELIVERED -> {
                subject = "Đơn hàng " + info.getOrderCode() + " đã giao thành công";
                body = String.format(
                        "Cảm ơn bạn đã mua hàng! Đơn hàng %s đã được giao thành công lúc %s.",
                        info.getOrderCode(), timeText);
            }
            default -> throw new ApiException(ErrorCode.INVALID_SHIPMENT_STATUS_TRANSITION);
        }

        NotificationJob job = new NotificationJob();
        job.setShipmentEvent(event);
        job.setRecipientEmail(info.getRecipientEmail());
        job.setSubject(subject);
        job.setBody(body);
        job.setStatus(NotificationJobStatus.PENDING);
        job.setNextRetryAt(now);
        job.setCreatedBy(accountId);
        return job;
    }
}
