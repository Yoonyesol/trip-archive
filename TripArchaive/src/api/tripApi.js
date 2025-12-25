import { localAxios } from "@/util/http-commons";

const url = "/api/trips";

export const tripApi = {
  // 여행 생성
  createTrip: async (tripData) => {
    try {
      const response = await localAxios.post(url, tripData);
      return response.data;
    } catch (error) {
      console.error("여행 생성 실패:", error);
      throw error;
    }
  },

  // 내 여행 목록 조회
  getMyTrips: async (params) => {
    try {
      const response = await localAxios.get(url, { params });
      return response.data;
    } catch (error) {
      console.error("여행 목록 조회 실패:", error);
      throw error;
    }
  },

  // 여행 상세 조회
  getTripDetails: async (tripId) => {
    try {
      const response = await localAxios.get(`${url}/${tripId}`);
      return response.data;
    } catch (error) {
      console.error("여행 상세 조회 실패:", error);
      throw error;
    }
  },
  // 여행 일정 조회
  getTripItinerary: async (tripId) => {
    try {
      const response = await localAxios.get(`${url}/${tripId}/itinerary`);
      return response.data;
    } catch (error) {
      console.error("여행 일정 조회 실패:", error);
      throw error;
    }
  },
  // 여행 정보 수정
  updateTrip: async (tripId, tripData) => {
    try {
      const response = await localAxios.patch(`${url}/${tripId}`, tripData);
      return response.data;
    } catch (error) {
      console.error("여행 수정 실패:", error);
      throw error;
    }
  },

  // 여행 삭제
  deleteTrip: async (tripId) => {
    try {
      await localAxios.delete(`${url}/${tripId}`);
    } catch (error) {
      console.error("여행 삭제 실패:", error);
      throw error;
    }
  },
  // 여행 참가 실패
  joinTrip: async (inviteCode) => {
    try {
      await localAxios.post(`${url}/join`, { inviteCode });
    } catch (error) {
      console.error("여행 참가 실패:", error);
      throw error;
    }
  },

  // 여행 장소 리뷰 조회
  getPlaceReviews: async (tripId, placeId) => {
    try {
      const response = await localAxios.get(
        `${url}/${tripId}/visits/${placeId}/reviews`
      );
      return response.data;
    } catch (error) {
      console.error("리뷰 조회 실패:", error);
      throw error;
    }
  },

  // 여행 일정 확정
  confirmItinerary: async (tripId, itineraryData) => {
    try {
      const response = await localAxios.post(
        `${url}/${tripId}/confirm`,
        itineraryData
      );
      return response.data;
    } catch (error) {
      console.error("여행 일정 확정 실패:", error);
      throw error;
    }
  },

  // 내 여행 목록 요약 조회 (지도용)
  getTripsSummary: async () => {
    try {
      const response = await localAxios.get("/api/users/trips/summary");
      return response.data;
    } catch (error) {
      console.error("여행 요약 목록 조회 실패:", error);
      throw error;
    }
  },
  // 채팅 내역 조회
  getChatHistory: async (tripId) => {
    try {
      const response = await localAxios.get(`${url}/${tripId}/chat/history`);
      return response.data;
    } catch (error) {
      console.error("채팅 내역 조회 실패:", error);
      throw error;
    }
  },

  // 방문 완료/취소 토글
  toggleVisitStatus: async (tripId, itemId) => {
    try {
      const response = await localAxios.post(
        `${url}/${tripId}/places/${Number(itemId)}/visit-status`
      );
      return response.data;
    } catch (error) {
      console.error("방문 상태 토글 실패:", error);
      throw error;
    }
  },
};
