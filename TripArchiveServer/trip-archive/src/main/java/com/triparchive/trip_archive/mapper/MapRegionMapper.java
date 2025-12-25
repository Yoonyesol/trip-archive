package com.triparchive.trip_archive.mapper;

import com.triparchive.trip_archive.dto.TopRegionDto;
import com.triparchive.trip_archive.entity.MapRegion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MapRegionMapper {
    List<MapRegion> findAllByUsername(String username);
    List<MapRegion> findAllByTripId(Long tripId);
    MapRegion findByUsernameAndProvinceAndCity(@Param("username") String username, @Param("province") String province, @Param("city") String city);
    MapRegion findByTripIdAndProvinceAndCity(@Param("tripId") Long tripId, @Param("province") String province, @Param("city") String city);
    List<MapRegion> findRecentByUsername(String username);
    void insert(@Param("username") String username, @Param("tripId") Long tripId, @Param("province") String province, @Param("city") String city, @Param("color") String color, @Param("colorName") String colorName);
    void update(@Param("mapId") Long mapId, @Param("tripId") Long tripId, @Param("color") String color, @Param("colorName") String colorName);
    void delete(@Param("mapId") Long mapId);
    List<TopRegionDto> findTopRegions(@Param("limit") int limit);
}
