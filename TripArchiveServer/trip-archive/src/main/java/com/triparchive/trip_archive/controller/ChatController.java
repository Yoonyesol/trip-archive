package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.ChatMessageDTO;
import com.triparchive.trip_archive.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @MessageMapping("/chat.sendMessage/{tripId}")
    @SendTo("/topic/trip/{tripId}")
    public ChatMessageDTO sendMessage(@DestinationVariable Long tripId, @Payload ChatMessageDTO chatMessageDTO) {
        chatMessageDTO.setTripId(tripId);
        return chatService.saveMessage(chatMessageDTO);
    }
}
