package com.xxxx.ordertracking.repository;

import com.xxxx.ordertracking.dto.response.CustomerTrackingResponse;
import com.xxxx.ordertracking.entity.ShipmentEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface ShipmentEventRepository extends JpaRepository<ShipmentEvent, String> {
    List<CustomerTrackingResponse.Event> findAllByShipment_IdAndDeletedOrderByOccurredAtAscIdAsc(String shipmentId, Byte deleted);
}
