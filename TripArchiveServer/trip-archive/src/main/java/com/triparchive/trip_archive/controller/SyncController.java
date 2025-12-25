package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.ItinerarySocketRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class SyncController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("api/sync/{tripId}")
    public void syncItinerary(@DestinationVariable Long tripId, ItinerarySocketRequest message) {
        // Broadcast the message to subscribers
        // Subscription path: /api/topic/sync/{tripId}
        messagingTemplate.convertAndSend("/api/topic/sync/" + tripId, message);
    }
}
