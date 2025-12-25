package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.ChatMessageDTO;
import com.triparchive.trip_archive.entity.ChatMessage;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.mapper.ChatMapper;
import com.triparchive.trip_archive.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMapper chatMapper;
    private final UserMapper userMapper;

    @Transactional
    public ChatMessageDTO saveMessage(ChatMessageDTO chatMessageDTO) {
        ChatMessage chatMessage = ChatMessage.builder()
                .tripId(chatMessageDTO.getTripId())
                .username(chatMessageDTO.getUsername())
                .content(chatMessageDTO.getContent())
                .type(chatMessageDTO.getType())
                .sentAt(LocalDateTime.now())
                .build();

        chatMapper.insertMessage(chatMessage);
        
        User user = userMapper.findByUsername(chatMessageDTO.getUsername());
        if (user != null) {
            chatMessageDTO.setSenderId(user.getId());
            chatMessageDTO.setSenderName(user.getNickname());
            chatMessageDTO.setSenderAvatar(user.getUrl());
        } else {
            chatMessageDTO.setSenderName(chatMessageDTO.getUsername());
        }
        
        if (chatMessage.getMessageId() != null) {
            chatMessageDTO.setMessageId("msg_" + chatMessage.getMessageId());
        }
        chatMessageDTO.setTimestamp(chatMessage.getSentAt());
        return chatMessageDTO;
    }

    public List<ChatMessageDTO> getChatHistory(Long tripId) {
        List<ChatMessageDTO> history = chatMapper.getChatHistory(tripId);
        if (history != null) {
            for (ChatMessageDTO dto : history) {
                // Add prefix to messageId
                if (dto.getMessageId() != null && !dto.getMessageId().startsWith("msg_")) {
                    dto.setMessageId("msg_" + dto.getMessageId());
                }
                
                // User info is now fetched via JOIN in the SQL query
                // If senderName is still null, use username as fallback
                if (dto.getSenderName() == null && dto.getUsername() != null) {
                    dto.setSenderName(dto.getUsername());
                }
            }
        }
        return history;
    }
}
