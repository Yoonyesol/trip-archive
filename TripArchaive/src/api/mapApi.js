import { localAxios } from "@/util/http-commons";

const url = "/api/map";

export const mapApi = {
  // 지도 색칠 데이터 조회
  getMapRegions: async () => {
    try {
      const response = await localAxios.get(`${url}/regions`);
      return response.data;
    } catch (error) {
      console.error("지도 데이터 조회 실패:", error);
      throw error;
    }
  },

  // 지도 지역 색칠 저장
  saveMapRegion: async (mapRegionDto) => {
    try {
      const response = await localAxios.post(`${url}/regions`, mapRegionDto);
      return response;
    } catch (error) {
      console.error("지도 색칠 저장 실패:", error);
      throw error;
    }
  },

  // 최근 색칠한 지역 조회 (최대 5개, coloredAt 내림차순)
  getRecentRegions: async () => {
    try {
      const response = await localAxios.get(`${url}/regions/recent`);
      return response.data;
    } catch (error) {
      console.error("최근 색칠한 지역 조회 실패:", error);
      throw error;
    }
  },

  // TOP 5 지역 조회 (지역 색칠 개수 기준)
  getTopRegions: async () => {
    try {
      const response = await localAxios.get(`${url}/regions/top`);
      return response.data;
    } catch (error) {
      console.error("TOP 지역 조회 실패:", error);
      throw error;
    }
  },

  // 특정 여행의 지도 데이터 조회
  getTeamMapRegions: async (tripId) => {
    try {
      const response = await localAxios.get(`${url}/regions/${tripId}`);
      return response.data;
    } catch (error) {
      console.error("팀 지도 데이터 조회 실패:", error);
      throw error;
    }
  },
};
