package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.ChatMessageDTO;
import com.triparchive.trip_archive.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class ChatRestController {

    private final ChatService chatService;

    @GetMapping("/{tripId}/chat/history")
    public ResponseEntity<?> getChatHistory(@PathVariable Long tripId) {
        try {
            List<ChatMessageDTO> history = chatService.getChatHistory(tripId);
            
            Map<String, Object> data = new HashMap<>();
            data.put("messages", history);
            data.put("hasMore", false);
            data.put("nextCursor", null);
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "채팅 히스토리 조회에 성공하였습니다.");
            response.put("data", data);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace(); // 서버 로그에서 확인용
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("message", "Error: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
