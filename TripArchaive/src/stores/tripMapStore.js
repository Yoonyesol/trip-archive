import { defineStore } from "pinia";
import { ref, computed } from "vue";
import { mapApi } from "@/api/mapApi";
import { COLOR_MAPPING } from "@/constants/colors";

export const useTripMapStore = defineStore("tripMap", () => {
  // 팀 지도의 지역 색상 (tripId별로 관리)
  const teamRegionColors = ref({});

  // 팀 지도 통계
  const teamMapStats = ref({
    reviewCount: 0,
    placeCount: 0,
    regionCount: 0,
  });

  // 현재 로드된 tripId
  const currentTripId = ref(null);

  // 내 여행 목록 (지도 토글용)
  const tripList = ref([]);

  // 선택된 여행
  const selectedTrip = ref(null);

  /**
   * 내 여행 목록 조회 (요약)
   */
  const fetchTripList = async () => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      const response = await tripApi.getTripsSummary();
      if (response && response.data) {
        // 객체 형태로 오는 경우 배열로 변환
        const data = Array.isArray(response.data)
          ? response.data
          : Object.values(response.data);

        tripList.value = data;

        // 첫 번째 여행이 있으면 자동 선택 및 지도 로드
        if (tripList.value.length > 0 && !currentTripId.value) {
          await selectTrip(tripList.value[0].tripId);
        }
      }
    } catch (error) {
      console.error("여행 목록 조회 실패:", error);
      tripList.value = [];
    }
  };

  /**
   * 여행 선택 및 지도 로드
   */
  const selectTrip = async (tripId) => {
    selectedTrip.value = tripList.value.find((t) => t.tripId === tripId);
    await fetchTeamMapRegions(tripId);
  };

  /**
   * 특정 여행의 지도 데이터 조회
   */
  const fetchTeamMapRegions = async (tripId) => {
    try {
      const response = await mapApi.getTeamMapRegions(tripId);
      if (response && response.data) {
        const { regions, statistics } = response.data;

        // 지역 색상 데이터 변환
        const colors = {};
        if (regions && Array.isArray(regions)) {
          regions.forEach((region) => {
            const key =
              region.city && region.city !== region.province
                ? `${region.province} ${region.city}`
                : region.province;
            colors[key] = region.color;
          });
        }

        teamRegionColors.value = colors;
        currentTripId.value = tripId;

        // 통계 업데이트
        if (statistics) {
          teamMapStats.value = {
            reviewCount: statistics.reviewCount || 0,
            placeCount: statistics.placeCount || 0,
            regionCount: statistics.regionCount || 0,
          };
        }
      }
    } catch (error) {
      console.error("Failed to fetch team map regions:", error);
      // 에러 시 빈 객체로 초기화
      teamRegionColors.value = {};
      teamMapStats.value = { reviewCount: 0, placeCount: 0, regionCount: 0 };
    }
  };

  /**
   * 리뷰 작성 시 팀 지도 업데이트
   * 리뷰가 작성되면 자동으로 해당 지역이 색칠됨
   */
  const updateTeamMapOnReview = async (tripId, region) => {
    // 리뷰 작성 후 지도 데이터 새로고침
    await fetchTeamMapRegions(tripId);
  };

  /**
   * 초기화 (다른 여행으로 이동 시)
   */
  const reset = () => {
    teamRegionColors.value = {};
    teamMapStats.value = { reviewCount: 0, placeCount: 0, regionCount: 0 };
    currentTripId.value = null;
  };

  // Computed: 색칠된 지역 목록
  const coloredRegions = computed(() => {
    return Object.keys(teamRegionColors.value).map((key) => {
      const [province, city] = key.split(" ");
      return {
        full: key,
        province: province,
        city: city || province,
        color: teamRegionColors.value[key],
        colorName: COLOR_MAPPING[teamRegionColors.value[key]] || "Custom",
      };
    });
  });

  return {
    // State
    teamRegionColors,
    teamMapStats,
    currentTripId,
    tripList,
    selectedTrip,

    // Computed
    coloredRegions,

    // Actions
    fetchTripList,
    selectTrip,
    fetchTeamMapRegions,
    updateTeamMapOnReview,
    reset,
  };
});
