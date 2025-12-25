<script setup>
import KoreaMap from "@/components/KoreaMap.vue";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useMapStore } from "@/stores/mapStore";
import { onMounted, watch } from "vue";

const tripStore = useTripPlanStore();
const mapStore = useMapStore();
import { computed } from "vue";

const stats = computed(() => mapStore.teamStatistics);

// 팀 지도 데이터 로드
onMounted(async () => {
  if (tripStore.tripInfo.id) {
    await mapStore.fetchTeamMapRegions(tripStore.tripInfo.id);
  }
});

// tripId 변경 감지하여 지도 데이터 갱신
watch(
  () => tripStore.tripInfo.id,
  async (newTripId) => {
    if (newTripId) {
      await mapStore.fetchTeamMapRegions(newTripId);
    }
  }
);

const handleColorUpdate = async ({ region, color }) => {
  if (tripStore.tripInfo.id) {
    try {
      if (color === "#E8E8E8") {
        await mapStore.removeRegionColor(region, tripStore.tripInfo.id);
      } else {
        await mapStore.setRegionColor(region, color, tripStore.tripInfo.id);
      }

      // 갱신 (mapStore와 tripMapStore 모두 갱신 고려 가능하나, 여기선 mapStore 위주)
      await mapStore.fetchTeamMapRegions(tripStore.tripInfo.id);
    } catch (error) {
      console.error("팀 지도 색상 업데이트 실패:", error);
    }
  }
};
</script>

<template>
  <div class="check-map-wrapper">
    <!-- Stats Panel -->
    <div class="stats-panel glass-effect shadow-retro" v-if="stats">
      <div class="stat-item retro-font">
        <span class="stat-label">등록된 리뷰</span>
        <span class="stat-value">{{ stats.reviewCount || 0 }}개</span>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-item retro-font">
        <span class="stat-label">방문한 장소</span>
        <span class="stat-value">{{ stats.placeCount || 0 }}곳</span>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-item retro-font">
        <span class="stat-label">색칠된 지역</span>
        <span class="stat-value">{{ stats.regionCount || 0 }}곳</span>
      </div>
    </div>

    <!-- 
      팀 전용 지도 (tripMapStore 사용)
      개인 지도(mapStore)와 완전히 분리됨
     -->
    <KoreaMap
      mode="coloring"
      :showReviewBtn="true"
      :useGlobalStore="false"
      :customRegionColors="mapStore.regionColors"
      @update-color="handleColorUpdate"
    />
  </div>
</template>

<style scoped>
.check-map-wrapper {
  width: 100%;
  height: 100%;
  position: relative;
  background: white;
  padding: 30px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

/* Glassmorphism Effect */
.glass-effect {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(0, 0, 0, 0.05);
}

.stats-panel {
  position: absolute;
  bottom: 40px;
  right: 40px;
  z-index: 10;
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 15px 25px;
  border-radius: 15px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-label {
  font-size: 11px;
  font-weight: 600;
  color: #a29bfe;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 16px;
  font-weight: 800;
  color: #2d3436;
}

.stat-divider {
  width: 1px;
  height: 24px;
  background: #dfe6e9;
}

.shadow-retro {
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
}
</style>
