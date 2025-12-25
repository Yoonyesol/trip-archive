package com.triparchive.trip_archive.mapper;

import com.triparchive.trip_archive.dto.ChatMessageDTO;
import com.triparchive.trip_archive.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ChatMapper {
    void insertMessage(ChatMessage message);
    List<ChatMessageDTO> getChatHistory(@Param("tripId") Long tripId);
}
