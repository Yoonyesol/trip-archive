package com.triparchive.trip_archive.mapper;

import com.triparchive.trip_archive.dto.TripMemberDto;
import com.triparchive.trip_archive.dto.ItineraryItemDto;
import com.triparchive.trip_archive.entity.ItineraryItem;

import com.triparchive.trip_archive.dto.TripResponseDto;
import com.triparchive.trip_archive.dto.TripSummaryDto;
import com.triparchive.trip_archive.entity.Trip;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface TripMapper {
    Trip findById(Long tripId);

    Trip findByInviteCode(String invitecode);

    List<TripSummaryDto> selectTripSummariesByUsername(String username);

    void insertTrip(Trip trip);

    void insertTripMember(@Param("tripId") Long tripId, @Param("username") String username);

    void updateTrip(Trip trip);

    void deleteTrip(Long tripId);

    List<TripResponseDto> selectTripsByUserId(@Param("username") String username, @Param("status") String status,
            @Param("offset") int offset, @Param("limit") int limit);

    long countTripsByUserId(@Param("username") String username, @Param("status") String status);

    List<TripMemberDto> selectTripMembers(Long tripId);

    List<ItineraryItemDto> selectItineraryItems(Long tripId);

    void deleteAllItineraryItems(Long tripId);

    void bulkInsertItineraryItems(List<ItineraryItem> items);

    @org.apache.ibatis.annotations.Select("SELECT place_name as placeName, address as address FROM itinerary_items WHERE trip_id = #{tripId} AND place_id = #{placeId} LIMIT 1")
    java.util.Map<String, String> selectPlaceInfoInTrip(@Param("tripId") Long tripId, @Param("placeId") String placeId);

    @org.apache.ibatis.annotations.Select("SELECT is_visited FROM itinerary_items WHERE item_id = #{itemId}")
    Boolean selectVisitStatus(Long itemId);

    @org.apache.ibatis.annotations.Update("UPDATE itinerary_items SET is_visited = NOT is_visited WHERE item_id = #{itemId}")
    void toggleVisitStatus(Long itemId);

}
