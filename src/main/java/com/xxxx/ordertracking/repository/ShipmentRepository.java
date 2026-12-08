package com.xxxx.ordertracking.repository;

import com.xxxx.ordertracking.entity.Shipment;
import com.xxxx.ordertracking.enums.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
    boolean existsByOrderId(String orderId);

    boolean existsByIdAndShipper_IdAndDeleted(String id, String shipperId, Byte deleted);

    Optional<Shipment> findByOrder_IdAndDeleted(String orderId, Byte deleted);

    boolean existsByOrder_IdAndStatusAndDeleted(String orderId, ShipmentStatus status, Byte deleted);

    @Modifying
    @Query(value = """
            UPDATE shipments SET status = :delivered, delivered_at = :now, modified_date = :now
            WHERE id = :shipmentId AND shipper_id = :accountId
              AND deleted = 0 AND status = :shipping
            """, nativeQuery = true)
    int markDelivered(String shipmentId, String accountId, byte shipping, byte delivered, LocalDateTime now);

    @Modifying
    @Query(value = """
            UPDATE shipments
            SET status = :shipping, shipped_at = :now, modified_date = :now
            WHERE id = :shipmentId AND shipper_id = :accountId
              AND deleted = 0 AND status = :picking
            """, nativeQuery = true)
    int startShipping(String shipmentId, String accountId, byte picking, byte shipping, LocalDateTime now);

    interface NotificationTarget {
        String getRecipientEmail();
        String getOrderCode();
        String getTrackingNumber();
    }

    @Query("""
            select p.email as recipientEmail,
                   o.code as orderCode,
                   s.trackingNumber as trackingNumber
            from Shipment s
            join s.order o
            join Profile p on p.account = o.account
            where s.id = :shipmentId
              and s.deleted = 0
              and o.deleted = 0
              and p.deleted = 0
            """)
    Optional<NotificationTarget> findNotificationTarget(String shipmentId);
}
