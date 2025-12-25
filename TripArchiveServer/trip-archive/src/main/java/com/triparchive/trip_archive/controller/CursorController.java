package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.CursorMoveMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class CursorController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/api/cursor-move/{tripId}")
    public void moveCursor(@DestinationVariable Long tripId, CursorMoveMessage message) {
        // Broadcast the message to subscribers
        // Subscription path: /api/topic/trips/{tripId}
        messagingTemplate.convertAndSend("/api/topic/trips/" + tripId, message);
    }
}
