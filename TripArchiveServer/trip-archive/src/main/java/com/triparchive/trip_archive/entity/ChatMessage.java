package com.triparchive.trip_archive.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private Long messageId;
    private Long tripId;
    private String username;
    private String content;
    private String type; // TEXT, JOIN, LEAVE, etc.
    private LocalDateTime sentAt;
}
