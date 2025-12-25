import axios from "axios";

const { VITE_TOURISM_API_KEY } = import.meta.env;

const api = axios.create({
  baseURL: "https://apis.data.go.kr/B551011/KorService2",
  params: {
    serviceKey: VITE_TOURISM_API_KEY,
    numOfRows: 20,
    pageNo: 1,
    MobileOS: "ETC",
    MobileApp: "TripArchaive",
    _type: "json",
  },
});

export const tourismApi = {
  // 지역 코드 조회 (지역 또는 시군구)
  getAreaCodes: async (areaCode = null) => {
    const params = {};
    if (areaCode) {
      params.areaCode = areaCode;
    }
    try {
      const response = await api.get("/areaCode2", { params });
      return response.data.response.body.items.item || [];
    } catch (error) {
      console.error("지역 코드 조회 중 오류 발생:", error);
      throw error;
    }
  },

  // 지역 기반 관광지 목록 조회
  getAreaBasedList: async (queryParams, pageNo = 1) => {
    const params = {
      ...queryParams,
      pageNo,
    };
    try {
      const response = await api.get("/areaBasedList2", { params });
      return {
        items: response.data.response?.body?.items?.item || [],
        totalCount: response.data.response?.body?.totalCount || 0,
      };
    } catch (error) {
      console.error("지역 기반 목록 조회 중 오류 발생:", error);
      throw error;
    }
  },

  // 위치 기반 관광지 목록 조회
  getLocationBasedList: async (queryParams, pageNo = 1) => {
    const params = {
      ...queryParams,
      pageNo,
    };
    try {
      const response = await api.get("/locationBasedList2", { params });
      return {
        items: response.data.response?.body?.items?.item || [],
        totalCount: response.data.response?.body?.totalCount || 0,
      };
    } catch (error) {
      console.error("위치 기반 목록 조회 중 오류 발생:", error);
      throw error;
    }
  },

  // 상세 정보 조회
  getDetailCommon: async (contentId) => {
    const params = {
      contentId,
      defaultYN: "Y",
      firstImageYN: "Y",
      overviewYN: "Y",
      addrinfoYN: "Y",
    };
    try {
      const response = await api.get("/detailCommon2", { params });
      return response.data.response.body.items.item[0] || null;
    } catch (error) {
      console.error("상세 정보 조회 중 오류 발생:", error);
      throw error;
    }
  },
};
